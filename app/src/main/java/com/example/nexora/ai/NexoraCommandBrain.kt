package com.example.nexora.ai

import com.example.nexora.calling.CallingEngine
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.data.preferences.NexoraSettings
import com.example.nexora.data.repository.NexoraMemoryRepository
import com.example.nexora.device.ContactMatch
import com.example.nexora.device.PhoneController
import com.example.nexora.device.SettingsDestination
import com.example.nexora.messaging.ContactLookupResult
import com.example.nexora.messaging.MessagingChannel
import com.example.nexora.messaging.MessagingEngine
import com.example.nexora.navigation.PhoneNavigationEngine
import com.example.nexora.security.PendingSecurityAction
import com.example.nexora.security.SecurityManager
import com.example.nexora.security.SensitiveActionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BrainExecutionOutcome(
    val responseBn: String,
    val isOfflineHandled: Boolean,
    val isPlaceholderAi: Boolean = false,
    val actionSummary: String? = null,
    val pendingSecurityAction: PendingSecurityAction? = null,
    val speakResponse: Boolean = true,
    val voiceConfirmationDecision: Boolean? = null // true = confirmed, false = cancelled
)

private sealed interface DialogSlot {
    data class AwaitingMessagingRecipient(val channel: MessagingChannel) : DialogSlot
    data class AwaitingDuplicateContactChoice(
        val isCall: Boolean,
        val channel: MessagingChannel,
        val candidates: List<ContactMatch>,
        val pendingBody: String
    ) : DialogSlot
    data class AwaitingMessageBody(
        val channel: MessagingChannel,
        val recipientName: String,
        val phoneNumber: String
    ) : DialogSlot
    data class AwaitingVoiceConfirmation(val pendingAction: PendingSecurityAction) : DialogSlot
}

class NexoraCommandBrain(
    private val phoneController: PhoneController,
    private val navigationEngine: PhoneNavigationEngine,
    private val messagingEngine: MessagingEngine,
    private val callingEngine: CallingEngine,
    private val memoryRepository: NexoraMemoryRepository,
    private val securityManager: SecurityManager,
    private val aiRepository: AiRepository,
    private val onScheduleReminder: (title: String, message: String, delayMinutes: Long) -> Unit
) {
    private var activeSlot: DialogSlot? = null

    fun clearDialogState() {
        activeSlot = null
    }

    suspend fun processInput(
        rawInput: String,
        settings: NexoraSettings,
        isOnline: Boolean
    ): BrainExecutionOutcome {
        var text = rawInput.trim()
        if (text.isBlank()) {
            return BrainExecutionOutcome(
                responseBn = "কিছু লেখা বা বলা হয়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
                isOfflineHandled = true
            )
        }

        // Strip wake word ("NEXORA", "নেক্সোরা", or configured wakeWordPhrase) if spoken at start
        text = stripWakePrefix(text, settings)
        if (text.isBlank()) {
            return BrainExecutionOutcome(
                responseBn = "জি ${settings.ownerName}, আমি শুনছি। বলুন কীভাবে সাহায্য করতে পারি?",
                isOfflineHandled = true,
                actionSummary = "Wake Word Active"
            )
        }

        // 1. Security Engine: Block banking passwords, OTPs, PINs, financial transfers
        if (securityManager.containsBlockedCredentialOrFinancialRequest(text)) {
            activeSlot = null
            return BrainExecutionOutcome(
                responseBn = "নিরাপত্তা নীতি: NEXORA AI কখনোই ব্যাংক পাসওয়ার্ড, OTP, PIN, কার্ড তথ্য বা আর্থিক লেনদেন সংরক্ষণ বা সম্পন্ন করে না।",
                isOfflineHandled = true,
                actionSummary = "Security Policy Blocked"
            )
        }

        val lower = text.lowercase()

        // 2. Handle active multi-turn conversational slot (Messaging / Calling / Confirmation)
        activeSlot?.let { slot ->
            val slotOutcome = handleActiveSlot(slot, text, lower)
            if (slotOutcome != null) {
                return slotOutcome
            }
        }

        memoryRepository.recordCommandUsage(text)

        // 3. Irreversible / personal sharing confirmation
        if (securityManager.containsIrreversibleOrSharingRequest(lower)) {
            val action = PendingSecurityAction(
                type = if (lower.contains("শেয়ার") || lower.contains("share")) {
                    SensitiveActionType.SHARE_PERSONAL_INFO
                } else {
                    SensitiveActionType.DELETE_MEMORY
                },
                titleBn = "সংবেদনশীল কাজের অনুমতি",
                summaryBn = "অনুরোধ: \"$text\"\nনিরাপত্তার স্বার্থে আপনার নিশ্চিতকরণ প্রয়োজন।",
                readBackTextBn = "সতর্কতা: আপনি একটি সংবেদনশীল কাজের অনুরোধ করেছেন। নিশ্চিত করতে হ্যাঁ বলুন বা বোতামে ট্যাপ করুন।"
            )
            activeSlot = DialogSlot.AwaitingVoiceConfirmation(action)
            return BrainExecutionOutcome(
                responseBn = "এটি একটি সংবেদনশীল কাজ। আপনার সুস্পষ্ট অনুমতি ছাড়া কোনো ব্যক্তিগত তথ্য শেয়ার বা গুরুত্বপূর্ণ ডেটা মুছে ফেলা হবে না। নিশ্চিত করতে চান?",
                isOfflineHandled = true,
                actionSummary = "Confirmation Required",
                pendingSecurityAction = action
            )
        }

        // 4. Phone Navigation (Home, Back, Recents, Switch App, Notifications, Quick Settings)
        if (matchesAny(lower, listOf("হোম স্ক্রিন", "হোমে যাও", "go home", "home screen"))) {
            val res = navigationEngine.goHome()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Navigate Home")
        }
        if (matchesAny(lower, listOf("আগের স্ক্রিন", "পিছনে যাও", "ব্যাক করো", "go back"))) {
            val res = navigationEngine.goBack()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Navigate Back")
        }
        if (matchesAny(lower, listOf("recent apps", "রিসেন্ট অ্যাপ", "সাম্প্রতিক অ্যাপ"))) {
            val res = navigationEngine.showRecentApps()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Recent Apps")
        }
        if (matchesAny(lower, listOf("অন্য অ্যাপে যাও", "অ্যাপ বদলাও", "switch app"))) {
            val res = navigationEngine.switchToOtherApp()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Switch App")
        }
        if (matchesAny(lower, listOf("নোটিফিকেশন প্যানেল", "নোটিফিকেশন নামাও"))) {
            val res = navigationEngine.openNotificationsShade()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Notifications Shade")
        }

        // 5. Call answer / end (where Android version & permissions allow)
        if (matchesAny(lower, listOf("কল ধরো", "কল রিসিভ", "ফোন ধরো", "answer call"))) {
            val res = callingEngine.answerIncomingCall()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Answer Call")
        }
        if (matchesAny(lower, listOf("কল কাটো", "কল বন্ধ", "ফোন কাটো", "end call"))) {
            val res = callingEngine.endActiveCall()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "End Call")
        }

        // 6. Flashlight / Torch
        if (matchesAny(lower, listOf("ফ্ল্যাশ", "টর্চ", "flash", "torch", "লাইট"))) {
            if (matchesAny(lower, listOf("বন্ধ", "অফ", "off", "নেভাও"))) {
                val res = navigationEngine.setFlashlight(false)
                return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Flashlight Off")
            }
            if (matchesAny(lower, listOf("জ্বালাও", "চালু", "অন", "on", "দাও"))) {
                val res = navigationEngine.setFlashlight(true)
                return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Flashlight On")
            }
        }

        // 7. Volume Control
        if (matchesAny(lower, listOf("ভলিউম", "সাউন্ড", "আওয়াজ", "volume", "sound"))) {
            val pctMatch = Regex("(\\d{1,3})").find(convertBanglaDigits(lower))
            if (pctMatch != null) {
                val pct = pctMatch.groupValues[1].toIntOrNull() ?: 50
                val res = navigationEngine.setVolumePercent(pct)
                return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Volume $pct%")
            }
            if (matchesAny(lower, listOf("বাড়াও", "বেশি", "up", "high"))) {
                val res = navigationEngine.adjustVolume(true)
                return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Volume Up")
            }
            if (matchesAny(lower, listOf("কমাও", "কম", "নিচু", "down", "low", "মিউট", "mute"))) {
                val res = if (lower.contains("মিউট") || lower.contains("mute")) {
                    navigationEngine.setVolumePercent(0)
                } else {
                    navigationEngine.adjustVolume(false)
                }
                return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Volume Down")
            }
        }

        // 8. Wi-Fi / Bluetooth / Main Settings
        if (matchesAny(lower, listOf("ওয়াইফাই", "wifi", "wi-fi", "ইন্টারনেট সেটিংস"))) {
            val res = navigationEngine.openSettings(SettingsDestination.WIFI)
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Wi-Fi Settings")
        }
        if (matchesAny(lower, listOf("ব্লুটুথ", "bluetooth"))) {
            val res = navigationEngine.openSettings(SettingsDestination.BLUETOOTH)
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Bluetooth Settings")
        }
        if (matchesAny(lower, listOf("সেটিংস খোলো", "settings খোলো", "open settings", "সেটিংস"))) {
            val res = navigationEngine.openSettings(SettingsDestination.MAIN)
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Settings")
        }

        // 9. Alarm
        if (matchesAny(lower, listOf("অ্যালার্ম", "alarm"))) {
            val normalizedDigits = convertBanglaDigits(lower)
            val nums = Regex("(\\d{1,2})(?:[:.](\\d{1,2}))?").find(normalizedDigits)
            var hour = nums?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
            val minute = nums?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            if (matchesAny(lower, listOf("রাত", "সন্ধ্যা", "বিকাল", "pm")) && hour < 12) {
                hour += 12
            }
            val res = navigationEngine.createAlarm(hour, minute, "NEXORA অ্যালার্ম")
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Alarm $hour:$minute")
        }

        // 10. Reminder
        if (matchesAny(lower, listOf("রিমাইন্ডার", "মনে করিয়ে", "remind"))) {
            val minutes = Regex("(\\d{1,3})").find(convertBanglaDigits(lower))
                ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 15L
            val title = text.take(45)
            val triggerAt = System.currentTimeMillis() + minutes * 60_000L
            memoryRepository.addReminder(
                title = title,
                message = "নির্ধারিত রিমাইন্ডার: $text",
                triggerAtMillis = triggerAt,
                speakAloud = true
            )
            onScheduleReminder(title, text, minutes)
            return BrainExecutionOutcome(
                responseBn = "$minutes মিনিট পরের জন্য \"$title\" রিমাইন্ডার সংরক্ষণ ও নির্ধারণ করা হয়েছে।",
                isOfflineHandled = true,
                actionSummary = "Reminder in ${minutes}m"
            )
        }

        // 11. Local Memory Save
        if (matchesAny(lower, listOf("মনে রাখো", "নোট রাখো", "সেভ করো", "remember"))) {
            val noteBody = text
                .replace(Regex("(মনে রাখো|নোট রাখো|সেভ করো|remember)", RegexOption.IGNORE_CASE), "")
                .trim(' ', ':', '।', '-')
                .ifBlank { text }
            memoryRepository.saveMemory(
                category = MemoryCategory.NOTE,
                title = noteBody.take(32),
                content = noteBody
            )
            return BrainExecutionOutcome(
                responseBn = "ঠিক আছে ${settings.ownerName}, এটি আপনার ব্যক্তিগত লোকাল মেমোরিতে সংরক্ষণ করেছি: \"$noteBody\"",
                isOfflineHandled = true,
                actionSummary = "Saved Memory"
            )
        }

        // 12. Open Messenger directly starts conversational messaging slot
        if (matchesAny(lower, listOf("মেসেঞ্জার খোলো", "messenger খোলো", "open messenger"))) {
            val openRes = messagingEngine.openMessengerApp()
            return if (openRes.success) {
                activeSlot = DialogSlot.AwaitingMessagingRecipient(MessagingChannel.MESSENGER)
                BrainExecutionOutcome(
                    responseBn = "মেসেঞ্জার খুলেছি। কাকে মেসেজ পাঠাতে চাও?",
                    isOfflineHandled = true,
                    actionSummary = "Messenger Opened"
                )
            } else {
                BrainExecutionOutcome(openRes.messageBn, isOfflineHandled = true, actionSummary = "Messenger Missing")
            }
        }

        // 13. Messaging Intent (SMS / WhatsApp / Messenger)
        if (matchesAny(lower, listOf("হোয়াটসঅ্যাপ", "whatsapp", "মেসেঞ্জার", "messenger", "এসএমএস", "মেসেজ", "sms", "message"))) {
            val channel = when {
                lower.contains("হোয়াটসঅ্যাপ") || lower.contains("whatsapp") -> MessagingChannel.WHATSAPP
                lower.contains("মেসেঞ্জার") || lower.contains("messenger") -> MessagingChannel.MESSENGER
                else -> MessagingChannel.SMS
            }
            return handleMessagingIntent(text, channel)
        }

        // 14. Calling Intent
        if (matchesAny(lower, listOf("কল করো", "ফোন করো", "ডায়াল", "call"))) {
            return handleCallingIntent(text)
        }

        // 15. Contacts
        if (matchesAny(lower, listOf("কন্টাক্ট", "নম্বর তালিকা", "contacts"))) {
            val res = phoneController.openContacts()
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Open Contacts")
        }

        // 16. Open Installed App (YouTube, Facebook, Chrome, etc.)
        if (matchesAny(lower, listOf("খোলো", "চালু করো", "ওপেন", "open", "launch"))) {
            val appQuery = text
                .replace(Regex("(অ্যাপ|খোলো|চালু করো|ওপেন করো|ওপেন|open|launch)", RegexOption.IGNORE_CASE), "")
                .trim(' ', '।', ',')
            val res = navigationEngine.openAppByQuery(appQuery)
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "App Launch")
        }

        // 17. Time & Date (Offline)
        if (matchesAny(lower, listOf("কয়টা বাজে", "সময়", "time"))) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return BrainExecutionOutcome(
                responseBn = "এখন সময় $timeStr।",
                isOfflineHandled = true,
                actionSummary = "Time Check"
            )
        }
        if (matchesAny(lower, listOf("তারিখ", "আজ কী বার", "date", "today"))) {
            val dateStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Calendar.getInstance().time)
            return BrainExecutionOutcome(
                responseBn = "আজকের তারিখ: $dateStr।",
                isOfflineHandled = true,
                actionSummary = "Date Check"
            )
        }

        // 18. Connectivity query
        if (matchesAny(lower, listOf("ইন্টারনেট", "অনলাইন", "অফলাইন", "নেট আছে"))) {
            val msg = if (isOnline) {
                "ডিভাইসটি এখন অনলাইনে সংযুক্ত আছে।"
            } else {
                "ডিভাইসটি এখন অফলাইনে আছে। তবে স্থানীয় ডিভাইস কমান্ড সক্রিয় আছে।"
            }
            return BrainExecutionOutcome(msg, isOfflineHandled = true, actionSummary = "Connectivity Check")
        }

        // 19. Online AI vs Offline Fallback
        if (!isOnline || !settings.onlineAiPreferred) {
            return BrainExecutionOutcome(
                responseBn = "আমি এখন অফলাইন কমান্ড মোডে আছি। সাধারণ কথোপকথন ও বিস্তারিত প্রশ্নের উত্তর দিতে ইন্টারনেট এবং অনলাইন AI প্রয়োজন। তবে অফলাইনেও অ্যাপ খোলা, টর্চ, ভলিউম, অ্যালার্ম, সেটিংস, কল/এসএমএস ও রিমাইন্ডার কাজ করছে।",
                isOfflineHandled = true,
                actionSummary = "Offline Fallback"
            )
        }

        val recentTurns = memoryRepository.getRecentChatHistory(8).map {
            ChatTurn(role = it.role, text = it.text)
        }
        val aiReply = aiRepository.generateAssistantReply(
            prompt = text,
            history = recentTurns,
            ownerName = settings.ownerName,
            isOnline = true
        )
        return BrainExecutionOutcome(
            responseBn = aiReply.textBn,
            isOfflineHandled = false,
            isPlaceholderAi = aiReply.isPlaceholderResponse,
            actionSummary = when {
                aiReply.isError -> "AI Error"
                aiReply.isPlaceholderResponse -> "Sample AI Response"
                else -> "Gemini AI"
            }
        )
    }

    private suspend fun handleActiveSlot(
        slot: DialogSlot,
        rawText: String,
        lower: String
    ): BrainExecutionOutcome? {
        return when (slot) {
            is DialogSlot.AwaitingVoiceConfirmation -> {
                if (isNegative(lower)) {
                    activeSlot = null
                    BrainExecutionOutcome(
                        responseBn = "ঠিক আছে, কাজটি বাতিল করা হয়েছে।",
                        isOfflineHandled = true,
                        actionSummary = "Voice Cancelled",
                        voiceConfirmationDecision = false
                    )
                } else if (isAffirmative(lower)) {
                    activeSlot = null
                    BrainExecutionOutcome(
                        responseBn = "ঠিক আছে, নিশ্চিত করা হয়েছে।",
                        isOfflineHandled = true,
                        actionSummary = "Voice Confirmed",
                        voiceConfirmationDecision = true,
                        speakResponse = false
                    )
                } else {
                    // User issued a new unrelated command; clear slot and process normally
                    activeSlot = null
                    null
                }
            }

            is DialogSlot.AwaitingMessagingRecipient -> {
                if (isNegative(lower)) {
                    activeSlot = null
                    return BrainExecutionOutcome("ঠিক আছে, মেসেজ বাতিল করা হয়েছে।", isOfflineHandled = true)
                }
                val parsed = parseCommunicationCommand(rawText)
                val query = parsed.targetQuery.ifBlank {
                    rawText.replace(Regex("(কে|মেসেজ দাও|মেসেজ পাঠাও)", RegexOption.IGNORE_CASE), "").trim()
                }
                if (parsed.directPhoneNumber.isNotBlank()) {
                    if (parsed.messageBody.isNotBlank() && parsed.messageBody != parsed.directPhoneNumber) {
                        return buildMessageConfirmationOutcome(slot.channel, query.ifBlank { parsed.directPhoneNumber }, parsed.directPhoneNumber, parsed.messageBody)
                    }
                    activeSlot = DialogSlot.AwaitingMessageBody(slot.channel, parsed.directPhoneNumber, parsed.directPhoneNumber)
                    return BrainExecutionOutcome("কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true, actionSummary = "Ask Body")
                }
                when (val lookup = messagingEngine.lookupContacts(query)) {
                    ContactLookupResult.PermissionRequired -> {
                        activeSlot = null
                        BrainExecutionOutcome("কন্টাক্ট খুঁজতে READ_CONTACTS অনুমতি দিন অথবা সরাসরি ফোন নম্বর বলুন।", isOfflineHandled = true)
                    }
                    is ContactLookupResult.NotFound -> {
                        activeSlot = DialogSlot.AwaitingMessageBody(slot.channel, query, "")
                        BrainExecutionOutcome("\"$query\" কন্টাক্টে পাওয়া যায়নি। কী মেসেজ পাঠাতে চাও বলো, আমি ${slot.channel.labelBn}-এ প্রস্তুত করব।", isOfflineHandled = true)
                    }
                    is ContactLookupResult.SingleMatch -> {
                        if (parsed.messageBody.isNotBlank() && parsed.targetQuery.isNotBlank()) {
                            buildMessageConfirmationOutcome(slot.channel, lookup.contact.name, lookup.contact.phoneNumber, parsed.messageBody)
                        } else {
                            activeSlot = DialogSlot.AwaitingMessageBody(slot.channel, lookup.contact.name, lookup.contact.phoneNumber)
                            BrainExecutionOutcome("কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true, actionSummary = "Ask Body")
                        }
                    }
                    is ContactLookupResult.DuplicateMatches -> {
                        activeSlot = DialogSlot.AwaitingDuplicateContactChoice(
                            isCall = false,
                            channel = slot.channel,
                            candidates = lookup.contacts,
                            pendingBody = parsed.messageBody
                        )
                        val optionsText = lookup.contacts.mapIndexed { idx, c -> "${idx + 1}) ${c.name} (${c.phoneNumber})" }.joinToString(", ")
                        BrainExecutionOutcome(
                            responseBn = "\"$query\" নামে একাধিক কন্টাক্ট পাওয়া গেছে: $optionsText। কত নম্বরে পাঠাব?",
                            isOfflineHandled = true,
                            actionSummary = "Duplicate Contacts"
                        )
                    }
                }
            }

            is DialogSlot.AwaitingDuplicateContactChoice -> {
                if (isNegative(lower)) {
                    activeSlot = null
                    return BrainExecutionOutcome("ঠিক আছে, বাতিল করা হয়েছে।", isOfflineHandled = true)
                }
                val selected = pickCandidate(rawText, lower, slot.candidates)
                if (selected == null) {
                    return BrainExecutionOutcome("অনুগ্রহ করে তালিকা থেকে ১, ২ বা সঠিক নাম বলুন।", isOfflineHandled = true)
                }
                if (slot.isCall) {
                    buildCallConfirmationOutcome(selected.name, selected.phoneNumber)
                } else if (slot.pendingBody.isNotBlank()) {
                    buildMessageConfirmationOutcome(slot.channel, selected.name, selected.phoneNumber, slot.pendingBody)
                } else {
                    activeSlot = DialogSlot.AwaitingMessageBody(slot.channel, selected.name, selected.phoneNumber)
                    BrainExecutionOutcome("${selected.name}-কে কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true)
                }
            }

            is DialogSlot.AwaitingMessageBody -> {
                if (isNegative(lower)) {
                    activeSlot = null
                    return BrainExecutionOutcome("ঠিক আছে, মেসেজ বাতিল করা হয়েছে।", isOfflineHandled = true)
                }
                val cleanBody = stripSpokenSayPrefix(rawText)
                buildMessageConfirmationOutcome(slot.channel, slot.recipientName, slot.phoneNumber, cleanBody)
            }
        }
    }

    private fun handleMessagingIntent(text: String, channel: MessagingChannel): BrainExecutionOutcome {
        val parsed = parseCommunicationCommand(text)
        if (parsed.directPhoneNumber.isNotBlank()) {
            val recipient = parsed.targetQuery.ifBlank { parsed.directPhoneNumber }
            return if (parsed.messageBody.isNotBlank() && parsed.messageBody != parsed.directPhoneNumber) {
                buildMessageConfirmationOutcome(channel, recipient, parsed.directPhoneNumber, parsed.messageBody)
            } else {
                activeSlot = DialogSlot.AwaitingMessageBody(channel, recipient, parsed.directPhoneNumber)
                BrainExecutionOutcome("কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true, actionSummary = "Ask Body")
            }
        }

        if (parsed.targetQuery.isBlank() && parsed.messageBody.isBlank()) {
            activeSlot = DialogSlot.AwaitingMessagingRecipient(channel)
            return BrainExecutionOutcome("কাকে ${channel.labelBn} মেসেজ পাঠাতে চাও?", isOfflineHandled = true)
        }

        val query = parsed.targetQuery.ifBlank { parsed.messageBody }
        return when (val lookup = messagingEngine.lookupContacts(query)) {
            ContactLookupResult.PermissionRequired -> {
                BrainExecutionOutcome(
                    responseBn = "কন্টাক্ট খুঁজতে READ_CONTACTS অনুমতি প্রয়োজন। অনুগ্রহ করে Permission Manager থেকে অনুমতি দিন অথবা সরাসরি ফোন নম্বর বলুন।",
                    isOfflineHandled = true,
                    actionSummary = "Contacts Permission Needed"
                )
            }
            is ContactLookupResult.NotFound -> {
                if (parsed.targetQuery.isNotBlank() && parsed.messageBody.isNotBlank()) {
                    buildMessageConfirmationOutcome(channel, parsed.targetQuery, "", parsed.messageBody)
                } else {
                    activeSlot = DialogSlot.AwaitingMessageBody(channel, query, "")
                    BrainExecutionOutcome("কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true)
                }
            }
            is ContactLookupResult.SingleMatch -> {
                if (parsed.targetQuery.isNotBlank() && parsed.messageBody.isNotBlank()) {
                    buildMessageConfirmationOutcome(channel, lookup.contact.name, lookup.contact.phoneNumber, parsed.messageBody)
                } else {
                    activeSlot = DialogSlot.AwaitingMessageBody(channel, lookup.contact.name, lookup.contact.phoneNumber)
                    BrainExecutionOutcome("কী মেসেজ পাঠাতে চাও?", isOfflineHandled = true)
                }
            }
            is ContactLookupResult.DuplicateMatches -> {
                activeSlot = DialogSlot.AwaitingDuplicateContactChoice(
                    isCall = false,
                    channel = channel,
                    candidates = lookup.contacts,
                    pendingBody = if (parsed.targetQuery.isNotBlank()) parsed.messageBody else ""
                )
                val optionsText = lookup.contacts.mapIndexed { idx, c -> "${idx + 1}) ${c.name} (${c.phoneNumber})" }.joinToString(", ")
                BrainExecutionOutcome(
                    responseBn = "\"$query\" নামে একাধিক কন্টাক্ট পাওয়া গেছে: $optionsText। কার কাছে পাঠাব?",
                    isOfflineHandled = true,
                    actionSummary = "Duplicate Contacts"
                )
            }
        }
    }

    private fun handleCallingIntent(text: String): BrainExecutionOutcome {
        val targetName = text
            .replace(Regex("(কল করো|ফোন করো|ডায়াল করো|ডায়াল|কে|call)", RegexOption.IGNORE_CASE), "")
            .trim(' ', '।', ',')
        val digitsOnly = convertBanglaDigits(targetName).filter { it.isDigit() || it == '+' }
        if (digitsOnly.length >= 3) {
            return buildCallConfirmationOutcome(targetName.ifBlank { digitsOnly }, digitsOnly)
        }
        if (targetName.isBlank()) {
            val res = phoneController.openDialer(null)
            return BrainExecutionOutcome(res.messageBn, isOfflineHandled = true, actionSummary = "Open Dialer")
        }

        return when (val lookup = callingEngine.lookupContacts(targetName)) {
            ContactLookupResult.PermissionRequired -> {
                BrainExecutionOutcome(
                    responseBn = "নাম দিয়ে কল করার জন্য কন্টাক্ট অনুমতি (READ_CONTACTS) প্রয়োজন, অথবা ডায়াল করতে ফোন নম্বর বলুন।",
                    isOfflineHandled = true,
                    actionSummary = "Contacts Permission Needed"
                )
            }
            is ContactLookupResult.NotFound -> {
                val res = phoneController.openDialer(null)
                BrainExecutionOutcome(
                    responseBn = "\"$targetName\" কন্টাক্টে পাওয়া যায়নি, তাই ${res.messageBn}",
                    isOfflineHandled = true,
                    actionSummary = "Opened Dialer"
                )
            }
            is ContactLookupResult.SingleMatch -> {
                buildCallConfirmationOutcome(lookup.contact.name, lookup.contact.phoneNumber)
            }
            is ContactLookupResult.DuplicateMatches -> {
                activeSlot = DialogSlot.AwaitingDuplicateContactChoice(
                    isCall = true,
                    channel = MessagingChannel.SMS,
                    candidates = lookup.contacts,
                    pendingBody = ""
                )
                val optionsText = lookup.contacts.mapIndexed { idx, c -> "${idx + 1}) ${c.name} (${c.phoneNumber})" }.joinToString(", ")
                BrainExecutionOutcome(
                    responseBn = "\"$targetName\" নামে একাধিক কন্টাক্ট পাওয়া গেছে: $optionsText। কাকে কল করব?",
                    isOfflineHandled = true,
                    actionSummary = "Duplicate Contacts"
                )
            }
        }
    }

    private fun buildMessageConfirmationOutcome(
        channel: MessagingChannel,
        recipientName: String,
        phoneNumber: String,
        body: String
    ): BrainExecutionOutcome {
        val actionType = when (channel) {
            MessagingChannel.SMS -> SensitiveActionType.SEND_SMS
            MessagingChannel.WHATSAPP -> SensitiveActionType.SEND_WHATSAPP
            MessagingChannel.MESSENGER -> SensitiveActionType.SEND_MESSENGER
        }
        val readBack = "তুমি কি এই মেসেজটি পাঠাতে চাও: \"$body\"? (প্রাপক: $recipientName)"
        val action = PendingSecurityAction(
            type = actionType,
            titleBn = "${channel.labelBn} মেসেজ নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName ${if (phoneNumber.isNotBlank()) "($phoneNumber)" else ""}\nবার্তা: $body",
            recipientName = recipientName,
            phoneNumber = phoneNumber,
            messageBody = body,
            readBackTextBn = readBack
        )
        activeSlot = DialogSlot.AwaitingVoiceConfirmation(action)
        return BrainExecutionOutcome(
            responseBn = readBack,
            isOfflineHandled = true,
            actionSummary = "Awaiting Confirmation",
            pendingSecurityAction = action
        )
    }

    private fun buildCallConfirmationOutcome(recipientName: String, phoneNumber: String): BrainExecutionOutcome {
        val readBack = "$recipientName ($phoneNumber) নামে একজনকে পেয়েছি। কল করব?"
        val action = PendingSecurityAction(
            type = SensitiveActionType.MAKE_CALL,
            titleBn = "ফোন কল নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName\nনম্বর: $phoneNumber",
            recipientName = recipientName,
            phoneNumber = phoneNumber,
            readBackTextBn = readBack
        )
        activeSlot = DialogSlot.AwaitingVoiceConfirmation(action)
        return BrainExecutionOutcome(
            responseBn = readBack,
            isOfflineHandled = true,
            actionSummary = "Call Confirmation Needed",
            pendingSecurityAction = action
        )
    }

    private fun pickCandidate(raw: String, lower: String, candidates: List<ContactMatch>): ContactMatch? {
        val digits = convertBanglaDigits(lower)
        val index = when {
            digits.contains("1") || lower.contains("প্রথম") -> 0
            digits.contains("2") || lower.contains("দ্বিতীয়") -> 1
            digits.contains("3") || lower.contains("তৃতীয়") -> 2
            digits.contains("4") -> 3
            digits.contains("5") -> 4
            else -> -1
        }
        if (index in candidates.indices) return candidates[index]
        return candidates.firstOrNull {
            it.name.lowercase().contains(lower) || lower.contains(it.name.lowercase())
        }
    }

    private fun stripWakePrefix(raw: String, settings: NexoraSettings): String {
        val prefixes = mutableListOf("হ্যালো নেক্সোরা", "নেক্সোরা", "nexora", "hello nexora")
        if (settings.wakeWordPhrase.isNotBlank()) {
            prefixes.add(0, settings.wakeWordPhrase.lowercase())
        }
        var current = raw.trim()
        val lower = current.lowercase()
        for (p in prefixes) {
            if (lower == p) return ""
            if (lower.startsWith(p)) {
                current = current.substring(p.length).trim(' ', ',', '।', ':')
                break
            }
        }
        return current
    }

    private fun stripSpokenSayPrefix(raw: String): String {
        return raw
            .replace(Regex("^(তাকে বলো|বলো যে|বলো|লিখো|লেখো|মেসেজ হলো)\\s*[,:-]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun isAffirmative(lower: String): Boolean =
        matchesAny(
            lower,
            listOf("হ্যাঁ", "পাঠিয়ে দাও", "পাঠাও", "কল করো", "ঠিক আছে", "নিশ্চিত", "yes", "ok", "confirm", "send")
        )

    private fun isNegative(lower: String): Boolean {
        if (matchesAny(lower, listOf("বাতিল", "থাক", "দরকার নেই", "ক্যানসেল", "করো না", "পাঠাও না", "cancel", "stop"))) {
            return true
        }
        return Regex("(^|[\\s,।])(না|no)([\\s,।!]|$)").containsMatchIn(lower)
    }

    private data class ParsedCommunication(
        val targetQuery: String,
        val directPhoneNumber: String,
        val messageBody: String
    )

    private fun parseCommunicationCommand(text: String): ParsedCommunication {
        val normalized = convertBanglaDigits(text)
        val phoneMatch = Regex("(\\+?\\d[\\d\\s-]{5,14}\\d)").find(normalized)
        val directPhone = phoneMatch?.value?.replace(Regex("[\\s-]"), "").orEmpty()

        val cleaned = text
            .replace(
                Regex("(হোয়াটসঅ্যাপে|হোয়াটসঅ্যাপ|মেসেঞ্জারে|মেসেঞ্জার|এসএমএস|মেসেজ|পাঠাও|দাও|লেখো|করো|whatsapp|messenger|sms|message|send)", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()

        val keIndex = cleaned.indexOf("কে")
        return if (keIndex > 0) {
            val target = cleaned.substring(0, keIndex).trim()
            val msg = stripSpokenSayPrefix(cleaned.substring(keIndex + 2).trim(' ', ',', ':'))
            ParsedCommunication(targetQuery = target, directPhoneNumber = directPhone, messageBody = msg)
        } else {
            ParsedCommunication(targetQuery = "", directPhoneNumber = directPhone, messageBody = cleaned)
        }
    }

    private fun matchesAny(text: String, keywords: List<String>): Boolean =
        keywords.any { text.contains(it) }

    private fun convertBanglaDigits(input: String): String {
        val bangla = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bangla.indexOf(ch)
            sb.append(if (idx >= 0) ('0' + idx) else ch)
        }
        return sb.toString()
    }
}
