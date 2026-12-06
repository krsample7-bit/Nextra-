package com.example.nexora

import android.app.Application
import com.example.nexora.ai.AiRepository
import com.example.nexora.ai.FirebaseAiRepository
import com.example.nexora.ai.NexoraCommandBrain
import com.example.nexora.automation.ConnectivityMonitor
import com.example.nexora.automation.NexoraNotificationHelper
import com.example.nexora.automation.NexoraWorkScheduler
import com.example.nexora.calling.CallingEngine
import com.example.nexora.data.local.NexoraDatabase
import com.example.nexora.data.preferences.UserPreferencesRepository
import com.example.nexora.data.repository.NexoraMemoryRepository
import com.example.nexora.device.PhoneController
import com.example.nexora.messaging.MessagingEngine
import com.example.nexora.navigation.PhoneNavigationEngine
import com.example.nexora.security.SecurityManager
import com.example.nexora.voice.VoiceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NexoraAppContainer(private val application: Application) {
    val database: NexoraDatabase by lazy { NexoraDatabase.getInstance(application) }
    val memoryRepository: NexoraMemoryRepository by lazy { NexoraMemoryRepository(database.nexoraDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val securityManager: SecurityManager by lazy { SecurityManager(application) }
    val phoneController: PhoneController by lazy { PhoneController(application) }
    val navigationEngine: PhoneNavigationEngine by lazy { PhoneNavigationEngine(application, phoneController) }
    val messagingEngine: MessagingEngine by lazy { MessagingEngine(application, phoneController) }
    val callingEngine: CallingEngine by lazy { CallingEngine(application, phoneController) }
    val voiceEngine: VoiceEngine by lazy { VoiceEngine(application) }
    val aiRepository: AiRepository by lazy { FirebaseAiRepository() }

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val connectivityMonitor: ConnectivityMonitor by lazy {
        ConnectivityMonitor(
            context = application,
            preferencesRepository = preferencesRepository,
            memoryRepository = memoryRepository,
            onOnlineGreetingSpoken = { greeting ->
                mainScope.launch {
                    voiceEngine.speak(greeting)
                }
            }
        )
    }

    val commandBrain: NexoraCommandBrain by lazy {
        NexoraCommandBrain(
            phoneController = phoneController,
            navigationEngine = navigationEngine,
            messagingEngine = messagingEngine,
            callingEngine = callingEngine,
            memoryRepository = memoryRepository,
            securityManager = securityManager,
            aiRepository = aiRepository,
            onScheduleReminder = { title, message, delayMinutes ->
                NexoraWorkScheduler.scheduleReminder(application, title, message, delayMinutes)
            }
        )
    }
}

class NexoraApplication : Application() {
    lateinit var container: NexoraAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NexoraNotificationHelper.ensureChannels(this)
        container = NexoraAppContainer(this)
        container.connectivityMonitor.start()
        NexoraWorkScheduler.scheduleOnlineReconnectCheck(this)
    }
}
