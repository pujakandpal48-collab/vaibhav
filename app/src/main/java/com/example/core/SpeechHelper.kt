package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SpeechState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val isAvailable: Boolean = true
)

class MultilingualSpeechManager(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _state = MutableStateFlow(
        SpeechState(isAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _speakingMessageId.value = utteranceId
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_speakingMessageId.value == utteranceId) {
                            _speakingMessageId.value = null
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_speakingMessageId.value == utteranceId) {
                            _speakingMessageId.value = null
                        }
                    }
                })
            }
        } catch (e: Exception) {
            Log.w("SpeechHelper", "TextToSpeech init failed: ${e.message}")
        }
    }

    fun startListening(
        languageCode: String,
        onFinalResult: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = SpeechState(
                isAvailable = false,
                errorMessage = "Speech recognition is not available on this device."
            )
            return
        }

        stopListening()
        val lang = LanguageRegistry.byCode(languageCode)
        val recognizerInstance = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = recognizerInstance

        recognizerInstance.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(
                    isListening = true,
                    partialText = "",
                    errorMessage = null
                )
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rmsDb = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue. Please check your mic."
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try speaking closer to the mic."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic and try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network needed for voice recognition. Please check your connection."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required for voice questions."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                        "Voice recognizer is busy. Please wait a second."
                    else -> "Voice input stopped. Please try again."
                }
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsDb = 0f,
                    errorMessage = msg
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                _state.value = _state.value.copy(
                    isListening = false,
                    partialText = "",
                    rmsDb = 0f,
                    errorMessage = null
                )
                if (best.isNotEmpty()) {
                    onFinalResult(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    _state.value = _state.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        // For Hinglish, en-IN / hi-IN mixed recognition works best with EXTRA_LANGUAGE_PREFERENCE
        val primaryLocale = if (languageCode == "hinglish") "en-IN" else lang.speechLocale
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryLocale)
            if (languageCode == "hinglish") {
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("hi-IN", "en-IN"))
            } else if (languageCode == "hi") {
                putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", arrayOf("hi-IN", "en-IN"))
            }
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your question in ${lang.name}")
        }

        try {
            recognizerInstance.startListening(intent)
        } catch (e: Exception) {
            Log.e("SpeechHelper", "Failed to start SpeechRecognizer", e)
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "Could not start microphone. Please try typing or retry."
            )
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
            _state.value = _state.value.copy(isListening = false, rmsDb = 0f, partialText = "")
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun speakText(messageId: String, text: String, languageCode: String) {
        if (!ttsReady) return
        if (_speakingMessageId.value == messageId) {
            stopSpeaking()
            return
        }
        val cleanText = text
            .replace(Regex("[*_#`]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1500)
        if (cleanText.isBlank()) return

        val localeTag = when (languageCode) {
            "hinglish" -> "en-IN"
            else -> LanguageRegistry.byCode(languageCode).speechLocale
        }
        val locale = Locale.forLanguageTag(localeTag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.forLanguageTag("en-IN")
        }
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speakingMessageId.value = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
