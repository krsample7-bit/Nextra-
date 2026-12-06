package com.example.nexora.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nexora.NexoraApplication
import com.example.nexora.automation.NexoraNotificationHelper
import com.example.nexora.automation.NexoraWorkScheduler
import com.example.nexora.data.local.ChatMessageEntity
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.data.local.MemoryEntity
import com.example.nexora.data.local.NotificationLogEntity
import com.example.nexora.data.local.ReminderEntity
import com.example.nexora.data.preferences.NexoraSettings
import com.example.nexora.device.ActionResult
import com.example.nexora.device.ContactMatch
import com.example.nexora.device.InstalledAppInfo
import com.example.nexora.device.SettingsDestination
import com.example.nexora.messaging.ContactLookupResult
import com.example.nexora.messaging.MessagingChannel
import com.example.nexora.security.PendingSecurityAction
import com.example.nexora.security.PermissionStatusSnapshot
import com.example.nexora.security.SensitiveActionType
import com.example.nexora.services.NexoraFloatingOrbService
import com.example.nexora.voice.VoiceOption
import com.example.nexora.voice.VoiceUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NexoraViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as NexoraApplication).container
    private val memoryRepository = container.memoryRepository
    private val prefsRepository = container.preferencesRepository
    private val securityManager = container.securityManager
    private val phoneController = container.phoneController
    private val navigationEngine = container.navigationEngine
    private val messagingEngine = container.messagingEngine
    private val callingEngine = container.callingEngine
    val voiceEngine = container.voiceEngine
    private val commandBrain = container.commandBrain

    val isOnline: StateFlow<Boolean> = container.connectivityMonitor.isOnline
    val voiceState: StateFlow<VoiceUiState> = voiceEngine.voiceState
    val isTtsReady: StateFlow<Boolean> = voiceEngine.isTtsReady
    val availableVoices: StateFlow<List<VoiceOption>> = voiceEngine.availableVoices
    val speechRecognitionAvailable: StateFlow<Boolean> = voiceEngine.speechRecognitionAvailable
    val isMuted: StateFlow<Boolean> = voiceEngine.isMuted
    val isPaused: StateFlow<Boolean> = voiceEngine.isPaused
    val isFloatingOrbRunning: StateFlow<Boolean> = NexoraFloatingOrbService.isOrbRunning
    val isLiveCloudAiConnected: Boolean = container.aiRepository.isLiveCloudAiConnected

    val settings: StateFlow<NexoraSettings> = prefsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NexoraSettings())

    val memories: StateFlow<List<MemoryEntity>> = memoryRepository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = memoryRepository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = memoryRepository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationLogEntity>> = memoryRepository.notificationLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isFlashlightOn: StateFlow<Boolean> = phoneController.isFlashlightOn
    val mediaVolumePercent: StateFlow<Int> = phoneController.mediaVolumePercent
    val isFlashlightSupported: Boolean = phoneController.isFlashlightSupported()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(securityManager.getPermissionSnapshot())
    val permissionSnapshot: StateFlow<PermissionStatusSnapshot> = _permissionSnapshot.asStateFlow()

    private val _pendingSecurityAction = MutableStateFlow<PendingSecurityAction?>(null)
    val pendingSecurityAction: StateFlow<PendingSecurityAction?> = _pendingSecurityAction.asStateFlow()

    private val _lastStatusBanner = MutableStateFlow<String?>(null)
    val lastStatusBanner: StateFlow<String?> = _lastStatusBanner.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _contactSearchResults = MutableStateFlow<List<ContactMatch>>(emptyList())
    val contactSearchResults: StateFlow<List<ContactMatch>> = _contactSearchResults.asStateFlow()

    private var hasAttemptedAutoActivation = false

    init {
        refreshInstalledApps()
        voiceEngine.setCommandHandler { recognizedText ->
            submitCommand(recognizedText, fromVoice = true)
        }
        viewModelScope.launch {
            prefsRepository.settingsFlow.collect { s ->
                voiceEngine.applyVoiceSettings(s.preferredVoiceName, s.ttsSpeechRate, s.ttsPitch)
                voiceEngine.setAutoListeningMode(s.autoListeningEnabled)
            }
        }
    }

    fun onDashboardReadyForAutoListen() {
        refreshPermissions()
        if (hasAttemptedAutoActivation) return
        hasAttemptedAutoActivation = true
        viewModelScope.launch {
            val s = prefsRepository.getCurrentSettings()
            if (s.autoListeningEnabled && _permissionSnapshot.value.recordAudioGranted) {
                voiceEngine.startListening()
            }
        }
    }

    fun refreshPermissions() {
        _permissionSnapshot.value = securityManager.getPermissionSnapshot()
        phoneController.refreshVolume()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = navigationEngine.getInstalledApps()
        }
    }

    fun startVoiceListening() {
        refreshPermissions()
        voiceEngine.startListening { recognizedText ->
            submitCommand(recognizedText, fromVoice = true)
        }
    }

    fun stopVoiceListening() = voiceEngine.stopListening()
    fun pauseVoiceListening() = voiceEngine.pauseListening()
    fun resumeVoiceListening() = voiceEngine.resumeListening()
    fun toggleMicrophoneMute(): Boolean = voiceEngine.toggleMute()
    fun stopSpeaking() = voiceEngine.stopSpeaking()

    fun setAutoListeningEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoListeningEnabled(enabled)
            voiceEngine.setAutoListeningMode(enabled)
            if (enabled && _permissionSnapshot.value.recordAudioGranted && !isMuted.value && !isPaused.value) {
                voiceEngine.scheduleAutoListenIfEligible(300L)
            }
        }
    }

    fun startFloatingOrb(): Boolean {
        refreshPermissions()
        if (!_permissionSnapshot.value.overlayGranted) {
            _lastStatusBanner.value = "ফ্লোটিং অরব চালু করতে Display over other apps অনুমতি দিন।"
            return false
        }
        val started = NexoraFloatingOrbService.start(getApplication())
        if (started) {
            viewModelScope.launch { prefsRepository.setFloatingOrbEnabled(true) }
            _lastStatusBanner.value = "JARVIS ফ্লোটিং AI অরব চালু হয়েছে।"
        }
        return started
    }

    fun stopFloatingOrb() {
        NexoraFloatingOrbService.stop(getApplication())
        viewModelScope.launch { prefsRepository.setFloatingOrbEnabled(false) }
        _lastStatusBanner.value = "ফ্লোটিং AI অরব বন্ধ করা হয়েছে।"
    }

    fun openOverlayPermissionSettings() {
        val res = navigationEngine.openOverlayPermissionSettings()
        _lastStatusBanner.value = res.messageBn
    }

    fun submitCommand(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            _isProcessing.value = true
            voiceEngine.setProcessing(text)
            try {
                memoryRepository.appendChatMessage(
                    role = "USER",
                    text = text,
                    actionSummary = if (fromVoice) "ভয়েস ইনপুট" else "টেক্সট ইনপুট"
                )

                val currentSettings = prefsRepository.getCurrentSettings()
                val outcome = commandBrain.processInput(
                    rawInput = text,
                    settings = currentSettings,
                    isOnline = isOnline.value
                )

                if (outcome.voiceConfirmationDecision == true && _pendingSecurityAction.value != null) {
                    confirmPendingSecurityAction()
                    return@launch
                } else if (outcome.voiceConfirmationDecision == false && _pendingSecurityAction.value != null) {
                    cancelPendingSecurityAction()
                    return@launch
                }

                memoryRepository.appendChatMessage(
                    role = "ASSISTANT",
                    text = outcome.responseBn,
                    isOfflineFallback = outcome.isOfflineHandled,
                    isPlaceholderAi = outcome.isPlaceholderAi,
                    actionSummary = outcome.actionSummary
                )

                _lastStatusBanner.value = outcome.responseBn

                if (outcome.pendingSecurityAction != null) {
                    _pendingSecurityAction.value = outcome.pendingSecurityAction
                    if (currentSettings.autoSpeakResponses) {
                        voiceEngine.speak(outcome.pendingSecurityAction.readBackTextBn)
                    } else {
                        voiceEngine.finishProcessingWithoutSpeech()
                    }
                } else if (outcome.speakResponse && currentSettings.autoSpeakResponses) {
                    voiceEngine.speak(outcome.responseBn)
                } else {
                    voiceEngine.finishProcessingWithoutSpeech()
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun readBackPendingAction() {
        val pending = _pendingSecurityAction.value ?: return
        voiceEngine.speak(pending.readBackTextBn)
    }

    fun confirmPendingSecurityAction() {
        val pending = _pendingSecurityAction.value ?: return
        _pendingSecurityAction.value = null
        commandBrain.clearDialogState()

        viewModelScope.launch {
            val result: ActionResult = when (pending.type) {
                SensitiveActionType.SEND_SMS ->
                    messagingEngine.prepareMessage(MessagingChannel.SMS, pending.phoneNumber, pending.messageBody)
                SensitiveActionType.SEND_WHATSAPP ->
                    messagingEngine.prepareMessage(MessagingChannel.WHATSAPP, pending.phoneNumber, pending.messageBody)
                SensitiveActionType.SEND_MESSENGER ->
                    messagingEngine.prepareMessage(MessagingChannel.MESSENGER, pending.phoneNumber, pending.messageBody)
                SensitiveActionType.MAKE_CALL ->
                    callingEngine.initiateConfirmedCall(pending.phoneNumber)
                SensitiveActionType.DELETE_MEMORY -> {
                    memoryRepository.clearAllMemories()
                    ActionResult(true, "অনুমোদনের পর সংরক্ষিত মেমোরি মুছে ফেলা হয়েছে।")
                }
                SensitiveActionType.SHARE_PERSONAL_INFO ->
                    ActionResult(false, "নিরাপত্তার স্বার্থে স্বয়ংক্রিয় ব্যক্তিগত তথ্য শেয়ারিং সমর্থিত নয়; আপনি নিজ হাতে শেয়ার করতে পারেন।")
            }

            memoryRepository.logNotification(
                title = pending.type.labelBn,
                body = result.messageBn,
                type = "SECURITY"
            )
            memoryRepository.appendChatMessage(
                role = "SYSTEM",
                text = result.messageBn,
                isOfflineFallback = true,
                actionSummary = if (result.success) "Confirmed" else "Failed"
            )
            _lastStatusBanner.value = result.messageBn
            if (prefsRepository.getCurrentSettings().autoSpeakResponses) {
                voiceEngine.speak(result.messageBn)
            } else {
                voiceEngine.finishProcessingWithoutSpeech()
            }
        }
    }

    fun cancelPendingSecurityAction() {
        val pending = _pendingSecurityAction.value ?: return
        _pendingSecurityAction.value = null
        commandBrain.clearDialogState()
        val msg = "${pending.type.labelBn} মালিকের নির্দেশে বাতিল করা হয়েছে।"
        _lastStatusBanner.value = msg
        viewModelScope.launch {
            memoryRepository.appendChatMessage(
                role = "SYSTEM",
                text = msg,
                isOfflineFallback = true,
                actionSummary = "Cancelled"
            )
            voiceEngine.finishProcessingWithoutSpeech()
        }
    }

    // Contact Lookup for Messaging & Calling Managers
    fun searchContacts(query: String) {
        if (query.isBlank()) {
            _contactSearchResults.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = messagingEngine.lookupContacts(query)) {
                is ContactLookupResult.SingleMatch -> _contactSearchResults.value = listOf(res.contact)
                is ContactLookupResult.DuplicateMatches -> _contactSearchResults.value = res.contacts
                ContactLookupResult.PermissionRequired -> {
                    _contactSearchResults.value = emptyList()
                    _lastStatusBanner.value = "কন্টাক্ট খুঁজতে READ_CONTACTS অনুমতি দিন।"
                }
                is ContactLookupResult.NotFound -> _contactSearchResults.value = emptyList()
            }
        }
    }

    // Direct Phone Control & Navigation Actions
    fun toggleFlashlight(enable: Boolean) {
        _lastStatusBanner.value = navigationEngine.setFlashlight(enable).messageBn
    }

    fun setMediaVolume(percent: Int) {
        _lastStatusBanner.value = navigationEngine.setVolumePercent(percent).messageBn
    }

    fun openSettings(destination: SettingsDestination) {
        _lastStatusBanner.value = navigationEngine.openSettings(destination).messageBn
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        _lastStatusBanner.value = navigationEngine.launchAppByPackage(app.packageName, app.appName).messageBn
    }

    fun navigateHome() {
        _lastStatusBanner.value = navigationEngine.goHome().messageBn
    }

    fun navigateBack() {
        _lastStatusBanner.value = navigationEngine.goBack().messageBn
    }

    fun showRecentApps() {
        _lastStatusBanner.value = navigationEngine.showRecentApps().messageBn
    }

    fun createAlarm(hour: Int, minute: Int, label: String) {
        _lastStatusBanner.value = navigationEngine.createAlarm(hour, minute, label).messageBn
    }

    fun openContacts() {
        _lastStatusBanner.value = phoneController.openContacts().messageBn
    }

    fun openDialer(number: String? = null) {
        _lastStatusBanner.value = phoneController.openDialer(number).messageBn
    }

    fun answerIncomingCall() {
        _lastStatusBanner.value = callingEngine.answerIncomingCall().messageBn
    }

    fun endActiveCall() {
        _lastStatusBanner.value = callingEngine.endActiveCall().messageBn
    }

    fun requestSmsPreparation(recipientName: String, phone: String, body: String) {
        val readBack = "তুমি কি এই SMS-টি পাঠাতে চাও: \"$body\"? (প্রাপক: $recipientName)"
        _pendingSecurityAction.value = PendingSecurityAction(
            type = SensitiveActionType.SEND_SMS,
            titleBn = "SMS প্রস্তুত নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName ($phone)\nবার্তা: $body",
            recipientName = recipientName,
            phoneNumber = phone,
            messageBody = body,
            readBackTextBn = readBack
        )
        voiceEngine.speak(readBack)
    }

    fun requestWhatsAppPreparation(recipientName: String, phone: String, body: String) {
        val readBack = "তুমি কি এই WhatsApp মেসেজটি পাঠাতে চাও: \"$body\"? (প্রাপক: $recipientName)"
        _pendingSecurityAction.value = PendingSecurityAction(
            type = SensitiveActionType.SEND_WHATSAPP,
            titleBn = "WhatsApp প্রস্তুত নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName ${if (phone.isNotBlank()) "($phone)" else ""}\nবার্তা: $body",
            recipientName = recipientName,
            phoneNumber = phone,
            messageBody = body,
            readBackTextBn = readBack
        )
        voiceEngine.speak(readBack)
    }

    fun requestMessengerPreparation(recipientName: String, body: String) {
        val readBack = "তুমি কি এই Messenger মেসেজটি পাঠাতে চাও: \"$body\"?"
        _pendingSecurityAction.value = PendingSecurityAction(
            type = SensitiveActionType.SEND_MESSENGER,
            titleBn = "Messenger প্রস্তুত নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName\nবার্তা: $body",
            recipientName = recipientName,
            messageBody = body,
            readBackTextBn = readBack
        )
        voiceEngine.speak(readBack)
    }

    fun requestCallPreparation(recipientName: String, phone: String) {
        val readBack = "$recipientName ($phone) নম্বরে কল করব?"
        _pendingSecurityAction.value = PendingSecurityAction(
            type = SensitiveActionType.MAKE_CALL,
            titleBn = "ফোন কল নিশ্চিতকরণ",
            summaryBn = "প্রাপক: $recipientName\nনম্বর: $phone",
            recipientName = recipientName,
            phoneNumber = phone,
            readBackTextBn = readBack
        )
        voiceEngine.speak(readBack)
    }

    fun performAccessibilityAction(action: String) {
        _lastStatusBanner.value = phoneController.performAccessibilityAction(action).messageBn
    }

    // Memory CRUD with credential protection
    fun addMemory(category: MemoryCategory, title: String, content: String) {
        if (!securityManager.validateMemoryContentForSecrets(title, content)) {
            _lastStatusBanner.value = "নিরাপত্তা নীতি: ব্যাংক পাসওয়ার্ড, OTP, PIN বা পেমেন্ট তথ্য মেমোরিতে সংরক্ষণ করা যাবে না।"
            return
        }
        if (title.isBlank() || content.isBlank()) {
            _lastStatusBanner.value = "শিরোনাম ও বিবরণ উভয়ই লিখুন।"
            return
        }
        viewModelScope.launch {
            memoryRepository.saveMemory(category, title, content)
            _lastStatusBanner.value = "লোকাল মেমোরিতে সংরক্ষিত হয়েছে।"
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        if (!securityManager.validateMemoryContentForSecrets(memory.title, memory.content)) {
            _lastStatusBanner.value = "নিরাপত্তা নীতি: সংবেদনশীল পাসওয়ার্ড বা PIN সংরক্ষণ অনুমোদিত নয়।"
            return
        }
        viewModelScope.launch {
            memoryRepository.updateMemory(memory)
            _lastStatusBanner.value = "মেমোরি আপডেট হয়েছে।"
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            memoryRepository.deleteMemory(id)
            _lastStatusBanner.value = "মেমোরি মুছে ফেলা হয়েছে।"
        }
    }

    fun clearAllLocalAssistantData() {
        viewModelScope.launch {
            memoryRepository.clearAllMemories()
            memoryRepository.clearChatHistory()
            memoryRepository.clearNotificationLogs()
            _lastStatusBanner.value = "সকল স্থানীয় মেমোরি, চ্যাট এবং নোটিফিকেশন ডেটা মুছে ফেলা হয়েছে।"
        }
    }

    // Reminders & Automation
    fun addReminder(title: String, message: String, delayMinutes: Long, speakAloud: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1L) * 60_000L
            memoryRepository.addReminder(
                title = title,
                message = message.ifBlank { title },
                triggerAtMillis = triggerAt,
                speakAloud = speakAloud
            )
            NexoraWorkScheduler.scheduleReminder(
                getApplication(),
                title,
                message.ifBlank { title },
                delayMinutes
            )
            _lastStatusBanner.value = "$delayMinutes মিনিট পরের জন্য রিমাইন্ডার নির্ধারিত হয়েছে।"
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            memoryRepository.setReminderCompleted(reminder.id, !reminder.isCompleted)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            memoryRepository.deleteReminder(id)
        }
    }

    fun triggerTestOnlineGreetingNotification() {
        val msg = "হ্যালো! NEXORA AI আবার অনলাইনে প্রস্তুত। তোমার কী কাজ আছে?"
        NexoraNotificationHelper.showOnlineGreetingNotification(getApplication())
        viewModelScope.launch {
            memoryRepository.logNotification("NEXORA AI অনলাইন", msg, "CONNECTIVITY")
            if (prefsRepository.getCurrentSettings().spokenOnlineGreetingEnabled) {
                voiceEngine.speak(msg)
            }
        }
        _lastStatusBanner.value = msg
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { memoryRepository.markAllNotificationsRead() }
    }

    fun deleteNotificationLog(id: Long) {
        viewModelScope.launch { memoryRepository.deleteNotificationLog(id) }
    }

    fun clearNotificationLogs() {
        viewModelScope.launch { memoryRepository.clearNotificationLogs() }
    }

    fun clearChatHistory() {
        viewModelScope.launch { memoryRepository.clearChatHistory() }
    }

    // Settings mutations
    fun updateOwnerName(name: String) = viewModelScope.launch { prefsRepository.updateOwnerName(name) }
    fun updatePreferredLanguage(lang: String) = viewModelScope.launch { prefsRepository.updatePreferredLanguage(lang) }
    fun updatePreferredVoice(voiceName: String) = viewModelScope.launch { prefsRepository.updatePreferredVoice(voiceName) }
    fun updateSpeechRate(rate: Float) = viewModelScope.launch { prefsRepository.updateSpeechRate(rate) }
    fun updatePitch(pitch: Float) = viewModelScope.launch { prefsRepository.updatePitch(pitch) }
    fun setAutoSpeakResponses(enabled: Boolean) = viewModelScope.launch { prefsRepository.setAutoSpeakResponses(enabled) }
    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setWakeWordEnabled(enabled) }
    fun updateWakeWordPhrase(phrase: String) = viewModelScope.launch { prefsRepository.updateWakeWordPhrase(phrase) }
    fun setOnlineNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setOnlineNotificationsEnabled(enabled) }
    fun setSpokenOnlineGreetingEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setSpokenOnlineGreetingEnabled(enabled) }
    fun setReminderNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setReminderNotificationsEnabled(enabled) }
    fun setScheduledAnnouncementsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setScheduledAnnouncementsEnabled(enabled)
        NexoraWorkScheduler.setScheduledAnnouncements(getApplication(), enabled)
    }
    fun setOnlineAiPreferred(enabled: Boolean) = viewModelScope.launch { prefsRepository.setOnlineAiPreferred(enabled) }

    fun dismissBanner() {
        _lastStatusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        phoneController.release()
    }
}
