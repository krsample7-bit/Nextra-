package com.example.nexora.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data class Listening(val partialText: String = "", val rmsDb: Float = 0f) : VoiceUiState
    data class Processing(val transcript: String = "") : VoiceUiState
    data class Speaking(val text: String) : VoiceUiState
    data object Paused : VoiceUiState
    data object Muted : VoiceUiState
    data class Error(val messageBn: String) : VoiceUiState
}

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String
)

class VoiceEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isRecognitionSessionActive = AtomicBoolean(false)

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _speechRecognitionAvailable = MutableStateFlow(
        SpeechRecognizer.isRecognitionAvailable(context)
    )
    val speechRecognitionAvailable: StateFlow<Boolean> = _speechRecognitionAvailable.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var commandHandler: ((String) -> Unit)? = null

    private var speechRate: Float = 1.0f
    private var pitch: Float = 1.0f
    private var preferredVoiceName: String = ""
    private var autoListeningMode: Boolean = true
    private var onTtsCompletedCallback: (() -> Unit)? = null
    private var pendingAutoListenRunnable: Runnable? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    fun setCommandHandler(handler: (String) -> Unit) {
        commandHandler = handler
    }

    fun hasCommandHandler(): Boolean = commandHandler != null

    fun setAutoListeningMode(enabled: Boolean) {
        autoListeningMode = enabled
        if (!enabled) {
            cancelScheduledAutoListen()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val bnBd = Locale("bn", "BD")
            val bnIn = Locale("bn", "IN")
            val resBd = engine.setLanguage(bnBd)
            if (resBd == TextToSpeech.LANG_MISSING_DATA || resBd == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(bnIn)
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        if (_voiceState.value is VoiceUiState.Speaking) {
                            _voiceState.value = currentRestingState()
                        }
                        onTtsCompletedCallback?.invoke()
                        onTtsCompletedCallback = null
                        scheduleAutoListenIfEligible()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        if (_voiceState.value is VoiceUiState.Speaking) {
                            _voiceState.value = currentRestingState()
                        }
                        onTtsCompletedCallback?.invoke()
                        onTtsCompletedCallback = null
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        if (_voiceState.value is VoiceUiState.Speaking) {
                            _voiceState.value = currentRestingState()
                        }
                        onTtsCompletedCallback?.invoke()
                        onTtsCompletedCallback = null
                    }
                }
            })
            refreshVoices()
            applyVoiceSettings(preferredVoiceName, speechRate, pitch)
            _isTtsReady.value = true
        } else {
            _isTtsReady.value = false
        }
    }

    private fun currentRestingState(): VoiceUiState = when {
        _isMuted.value -> VoiceUiState.Muted
        _isPaused.value -> VoiceUiState.Paused
        else -> VoiceUiState.Idle
    }

    private fun refreshVoices() {
        val voices = try {
            tts?.voices?.filter { it.locale.language == "bn" || it.locale.language == "en" }
                ?.sortedWith(
                    compareByDescending<android.speech.tts.Voice> { it.locale.language == "bn" }
                        .thenBy { it.name }
                )
                ?.map { voice ->
                    val langLabel = if (voice.locale.language == "bn") "বাংলা" else "English"
                    VoiceOption(
                        name = voice.name,
                        displayLabel = "$langLabel (${voice.locale.displayCountry.ifBlank { voice.locale.country }}) • ${voice.name.takeLast(14)}",
                        localeTag = voice.locale.toLanguageTag()
                    )
                } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        _availableVoices.value = voices
    }

    fun applyVoiceSettings(voiceName: String, rate: Float, pitchValue: Float) {
        preferredVoiceName = voiceName
        speechRate = rate.coerceIn(0.6f, 1.5f)
        pitch = pitchValue.coerceIn(0.6f, 1.5f)
        val engine = tts ?: return
        engine.setSpeechRate(speechRate)
        engine.setPitch(pitch)
        if (voiceName.isNotBlank()) {
            try {
                val match = engine.voices?.firstOrNull { it.name == voiceName }
                if (match != null) {
                    engine.voice = match
                }
            } catch (_: Exception) {
            }
        }
    }

    fun setProcessing(transcript: String) {
        cancelScheduledAutoListen()
        _voiceState.value = VoiceUiState.Processing(transcript)
    }

    fun finishProcessingWithoutSpeech() {
        if (_voiceState.value is VoiceUiState.Processing) {
            _voiceState.value = currentRestingState()
            scheduleAutoListenIfEligible()
        }
    }

    fun speak(text: String, onCompleted: (() -> Unit)? = null) {
        val clean = text.trim()
        if (clean.isBlank()) {
            onCompleted?.invoke()
            scheduleAutoListenIfEligible()
            return
        }
        cancelScheduledAutoListen()
        val engine = tts
        if (engine == null || !_isTtsReady.value) {
            _voiceState.value = currentRestingState()
            onCompleted?.invoke()
            return
        }
        onTtsCompletedCallback = onCompleted
        _voiceState.value = VoiceUiState.Speaking(clean)
        val utteranceId = "nexora_${System.currentTimeMillis()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        onTtsCompletedCallback = null
        if (_voiceState.value is VoiceUiState.Speaking) {
            _voiceState.value = currentRestingState()
        }
    }

    fun pauseListening() {
        _isPaused.value = true
        cancelScheduledAutoListen()
        stopListeningInternal()
        _voiceState.value = if (_isMuted.value) VoiceUiState.Muted else VoiceUiState.Paused
    }

    fun resumeListening() {
        _isPaused.value = false
        if (_isMuted.value) {
            _voiceState.value = VoiceUiState.Muted
            return
        }
        _voiceState.value = VoiceUiState.Idle
        startListening()
    }

    fun toggleMute(): Boolean {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        if (nextMuted) {
            cancelScheduledAutoListen()
            stopListeningInternal()
            _voiceState.value = VoiceUiState.Muted
        } else {
            _isPaused.value = false
            _voiceState.value = VoiceUiState.Idle
            if (autoListeningMode) {
                scheduleAutoListenIfEligible(delayMs = 250L)
            }
        }
        return nextMuted
    }

    fun scheduleAutoListenIfEligible(delayMs: Long = 450L) {
        cancelScheduledAutoListen()
        if (!autoListeningMode || _isPaused.value || _isMuted.value) return
        if (!hasRecordAudioPermission() || !SpeechRecognizer.isRecognitionAvailable(context)) return

        val runnable = Runnable {
            if (autoListeningMode &&
                !_isPaused.value &&
                !_isMuted.value &&
                _voiceState.value !is VoiceUiState.Speaking &&
                _voiceState.value !is VoiceUiState.Processing
            ) {
                startListening()
            }
        }
        pendingAutoListenRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelScheduledAutoListen() {
        pendingAutoListenRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingAutoListenRunnable = null
    }

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বাংলায় বলুন...")
        }
    }

    fun startListening(onResultOverride: ((String) -> Unit)? = null) {
        if (onResultOverride != null) {
            commandHandler = onResultOverride
        }
        if (_isMuted.value) {
            _voiceState.value = VoiceUiState.Muted
            return
        }
        _isPaused.value = false
        cancelScheduledAutoListen()

        if (!hasRecordAudioPermission()) {
            _voiceState.value = VoiceUiState.Error("মাইক্রোফোন অনুমতি দেওয়া হয়নি।")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _speechRecognitionAvailable.value = false
            _voiceState.value = VoiceUiState.Error("এই ডিভাইসে সিস্টেম Speech Recognizer সার্ভিস পাওয়া যায়নি।")
            return
        }
        _speechRecognitionAvailable.value = true

        // Prevent overlapping SpeechRecognizer sessions
        if (!isRecognitionSessionActive.compareAndSet(false, true)) {
            return
        }

        mainHandler.post {
            stopSpeaking()
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _voiceState.value = VoiceUiState.Listening()
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {
                            val current = _voiceState.value
                            if (current is VoiceUiState.Listening) {
                                _voiceState.value = current.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                            }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {}

                        override fun onError(error: Int) {
                            isRecognitionSessionActive.set(false)
                            if (_isPaused.value || _isMuted.value) {
                                _voiceState.value = currentRestingState()
                                return
                            }
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "অডিও রেকর্ডিংয়ে সমস্যা হয়েছে।"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "মাইক্রোফোন অনুমতি প্রয়োজন।"
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "স্পিচ সার্ভিসে নেটওয়ার্ক সমস্যা হয়েছে। টেক্সট লিখেও কমান্ড দিতে পারবেন।"
                                SpeechRecognizer.ERROR_NO_MATCH -> "আপনার কথা স্পষ্ট শোনা যায়নি। আবার বলুন বা মাইক চাপুন।"
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "ভয়েস রিকগনাইজার ব্যস্ত আছে।"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কোনো কথা শোনা যায়নি — শুনতে মাইকে ট্যাপ করুন।"
                                else -> "ভয়েস ইনপুট গ্রহণ করা যায়নি (কোড $error)।"
                            }
                            _voiceState.value = VoiceUiState.Error(msg)
                        }

                        override fun onResults(results: Bundle?) {
                            isRecognitionSessionActive.set(false)
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull().orEmpty().trim()
                            if (text.isNotBlank()) {
                                _voiceState.value = VoiceUiState.Processing(text)
                                commandHandler?.invoke(text)
                            } else {
                                _voiceState.value = VoiceUiState.Error("কোনো বাংলা কমান্ড শনাক্ত হয়নি।")
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull().orEmpty()
                            if (partial.isNotBlank()) {
                                val current = _voiceState.value
                                val rms = (current as? VoiceUiState.Listening)?.rmsDb ?: 2f
                                _voiceState.value = VoiceUiState.Listening(partialText = partial, rmsDb = rms)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
                _voiceState.value = VoiceUiState.Listening()
                speechRecognizer?.startListening(buildRecognizerIntent())
            } catch (e: Exception) {
                isRecognitionSessionActive.set(false)
                _voiceState.value = VoiceUiState.Error("ভয়েস ইঞ্জিন চালু করা যায়নি: ${e.localizedMessage ?: "ত্রুটি"}")
            }
        }
    }

    private fun stopListeningInternal() {
        isRecognitionSessionActive.set(false)
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
        }
    }

    fun stopListening() {
        cancelScheduledAutoListen()
        stopListeningInternal()
        if (_voiceState.value is VoiceUiState.Listening) {
            _voiceState.value = currentRestingState()
        }
    }

    fun clearError() {
        if (_voiceState.value is VoiceUiState.Error) {
            _voiceState.value = currentRestingState()
        }
    }

    fun shutdown() {
        cancelScheduledAutoListen()
        isRecognitionSessionActive.set(false)
        try {
            speechRecognizer?.destroy()
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
    }
}
