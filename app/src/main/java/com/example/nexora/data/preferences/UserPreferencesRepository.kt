package com.example.nexora.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexora_user_preferences"
)

data class NexoraSettings(
    val ownerName: String = "মালিক",
    val preferredLanguage: String = "bn-BD",
    val preferredVoiceName: String = "",
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val autoSpeakResponses: Boolean = true,
    val autoListeningEnabled: Boolean = true,
    val wakeWordEnabled: Boolean = false,
    val wakeWordPhrase: String = "হ্যালো নেক্সোরা",
    val floatingOrbEnabled: Boolean = false,
    val onlineNotificationsEnabled: Boolean = true,
    val spokenOnlineGreetingEnabled: Boolean = true,
    val reminderNotificationsEnabled: Boolean = true,
    val scheduledAnnouncementsEnabled: Boolean = false,
    val onlineAiPreferred: Boolean = true,
    val strictSecurityConfirmations: Boolean = true,
    val lastNetworkConnected: Boolean? = null
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val PREFERRED_VOICE_NAME = stringPreferencesKey("preferred_voice_name")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val AUTO_SPEAK_RESPONSES = booleanPreferencesKey("auto_speak_responses")
        val AUTO_LISTENING_ENABLED = booleanPreferencesKey("auto_listening_enabled")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_PHRASE = stringPreferencesKey("wake_word_phrase")
        val FLOATING_ORB_ENABLED = booleanPreferencesKey("floating_orb_enabled")
        val ONLINE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("online_notifications_enabled")
        val SPOKEN_ONLINE_GREETING_ENABLED = booleanPreferencesKey("spoken_online_greeting_enabled")
        val REMINDER_NOTIFICATIONS_ENABLED = booleanPreferencesKey("reminder_notifications_enabled")
        val SCHEDULED_ANNOUNCEMENTS_ENABLED = booleanPreferencesKey("scheduled_announcements_enabled")
        val ONLINE_AI_PREFERRED = booleanPreferencesKey("online_ai_preferred")
        val STRICT_SECURITY_CONFIRMATIONS = booleanPreferencesKey("strict_security_confirmations")
        val LAST_NETWORK_STATE = stringPreferencesKey("last_network_state")
    }

    val settingsFlow: Flow<NexoraSettings> = context.nexoraDataStore.data.map { prefs ->
        NexoraSettings(
            ownerName = prefs[Keys.OWNER_NAME] ?: "মালিক",
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "bn-BD",
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE_NAME] ?: "",
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.0f,
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK_RESPONSES] ?: true,
            autoListeningEnabled = prefs[Keys.AUTO_LISTENING_ENABLED] ?: true,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordPhrase = prefs[Keys.WAKE_WORD_PHRASE] ?: "হ্যালো নেক্সোরা",
            floatingOrbEnabled = prefs[Keys.FLOATING_ORB_ENABLED] ?: false,
            onlineNotificationsEnabled = prefs[Keys.ONLINE_NOTIFICATIONS_ENABLED] ?: true,
            spokenOnlineGreetingEnabled = prefs[Keys.SPOKEN_ONLINE_GREETING_ENABLED] ?: true,
            reminderNotificationsEnabled = prefs[Keys.REMINDER_NOTIFICATIONS_ENABLED] ?: true,
            scheduledAnnouncementsEnabled = prefs[Keys.SCHEDULED_ANNOUNCEMENTS_ENABLED] ?: false,
            onlineAiPreferred = prefs[Keys.ONLINE_AI_PREFERRED] ?: true,
            strictSecurityConfirmations = prefs[Keys.STRICT_SECURITY_CONFIRMATIONS] ?: true,
            lastNetworkConnected = when (prefs[Keys.LAST_NETWORK_STATE]) {
                "ONLINE" -> true
                "OFFLINE" -> false
                else -> null
            }
        )
    }

    suspend fun getCurrentSettings(): NexoraSettings = settingsFlow.first()

    suspend fun updateOwnerName(name: String) {
        context.nexoraDataStore.edit { it[Keys.OWNER_NAME] = name.ifBlank { "মালিক" } }
    }

    suspend fun updatePreferredLanguage(lang: String) {
        context.nexoraDataStore.edit { it[Keys.PREFERRED_LANGUAGE] = lang }
    }

    suspend fun updatePreferredVoice(voiceName: String) {
        context.nexoraDataStore.edit { it[Keys.PREFERRED_VOICE_NAME] = voiceName }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.nexoraDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun updatePitch(pitch: Float) {
        context.nexoraDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setAutoSpeakResponses(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.AUTO_SPEAK_RESPONSES] = enabled }
    }

    suspend fun setAutoListeningEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.AUTO_LISTENING_ENABLED] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun updateWakeWordPhrase(phrase: String) {
        context.nexoraDataStore.edit { it[Keys.WAKE_WORD_PHRASE] = phrase.ifBlank { "হ্যালো নেক্সোরা" } }
    }

    suspend fun setFloatingOrbEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.FLOATING_ORB_ENABLED] = enabled }
    }

    suspend fun setOnlineNotificationsEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ONLINE_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSpokenOnlineGreetingEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.SPOKEN_ONLINE_GREETING_ENABLED] = enabled }
    }

    suspend fun setReminderNotificationsEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.REMINDER_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setScheduledAnnouncementsEnabled(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.SCHEDULED_ANNOUNCEMENTS_ENABLED] = enabled }
    }

    suspend fun setOnlineAiPreferred(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.ONLINE_AI_PREFERRED] = enabled }
    }

    suspend fun setStrictSecurityConfirmations(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.STRICT_SECURITY_CONFIRMATIONS] = enabled }
    }

    suspend fun recordConnectivityTransition(isOnline: Boolean): Boolean {
        var transitionedToOnline = false
        context.nexoraDataStore.edit { prefs ->
            val previous = prefs[Keys.LAST_NETWORK_STATE]
            val next = if (isOnline) "ONLINE" else "OFFLINE"
            if (isOnline && previous == "OFFLINE") {
                transitionedToOnline = true
            }
            prefs[Keys.LAST_NETWORK_STATE] = next
        }
        return transitionedToOnline
    }
}
