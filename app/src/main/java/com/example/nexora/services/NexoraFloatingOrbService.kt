package com.example.nexora.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import com.example.MainActivity
import com.example.nexora.NexoraApplication
import com.example.nexora.automation.NexoraNotificationHelper
import com.example.nexora.orb.FloatingOrbContainerView
import com.example.nexora.voice.VoiceUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NexoraFloatingOrbService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var orbContainer: FloatingOrbContainerView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val notification = NexoraNotificationHelper.buildOrbForegroundNotification(
            this,
            "ভাসমান JARVIS অরব সক্রিয় আছে"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NexoraNotificationHelper.ORB_FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NexoraNotificationHelper.ORB_FOREGROUND_NOTIFICATION_ID, notification)
        }

        attachFloatingOrb()
        _isOrbRunning.value = true
    }

    private fun attachFloatingOrb() {
        val app = application as NexoraApplication
        val container = app.container
        val voiceEngine = container.voiceEngine

        if (!voiceEngine.hasCommandHandler()) {
            voiceEngine.setCommandHandler { spokenText ->
                serviceScope.launch {
                    voiceEngine.setProcessing(spokenText)
                    val s = container.preferencesRepository.getCurrentSettings()
                    val online = container.connectivityMonitor.isOnline.value
                    val outcome = container.commandBrain.processInput(spokenText, s, online)
                    container.memoryRepository.appendChatMessage(
                        role = "USER",
                        text = spokenText,
                        actionSummary = "অরব ভয়েস ইনপুট"
                    )
                    container.memoryRepository.appendChatMessage(
                        role = "ASSISTANT",
                        text = outcome.responseBn,
                        isOfflineFallback = outcome.isOfflineHandled,
                        isPlaceholderAi = outcome.isPlaceholderAi,
                        actionSummary = outcome.actionSummary
                    )
                    if (s.autoSpeakResponses) {
                        voiceEngine.speak(outcome.responseBn)
                    } else {
                        voiceEngine.finishProcessingWithoutSpeech()
                    }
                    if (outcome.pendingSecurityAction != null) {
                        openMainApp()
                    }
                }
            }
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 260
        }

        orbContainer = FloatingOrbContainerView(
            context = this,
            onMoveBy = { dx, dy ->
                val lp = layoutParams ?: return@FloatingOrbContainerView
                lp.x += dx
                lp.y += dy
                try {
                    windowManager?.updateViewLayout(orbContainer, lp)
                } catch (_: Exception) {
                }
            },
            onListenClick = {
                if (!voiceEngine.hasRecordAudioPermission()) {
                    openMainApp()
                } else {
                    voiceEngine.startListening()
                }
            },
            onPauseResumeClick = {
                if (voiceEngine.isPaused.value) {
                    voiceEngine.resumeListening()
                } else {
                    voiceEngine.pauseListening()
                }
            },
            onOpenAppClick = { openMainApp() },
            onCloseClick = {
                serviceScope.launch {
                    container.preferencesRepository.setFloatingOrbEnabled(false)
                    stopSelf()
                }
            }
        )

        try {
            windowManager?.addView(orbContainer, layoutParams)
        } catch (_: Exception) {
            stopSelf()
            return
        }

        serviceScope.launch {
            voiceEngine.voiceState.collect { state ->
                orbContainer?.updateVoiceState(state, voiceEngine.isPaused.value)
            }
        }
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        _isOrbRunning.value = false
        serviceScope.cancel()
        try {
            if (orbContainer != null) {
                windowManager?.removeView(orbContainer)
            }
        } catch (_: Exception) {
        }
        orbContainer = null
    }

    companion object {
        private val _isOrbRunning = MutableStateFlow(false)
        val isOrbRunning: StateFlow<Boolean> = _isOrbRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, NexoraFloatingOrbService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, NexoraFloatingOrbService::class.java))
        }
    }
}
