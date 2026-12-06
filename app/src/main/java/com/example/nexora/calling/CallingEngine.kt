package com.example.nexora.calling

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.example.nexora.device.ActionResult
import com.example.nexora.device.PhoneController
import com.example.nexora.messaging.ContactLookupResult

class CallingEngine(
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

    fun initiateConfirmedCall(phoneNumber: String): ActionResult {
        val cleanNumber = phoneNumber.trim()
        if (cleanNumber.isBlank()) {
            return phoneController.openDialer(null)
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        return if (hasCallPermission) {
            try {
                val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(cleanNumber)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ActionResult(true, "$cleanNumber নম্বরে কল শুরু করছি।")
            } catch (e: Exception) {
                phoneController.openDialer(cleanNumber)
            }
        } else {
            val dialerResult = phoneController.openDialer(cleanNumber)
            if (dialerResult.success) {
                ActionResult(
                    true,
                    "সরাসরি কল করার CALL_PHONE অনুমতি নেই, তাই $cleanNumber নম্বরের ডায়ালার প্রস্তুত করা হয়েছে।"
                )
            } else {
                dialerResult
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun answerIncomingCall(): ActionResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return ActionResult(false, "এই অ্যান্ড্রয়েড সংস্করণে কল রিসিভ API সমর্থিত নয়।")
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            return ActionResult(false, "কল রিসিভ করতে Permission Manager থেকে ANSWER_PHONE_CALLS অনুমতি দিন।")
        }
        return try {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            tm.acceptRingingCall()
            ActionResult(true, "আগত কল রিসিভ করার চেষ্টা করছি।")
        } catch (e: Exception) {
            ActionResult(false, "কল রিসিভ করা যায়নি: ${e.localizedMessage ?: "সিস্টেম সীমাবদ্ধতা"}")
        }
    }

    @SuppressLint("MissingPermission")
    fun endActiveCall(): ActionResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return ActionResult(false, "এই অ্যান্ড্রয়েড সংস্করণে কল কাটার API সমর্থিত নয়।")
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            return ActionResult(false, "কল কাটতে Permission Manager থেকে ANSWER_PHONE_CALLS অনুমতি দিন।")
        }
        return try {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            val ended = tm.endCall()
            if (ended) {
                ActionResult(true, "চলমান কল কেটে দেওয়া হয়েছে।")
            } else {
                ActionResult(false, "এই মুহূর্তে কোনো সক্রিয় কল পাওয়া যায়নি বা সিস্টেম কল কাটতে দেয়নি।")
            }
        } catch (e: Exception) {
            ActionResult(false, "কল কাটা যায়নি: ${e.localizedMessage ?: "সিস্টেম সীমাবদ্ধতা"}")
        }
    }
}
