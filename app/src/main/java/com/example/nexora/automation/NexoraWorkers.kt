package com.example.nexora.automation

import android.content.Context
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.nexora.data.local.NexoraDatabase
import com.example.nexora.data.preferences.UserPreferencesRepository
import com.example.nexora.data.repository.NexoraMemoryRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "NEXORA রিমাইন্ডার"
        val message = inputData.getString(KEY_MESSAGE) ?: "আপনার নির্ধারিত সময় হয়েছে।"

        val prefs = UserPreferencesRepository(applicationContext)
        val settings = prefs.getCurrentSettings()
        val repo = NexoraMemoryRepository(NexoraDatabase.getInstance(applicationContext).nexoraDao())

        repo.logNotification(title = title, body = message, type = "REMINDER")
        if (settings.reminderNotificationsEnabled) {
            NexoraNotificationHelper.showReminderNotification(
                context = applicationContext,
                title = title,
                body = message
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "reminder_title"
        const val KEY_MESSAGE = "reminder_message"
    }
}

class ScheduledAnnouncementWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext)
        val settings = prefs.getCurrentSettings()
        if (!settings.scheduledAnnouncementsEnabled) return Result.success()

        val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val title = "NEXORA সময়সূচি ঘোষণা"
        val body = "শুভেচ্ছা ${settings.ownerName}! এখন সময় $timeText। NEXORA AI আপনার সেবায় প্রস্তুত।"

        val repo = NexoraMemoryRepository(NexoraDatabase.getInstance(applicationContext).nexoraDao())
        repo.logNotification(title = title, body = body, type = "ANNOUNCEMENT")
        NexoraNotificationHelper.showReminderNotification(
            context = applicationContext,
            title = title,
            body = body,
            notificationId = 3001
        )
        return Result.success()
    }
}

class ConnectivityReconnectWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext)
        val transitioned = prefs.recordConnectivityTransition(true)
        val settings = prefs.getCurrentSettings()
        if (transitioned && settings.onlineNotificationsEnabled) {
            val greeting = "হ্যালো! NEXORA AI আবার অনলাইনে প্রস্তুত।"
            val repo = NexoraMemoryRepository(NexoraDatabase.getInstance(applicationContext).nexoraDao())
            repo.logNotification(title = "NEXORA AI অনলাইন", body = greeting, type = "CONNECTIVITY")
            NexoraNotificationHelper.showOnlineGreetingNotification(applicationContext)
        }
        return Result.success()
    }
}

object NexoraWorkScheduler {
    private const val ANNOUNCEMENT_WORK_NAME = "nexora_scheduled_announcements"
    private const val RECONNECT_WORK_NAME = "nexora_connectivity_reconnect"

    private fun getWorkManager(context: Context): WorkManager {
        val appContext = context.applicationContext
        if (!WorkManager.isInitialized()) {
            try {
                WorkManager.initialize(appContext, Configuration.Builder().build())
            } catch (_: IllegalStateException) {
                // Already initialized concurrently
            }
        }
        return WorkManager.getInstance(appContext)
    }

    fun scheduleReminder(context: Context, title: String, message: String, delayMinutes: Long) {
        val data = Data.Builder()
            .putString(ReminderWorker.KEY_TITLE, title)
            .putString(ReminderWorker.KEY_MESSAGE, message)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMinutes.coerceAtLeast(1L), TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        getWorkManager(context).enqueue(request)
    }

    fun setScheduledAnnouncements(context: Context, enabled: Boolean) {
        val wm = getWorkManager(context)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<ScheduledAnnouncementWorker>(
                6, TimeUnit.HOURS
            ).build()
            wm.enqueueUniquePeriodicWork(
                ANNOUNCEMENT_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            wm.cancelUniqueWork(ANNOUNCEMENT_WORK_NAME)
        }
    }

    fun scheduleOnlineReconnectCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<ConnectivityReconnectWorker>()
            .setConstraints(constraints)
            .build()
        getWorkManager(context).enqueueUniqueWork(
            RECONNECT_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
