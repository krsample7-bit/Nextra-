package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.nexora.ai.AiBrainReply
import com.example.nexora.ai.AiRepository
import com.example.nexora.ai.ChatTurn
import com.example.nexora.ai.NexoraCommandBrain
import com.example.nexora.calling.CallingEngine
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.data.local.NexoraDatabase
import com.example.nexora.data.preferences.NexoraSettings
import com.example.nexora.data.preferences.UserPreferencesRepository
import com.example.nexora.data.repository.NexoraMemoryRepository
import com.example.nexora.device.PhoneController
import com.example.nexora.messaging.MessagingEngine
import com.example.nexora.navigation.PhoneNavigationEngine
import com.example.nexora.security.SecurityManager
import com.example.nexora.security.SensitiveActionType
import com.example.nexora.voice.VoiceEngine
import com.example.nexora.voice.VoiceUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexoraSystemTest {

    private lateinit var context: Context
    private lateinit var db: NexoraDatabase
    private lateinit var memoryRepository: NexoraMemoryRepository
    private lateinit var securityManager: SecurityManager
    private lateinit var phoneController: PhoneController
    private lateinit var navigationEngine: PhoneNavigationEngine
    private lateinit var messagingEngine: MessagingEngine
    private lateinit var callingEngine: CallingEngine

    private val fakeAi = object : AiRepository {
        override val isLiveCloudAiConnected: Boolean = true
        override suspend fun generateAssistantReply(
            prompt: String,
            history: List<ChatTurn>,
            ownerName: String,
            isOnline: Boolean
        ): AiBrainReply = AiBrainReply("হ্যালো $ownerName, এটি ক্লাউড উত্তর।")
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NexoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        memoryRepository = NexoraMemoryRepository(db.nexoraDao())
        securityManager = SecurityManager(context)
        phoneController = PhoneController(context)
        navigationEngine = PhoneNavigationEngine(context, phoneController)
        messagingEngine = MessagingEngine(context, phoneController)
        callingEngine = CallingEngine(context, phoneController)
    }

    @After
    fun tearDown() {
        phoneController.release()
        db.close()
    }

    private fun createBrain(): NexoraCommandBrain = NexoraCommandBrain(
        phoneController = phoneController,
        navigationEngine = navigationEngine,
        messagingEngine = messagingEngine,
        callingEngine = callingEngine,
        memoryRepository = memoryRepository,
        securityManager = securityManager,
        aiRepository = fakeAi,
        onScheduleReminder = { _, _, _ -> }
    )

    @Test
    fun `security manager blocks OTP PIN and banking passwords`() {
        assertTrue(securityManager.containsBlockedCredentialOrFinancialRequest("আমার বিকাশ পিন 1234 মনে রাখো"))
        assertTrue(securityManager.containsBlockedCredentialOrFinancialRequest("OTP কোড সেভ করো"))
        assertFalse(securityManager.validateMemoryContentForSecrets("ব্যাংক পাসওয়ার্ড", "abc123"))
        assertTrue(securityManager.validateMemoryContentForSecrets("পছন্দের চা", "আদা চা"))
    }

    @Test
    fun `connectivity transition triggers online greeting once per offline-to-online change`() = runTest {
        val prefs = UserPreferencesRepository(context)
        assertFalse(prefs.recordConnectivityTransition(false)) // Initial offline
        assertTrue(prefs.recordConnectivityTransition(true))   // Offline -> Online triggers once
        assertFalse(prefs.recordConnectivityTransition(true))  // Repeated Online does NOT trigger again
        assertFalse(prefs.recordConnectivityTransition(false)) // Online -> Offline
        assertTrue(prefs.recordConnectivityTransition(true))   // Offline -> Online triggers again
    }

    @Test
    fun `command brain enforces confirmation for SMS and handles offline commands`() = runTest {
        val brain = createBrain()
        val settings = NexoraSettings(ownerName = "আরিফ")

        // Offline time command
        val timeOutcome = brain.processInput("এখন কয়টা বাজে?", settings, isOnline = false)
        assertTrue(timeOutcome.isOfflineHandled)
        assertTrue(timeOutcome.responseBn.contains("এখন সময়"))
        assertNull(timeOutcome.pendingSecurityAction)

        // Sensitive SMS requires confirmation
        val smsOutcome = brain.processInput("এসএমএস পাঠাও 01700000000 কে আমি আসছি", settings, isOnline = false)
        assertNotNull(smsOutcome.pendingSecurityAction)
        assertEquals(SensitiveActionType.SEND_SMS, smsOutcome.pendingSecurityAction?.type)
        assertEquals("01700000000", smsOutcome.pendingSecurityAction?.phoneNumber)
        brain.clearDialogState()

        // Offline conversational query explains offline limitation
        val offlineChat = brain.processInput("বাংলাদেশের ইতিহাস বলো", settings, isOnline = false)
        assertTrue(offlineChat.isOfflineHandled)
        assertTrue(offlineChat.responseBn.contains("অফলাইন"))

        // Online conversational query uses AiRepository
        val onlineChat = brain.processInput("বাংলাদেশের ইতিহাস বলো", settings, isOnline = true)
        assertFalse(onlineChat.isOfflineHandled)
        assertTrue(onlineChat.responseBn.contains("আরিফ"))
    }

    @Test
    fun `multi-turn voice dialog confirms messaging and calling safely`() = runTest {
        val brain = createBrain()
        val settings = NexoraSettings(ownerName = "আরিফ", wakeWordPhrase = "NEXORA")

        // Direct number WhatsApp flow -> asks body -> confirmation -> voice affirmative
        val step1 = brain.processInput("NEXORA, হোয়াটসঅ্যাপে 01711111111 কে মেসেজ দাও", settings, isOnline = false)
        assertEquals("কী মেসেজ পাঠাতে চাও?", step1.responseBn)

        val step2 = brain.processInput("তাকে বলো, তুমি কেমন আছো?", settings, isOnline = false)
        assertNotNull(step2.pendingSecurityAction)
        assertEquals(SensitiveActionType.SEND_WHATSAPP, step2.pendingSecurityAction?.type)
        assertEquals("তুমি কেমন আছো?", step2.pendingSecurityAction?.messageBody)
        assertTrue(step2.responseBn.contains("তুমি কেমন আছো?"))

        val step3 = brain.processInput("হ্যাঁ, পাঠিয়ে দাও", settings, isOnline = false)
        assertEquals(true, step3.voiceConfirmationDecision)

        // Calling confirmation + voice cancellation
        val callStep1 = brain.processInput("01822222222 কে কল করো", settings, isOnline = false)
        assertNotNull(callStep1.pendingSecurityAction)
        assertEquals(SensitiveActionType.MAKE_CALL, callStep1.pendingSecurityAction?.type)
        assertEquals("01822222222", callStep1.pendingSecurityAction?.phoneNumber)

        val callCancel = brain.processInput("না, বাতিল করো", settings, isOnline = false)
        assertEquals(false, callCancel.voiceConfirmationDecision)
    }

    @Test
    fun `phone navigation engine reports honestly when accessibility service is disabled`() {
        val homeRes = navigationEngine.goHome()
        assertFalse(homeRes.success)
        assertTrue(homeRes.messageBn.contains("Accessibility Service"))

        val backRes = navigationEngine.goBack()
        assertFalse(backRes.success)
        assertTrue(backRes.messageBn.contains("Accessibility Service"))
    }

    @Test
    fun `voice engine mute pause resume transitions state cleanly`() {
        val voiceEngine = VoiceEngine(context)
        try {
            assertEquals(VoiceUiState.Idle, voiceEngine.voiceState.value)

            voiceEngine.pauseListening()
            assertTrue(voiceEngine.isPaused.value)
            assertEquals(VoiceUiState.Paused, voiceEngine.voiceState.value)

            val muted = voiceEngine.toggleMute()
            assertTrue(muted)
            assertEquals(VoiceUiState.Muted, voiceEngine.voiceState.value)

            val unmuted = voiceEngine.toggleMute()
            assertFalse(unmuted)
            assertFalse(voiceEngine.isPaused.value)
            assertEquals(VoiceUiState.Idle, voiceEngine.voiceState.value)
        } finally {
            voiceEngine.shutdown()
        }
    }

    @Test
    fun `room memory repository saves and deletes local memories`() = runTest {
        val id = memoryRepository.saveMemory(MemoryCategory.NOTE, "মিটিং", "বিকাল ৪টায়")
        val list = memoryRepository.memories.first()
        assertEquals(1, list.size)
        assertEquals("মিটিং", list.first().title)

        memoryRepository.deleteMemory(id)
        val afterDelete = memoryRepository.memories.first()
        assertTrue(afterDelete.isEmpty())
    }
}
