package com.example.nexora.security

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.example.nexora.accessibility.NexoraAccessibilityService

enum class ActionRiskLevel {
    SAFE_LOCAL,
    SENSITIVE_CONFIRMATION_REQUIRED,
    BLOCKED_POLICY
}

enum class SensitiveActionType(val labelBn: String) {
    SEND_SMS("এসএমএস প্রস্তুত/প্রেরণ"),
    SEND_WHATSAPP("হোয়াটসঅ্যাপ মেসেজ প্রস্তুত করা"),
    SEND_MESSENGER("মেসেঞ্জার মেসেজ প্রস্তুত করা"),
    MAKE_CALL("ফোন কল করা"),
    DELETE_MEMORY("গুরুত্বপূর্ণ তথ্য মুছে ফেলা"),
    SHARE_PERSONAL_INFO("ব্যক্তিগত তথ্য শেয়ার করা")
}

data class PendingSecurityAction(
    val id: String = System.currentTimeMillis().toString(),
    val type: SensitiveActionType,
    val titleBn: String,
    val summaryBn: String,
    val recipientName: String = "",
    val phoneNumber: String = "",
    val messageBody: String = "",
    val readBackTextBn: String = ""
)

data class PermissionStatusSnapshot(
    val recordAudioGranted: Boolean,
    val readContactsGranted: Boolean,
    val postNotificationsGranted: Boolean,
    val callPhoneGranted: Boolean,
    val answerCallsGranted: Boolean,
    val overlayGranted: Boolean,
    val accessibilityEnabled: Boolean
)

class SecurityManager(private val context: Context) {

    private val credentialKeywords = listOf(
        "পিন", "pin", "ওটিপি", "otp", "পাসওয়ার্ড", "password",
        "ব্যাংক", "bank", "কার্ড", "card", "cvv", "atm", "বিকাশ পিন",
        "নগদ পিন", "রকেট পিন", "টাকা পাঠাও", "ট্রান্সফার", "transfer money", "pay"
    )

    private val irreversibleOrSharingKeywords = listOf(
        "সব ডিলিট", "ফাইল ডিলিট", "মুছে ফেলো", "delete file", "delete all",
        "শেয়ার করো", "share info", "আমার ঠিকানা পাঠাও"
    )

    fun containsBlockedCredentialOrFinancialRequest(input: String): Boolean {
        val lower = input.lowercase()
        return credentialKeywords.any { lower.contains(it) }
    }

    fun containsIrreversibleOrSharingRequest(input: String): Boolean {
        val lower = input.lowercase()
        return irreversibleOrSharingKeywords.any { lower.contains(it) }
    }

    fun validateMemoryContentForSecrets(title: String, content: String): Boolean {
        return !containsBlockedCredentialOrFinancialRequest("$title $content")
    }

    fun getPermissionSnapshot(): PermissionStatusSnapshot {
        val audio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val contacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val callPhone = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val answerCalls = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }

        val overlay = Settings.canDrawOverlays(context)

        return PermissionStatusSnapshot(
            recordAudioGranted = audio,
            readContactsGranted = contacts,
            postNotificationsGranted = notifications,
            callPhoneGranted = callPhone,
            answerCallsGranted = answerCalls,
            overlayGranted = overlay,
            accessibilityEnabled = isAccessibilityServiceEnabled()
        )
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(context, NexoraAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentString = splitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentString)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        return false
    }
}
