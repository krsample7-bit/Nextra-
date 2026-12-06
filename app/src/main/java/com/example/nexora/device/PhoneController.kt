package com.example.nexora.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.nexora.accessibility.NexoraAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder

data class InstalledAppInfo(
    val appName: String,
    val packageName: String
)

data class ContactMatch(
    val name: String,
    val phoneNumber: String
)

data class ActionResult(
    val success: Boolean,
    val messageBn: String
)

enum class SettingsDestination(val labelBn: String, val action: String) {
    MAIN("সিস্টেম সেটিংস", Settings.ACTION_SETTINGS),
    WIFI("Wi-Fi সেটিংস", Settings.ACTION_WIFI_SETTINGS),
    BLUETOOTH("Bluetooth সেটিংস", Settings.ACTION_BLUETOOTH_SETTINGS),
    ACCESSIBILITY("অ্যাক্সেসিবিলিটি সেটিংস", Settings.ACTION_ACCESSIBILITY_SETTINGS),
    APP_DETAILS("NEXORA অ্যাপ তথ্য", Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
}

class PhoneController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val _mediaVolumePercent = MutableStateFlow(readMediaVolumePercent())
    val mediaVolumePercent: StateFlow<Int> = _mediaVolumePercent.asStateFlow()

    private var torchCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isFlashlightOn.value = enabled
            }
        }
    }

    init {
        discoverTorchCamera()
        try {
            cameraManager?.registerTorchCallback(torchCallback, null)
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            cameraManager?.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
    }

    private fun discoverTorchCamera() {
        try {
            val ids = cameraManager?.cameraIdList ?: return
            for (id in ids) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id
                    return
                }
            }
            for (id in ids) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                if (characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                    torchCameraId = id
                    return
                }
            }
        } catch (_: Exception) {
            torchCameraId = null
        }
    }

    fun isFlashlightSupported(): Boolean {
        if (torchCameraId == null) discoverTorchCamera()
        return torchCameraId != null
    }

    fun setFlashlight(enable: Boolean): ActionResult {
        if (torchCameraId == null) discoverTorchCamera()
        val cameraId = torchCameraId
            ?: return ActionResult(false, "দুঃখিত, এই ডিভাইসে ফ্ল্যাশলাইট হার্ডওয়্যার পাওয়া যায়নি।")
        return try {
            cameraManager?.setTorchMode(cameraId, enable)
            _isFlashlightOn.value = enable
            val msg = if (enable) "ফ্ল্যাশলাইট চালু করা হয়েছে।" else "ফ্ল্যাশলাইট বন্ধ করা হয়েছে।"
            ActionResult(true, msg)
        } catch (e: Exception) {
            ActionResult(false, "ফ্ল্যাশলাইট পরিবর্তন করা যায়নি: ${e.localizedMessage ?: "হার্ডওয়্যার ব্যস্ত"}")
        }
    }

    fun readMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun refreshVolume() {
        _mediaVolumePercent.value = readMediaVolumePercent()
    }

    fun setMediaVolumePercent(percent: Int): ActionResult {
        val clamped = percent.coerceIn(0, 100)
        return try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((clamped / 100f) * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            _mediaVolumePercent.value = readMediaVolumePercent()
            ActionResult(true, "মিডিয়া ভলিউম ${_mediaVolumePercent.value}% এ সেট করা হয়েছে।")
        } catch (e: SecurityException) {
            ActionResult(false, "Do Not Disturb নীতিমালার কারণে ভলিউম পরিবর্তন করা যায়নি।")
        } catch (e: Exception) {
            ActionResult(false, "ভলিউম পরিবর্তন করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    fun adjustMediaVolume(increase: Boolean): ActionResult {
        val current = readMediaVolumePercent()
        val target = if (increase) (current + 15).coerceAtMost(100) else (current - 15).coerceAtLeast(0)
        return setMediaVolumePercent(target)
    }

    fun getInstalledLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                InstalledAppInfo(appName = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    fun launchApp(packageName: String, displayName: String? = null): ActionResult {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return ActionResult(false, "${displayName ?: packageName} অ্যাপটি চালু করা সম্ভব হয়নি।")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult(true, "${displayName ?: packageName} খোলা হচ্ছে।")
        } catch (e: Exception) {
            ActionResult(false, "অ্যাপটি খোলা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    fun findAndLaunchAppByQuery(query: String): ActionResult {
        val normalized = normalizeAppAlias(query.trim().lowercase())
        if (normalized.isBlank()) {
            return ActionResult(false, "কোন অ্যাপ খুলতে চান তা উল্লেখ করুন।")
        }
        val apps = getInstalledLaunchableApps()
        val exact = apps.firstOrNull { it.appName.equals(normalized, ignoreCase = true) }
        val partial = exact ?: apps.firstOrNull {
            it.appName.lowercase().contains(normalized) ||
                it.packageName.lowercase().contains(normalized)
        }
        return if (partial != null) {
            launchApp(partial.packageName, partial.appName)
        } else {
            ActionResult(false, "\"$query\" নামের কোনো অ্যাপ ডিভাইসে পাওয়া যায়নি।")
        }
    }

    private fun normalizeAppAlias(raw: String): String {
        return when {
            raw.contains("হোয়াটসঅ্যাপ") || raw.contains("whatsapp") -> "whatsapp"
            raw.contains("ইউটিউব") || raw.contains("youtube") -> "youtube"
            raw.contains("ক্রোম") || raw.contains("ব্রাউজার") || raw.contains("chrome") -> "chrome"
            raw.contains("ক্যামেরা") || raw.contains("camera") -> "camera"
            raw.contains("ক্যালকুলেটর") || raw.contains("হিসাব") -> "calculator"
            raw.contains("ঘড়ি") || raw.contains("clock") -> "clock"
            raw.contains("গ্যালারি") || raw.contains("ফটো") || raw.contains("photos") -> "photos"
            raw.contains("ম্যাপ") || raw.contains("maps") -> "maps"
            raw.contains("জিমেইল") || raw.contains("ইমেইল") || raw.contains("gmail") -> "gmail"
            raw.contains("ফেসবুক") || raw.contains("facebook") -> "facebook"
            raw.contains("প্লে স্টোর") || raw.contains("play store") -> "play store"
            else -> raw
        }
    }

    fun openSettings(destination: SettingsDestination): ActionResult {
        return try {
            val intent = if (destination == SettingsDestination.APP_DETAILS) {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            } else {
                Intent(destination.action)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult(true, "${destination.labelBn} খোলা হয়েছে।")
        } catch (e: Exception) {
            ActionResult(false, "${destination.labelBn} খোলা যায়নি: ${e.localizedMessage ?: "অনুপলব্ধ"}")
        }
    }

    fun createAlarm(hour: Int, minute: Int, label: String): ActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "NEXORA অ্যালার্ম" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val timeStr = String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            ActionResult(true, "$timeStr সময়ের জন্য অ্যালার্ম স্ক্রিন খোলা হয়েছে।")
        } catch (e: Exception) {
            ActionResult(false, "ডিভাইসে সামঞ্জস্যপূর্ণ অ্যালার্ম অ্যাপ পাওয়া যায়নি।")
        }
    }

    fun openContacts(): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(true, "কন্টাক্ট তালিকা খোলা হয়েছে।")
        } catch (e: Exception) {
            ActionResult(false, "কন্টাক্ট অ্যাপ খোলা যায়নি।")
        }
    }

    fun openDialer(phoneNumber: String?): ActionResult {
        return try {
            val uri = if (phoneNumber.isNullOrBlank()) {
                Uri.parse("tel:")
            } else {
                Uri.parse("tel:${Uri.encode(phoneNumber)}")
            }
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            if (phoneNumber.isNullOrBlank()) {
                ActionResult(true, "ফোন ডায়ালার খোলা হয়েছে।")
            } else {
                ActionResult(true, "$phoneNumber নম্বরের জন্য ফোন ডায়ালার প্রস্তুত করা হয়েছে।")
            }
        } catch (e: Exception) {
            ActionResult(false, "ফোন ডায়ালার খোলা যায়নি।")
        }
    }

    fun findContacts(query: String): Result<List<ContactMatch>> {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            return Result.failure(SecurityException("কন্টাক্ট দেখার অনুমতি (READ_CONTACTS) দেওয়া হয়নি।"))
        }

        return try {
            val matches = mutableListOf<ContactMatch>()
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%${query.trim()}%")
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && matches.size < 10) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank() && num.isNotBlank()) {
                        matches.add(ContactMatch(name, num))
                    }
                }
            }
            Result.success(matches.distinctBy { it.phoneNumber })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun prepareSms(phoneNumber: String, body: String): ActionResult {
        return try {
            val uri = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(true, "$phoneNumber নম্বরে SMS অ্যাপে বার্তা প্রস্তুত করা হয়েছে। পাঠাতে মেসেজ অ্যাপে Send চাপুন।")
        } catch (e: Exception) {
            ActionResult(false, "ডিভাইসে SMS অ্যাপ খোলা যায়নি।")
        }
    }

    fun prepareWhatsApp(phoneNumber: String?, body: String): ActionResult {
        val pm = context.packageManager
        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
        } ?: return ActionResult(false, "ডিভাইসে WhatsApp ইনস্টল করা নেই।")

        return try {
            val cleanNumber = phoneNumber?.replace(Regex("[^0-9+]"), "").orEmpty()
            val intent = if (cleanNumber.isNotBlank()) {
                val encodedText = URLEncoder.encode(body, "UTF-8")
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=$encodedText")
                ).apply {
                    setPackage(waPackage)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, body)
                    setPackage(waPackage)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult(true, "WhatsApp-এ বার্তাটি প্রস্তুত করা হয়েছে।")
        } catch (e: Exception) {
            ActionResult(false, "WhatsApp চালু করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    fun performAccessibilityAction(action: String): ActionResult {
        val service = NexoraAccessibilityService.getInstance()
            ?: return ActionResult(false, "অ্যাক্সেসিবিলিটি সার্ভিস চালু নেই। অনুগ্রহ করে Permission Manager থেকে অনুমোদন দিন।")
        val ok = when (action) {
            "BACK" -> service.performBack()
            "HOME" -> service.performHome()
            "NOTIFICATIONS" -> service.openNotifications()
            "QUICK_SETTINGS" -> service.openQuickSettings()
            else -> false
        }
        return if (ok) {
            ActionResult(true, "অনুমোদিত অ্যাক্সেসিবিলিটি অ্যাকশন সম্পন্ন হয়েছে।")
        } else {
            ActionResult(false, "সিস্টেম এই অ্যাক্সেসিবিলিটি অ্যাকশনটি সম্পন্ন করতে পারেনি।")
        }
    }
}
