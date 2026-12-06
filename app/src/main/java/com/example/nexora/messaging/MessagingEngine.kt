package com.example.nexora.messaging

import android.content.Context
import android.content.Intent
import com.example.nexora.device.ActionResult
import com.example.nexora.device.ContactMatch
import com.example.nexora.device.PhoneController

enum class MessagingChannel(val labelBn: String) {
    SMS("SMS"),
    WHATSAPP("WhatsApp"),
    MESSENGER("Messenger")
}

sealed interface ContactLookupResult {
    data object PermissionRequired : ContactLookupResult
    data class NotFound(val query: String) : ContactLookupResult
    data class SingleMatch(val contact: ContactMatch) : ContactLookupResult
    data class DuplicateMatches(val query: String, val contacts: List<ContactMatch>) : ContactLookupResult
}

class MessagingEngine(
    private val context: Context,
    private val phoneController: PhoneController
) {
    fun lookupContacts(query: String): ContactLookupResult {
        val clean = query.trim()
        if (clean.isBlank()) return ContactLookupResult.NotFound("")
        val res = phoneController.findContacts(clean)
        if (res.isFailure) return ContactLookupResult.PermissionRequired
        val matches = res.getOrNull().orEmpty()
        return when {
            matches.isEmpty() -> ContactLookupResult.NotFound(clean)
            matches.size == 1 -> ContactLookupResult.SingleMatch(matches.first())
            else -> ContactLookupResult.DuplicateMatches(clean, matches.take(5))
        }
    }

    fun isMessengerInstalled(): Boolean = findMessengerPackage() != null

    fun openMessengerApp(): ActionResult {
        val pkg = findMessengerPackage()
            ?: return ActionResult(false, "ডিভাইসে Messenger অ্যাপ ইনস্টল করা নেই।")
        return phoneController.launchApp(pkg, "Messenger")
    }

    fun prepareMessage(
        channel: MessagingChannel,
        phoneNumber: String,
        body: String
    ): ActionResult {
        return when (channel) {
            MessagingChannel.SMS -> {
                val res = phoneController.prepareSms(phoneNumber, body)
                if (res.success) {
                    ActionResult(true, "মেসেজ পাঠানোর চেষ্টা করছি — SMS অ্যাপে বার্তা প্রস্তুত হয়েছে, অনুগ্রহ করে Send চাপুন।")
                } else {
                    res
                }
            }
            MessagingChannel.WHATSAPP -> {
                val res = phoneController.prepareWhatsApp(phoneNumber, body)
                if (res.success) {
                    ActionResult(true, "মেসেজ পাঠানোর চেষ্টা করছি — WhatsApp-এ বার্তা প্রস্তুত হয়েছে, অনুগ্রহ করে Send চাপুন।")
                } else {
                    res
                }
            }
            MessagingChannel.MESSENGER -> prepareMessengerShare(body)
        }
    }

    private fun prepareMessengerShare(body: String): ActionResult {
        val pkg = findMessengerPackage()
            ?: return ActionResult(false, "ডিভাইসে Messenger ইনস্টল করা নেই।")
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(
                true,
                "Messenger-এ বার্তাটি প্রস্তুত করে পাঠানো হয়েছে। অনুগ্রহ করে প্রাপক নির্বাচন করে Send চাপুন (Messenger সরাসরি অটো-সেন্ড API সমর্থন করে না)।"
            )
        } catch (e: Exception) {
            ActionResult(false, "Messenger-এ বার্তা প্রস্তুত করা যায়নি: ${e.localizedMessage ?: "অসমর্থিত"}")
        }
    }

    private fun findMessengerPackage(): String? {
        val pm = context.packageManager
        return listOf("com.facebook.orca", "com.facebook.mlite").firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
