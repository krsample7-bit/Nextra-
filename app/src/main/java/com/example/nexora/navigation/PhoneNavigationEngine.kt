package com.example.nexora.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.nexora.accessibility.NexoraAccessibilityService
import com.example.nexora.device.ActionResult
import com.example.nexora.device.InstalledAppInfo
import com.example.nexora.device.PhoneController
import com.example.nexora.device.SettingsDestination

class PhoneNavigationEngine(
    private val context: Context,
    private val phoneController: PhoneController
) {
    private var lastLaunchedPackage: String? = null
    private var previousLaunchedPackage: String? = null

    fun getInstalledApps(): List<InstalledAppInfo> = phoneController.getInstalledLaunchableApps()

    fun launchAppByPackage(packageName: String, appName: String? = null): ActionResult {
        val result = phoneController.launchApp(packageName, appName)
        if (result.success) {
            if (lastLaunchedPackage != null && lastLaunchedPackage != packageName) {
                previousLaunchedPackage = lastLaunchedPackage
            }
            lastLaunchedPackage = packageName
        }
        return result
    }

    fun openAppByQuery(query: String): ActionResult {
        val normalized = normalizeBengaliAppName(query.trim().lowercase())
        if (normalized.isBlank()) {
            return ActionResult(false, "কোন অ্যাপ খুলতে চান তা বলুন।")
        }
        val apps = getInstalledApps()
        val exact = apps.firstOrNull { it.appName.equals(normalized, ignoreCase = true) }
        val match = exact ?: apps.firstOrNull {
            it.appName.lowercase().contains(normalized) ||
                it.packageName.lowercase().contains(normalized)
        }
        return if (match != null) {
            launchAppByPackage(match.packageName, match.appName)
        } else {
            ActionResult(false, "\"$query\" নামের কোনো অ্যাপ ডিভাইসে ইনস্টল করা পাওয়া যায়নি।")
        }
    }

    fun goHome(): ActionResult {
        val service = NexoraAccessibilityService.getInstance()
            ?: return ActionResult(
                false,
                "হোম স্ক্রিনে যেতে Permission Manager থেকে NEXORA Accessibility Service চালু করুন।"
            )
        return if (service.performHome()) {
            ActionResult(true, "হোম স্ক্রিনে নিয়ে যাচ্ছি।")
        } else {
            ActionResult(false, "হোম স্ক্রিনে যাওয়া যায়নি।")
        }
    }

    fun goBack(): ActionResult {
        val service = NexoraAccessibilityService.getInstance()
            ?: return ActionResult(
                false,
                "আগের স্ক্রিনে যেতে Permission Manager থেকে NEXORA Accessibility Service চালু করুন।"
            )
        return if (service.performBack()) {
            ActionResult(true, "আগের স্ক্রিনে যাচ্ছি।")
        } else {
            ActionResult(false, "আগের স্ক্রিনে যাওয়া যায়নি।")
        }
    }

    fun showRecentApps(): ActionResult {
        val service = NexoraAccessibilityService.getInstance()
            ?: return ActionResult(
                false,
                "Recent Apps দেখতে Permission Manager থেকে NEXORA Accessibility Service চালু করুন।"
            )
        return if (service.performRecents()) {
            ActionResult(true, "সাম্প্রতিক অ্যাপস (Recent Apps) দেখাচ্ছি।")
        } else {
            ActionResult(false, "Recent Apps খোলা যায়নি।")
        }
    }

    fun switchToOtherApp(): ActionResult {
        val prev = previousLaunchedPackage
        if (!prev.isNullOrBlank()) {
            val match = getInstalledApps().firstOrNull { it.packageName == prev }
            if (match != null) {
                return launchAppByPackage(match.packageName, match.appName)
            }
        }
        return showRecentApps()
    }

    fun openSettings(destination: SettingsDestination): ActionResult =
        phoneController.openSettings(destination)

    fun openOverlayPermissionSettings(): ActionResult {
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(true, "অন্য অ্যাপের ওপর প্রদর্শন (Overlay) অনুমতির সেটিংস খোলা হয়েছে।")
        } catch (e: Exception) {
            ActionResult(false, "Overlay সেটিংস খোলা যায়নি: ${e.localizedMessage ?: "অনুপলব্ধ"}")
        }
    }

    fun setFlashlight(enable: Boolean): ActionResult = phoneController.setFlashlight(enable)

    fun adjustVolume(increase: Boolean): ActionResult = phoneController.adjustMediaVolume(increase)

    fun setVolumePercent(percent: Int): ActionResult = phoneController.setMediaVolumePercent(percent)

    fun createAlarm(hour: Int, minute: Int, label: String): ActionResult =
        phoneController.createAlarm(hour, minute, label)

    fun openNotificationsShade(): ActionResult =
        phoneController.performAccessibilityAction("NOTIFICATIONS")

    fun openQuickSettings(): ActionResult =
        phoneController.performAccessibilityAction("QUICK_SETTINGS")

    private fun normalizeBengaliAppName(raw: String): String {
        return when {
            raw.contains("মেসেঞ্জার") || raw.contains("messenger") -> "messenger"
            raw.contains("হোয়াটসঅ্যাপ") || raw.contains("whatsapp") -> "whatsapp"
            raw.contains("ইউটিউব") || raw.contains("youtube") -> "youtube"
            raw.contains("ফেসবুক") || raw.contains("facebook") -> "facebook"
            raw.contains("ক্রোম") || raw.contains("ব্রাউজার") || raw.contains("chrome") -> "chrome"
            raw.contains("ক্যামেরা") || raw.contains("camera") -> "camera"
            raw.contains("ক্যালকুলেটর") || raw.contains("হিসাব") -> "calculator"
            raw.contains("ঘড়ি") || raw.contains("clock") -> "clock"
            raw.contains("গ্যালারি") || raw.contains("ফটো") || raw.contains("photos") -> "photos"
            raw.contains("ম্যাপ") || raw.contains("maps") -> "maps"
            raw.contains("জিমেইল") || raw.contains("gmail") -> "gmail"
            raw.contains("প্লে স্টোর") || raw.contains("play store") -> "play store"
            raw.contains("সেটিংস") || raw.contains("settings") -> "settings"
            else -> raw
        }
    }
}
