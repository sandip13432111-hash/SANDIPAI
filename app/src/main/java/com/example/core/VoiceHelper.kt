package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import java.util.UUID

private const val TAG = "VoiceHelper"

class VoiceHelper(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var isReleased = false
    private var pendingSpeak: Pair<String, String>? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var onFinalResultCallback: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (isReleased) return@TextToSpeech
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                    })
                    val queued = pendingSpeak
                    pendingSpeak = null
                    if (queued != null) {
                        speak(queued.first, queued.second)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
            ttsReady = false
        }
    }

    fun languageToTag(language: String): String = when (language) {
        "Hindi" -> "hi-IN"
        "Spanish" -> "es-ES"
        "French" -> "fr-FR"
        "German" -> "de-DE"
        "Japanese" -> "ja-JP"
        else -> Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
    }

    fun buildRecognizerIntent(language: String): Intent {
        val localeTag = languageToTag(language)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to SANDIP AI...")
        }
    }

    fun hasSystemSpeechActivity(): Boolean {
        val probe = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return probe.resolveActivity(context.packageManager) != null
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {}
        speechRecognizer = null
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (isReleased) return null
        speechRecognizer?.let { return it }
        return try {
            SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        if (isReleased) return
                        _isListening.value = true
                        _errorMessage.value = null
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        if (isReleased) return
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        if (isReleased) return
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        if (isReleased) return
                        Log.w(TAG, "SpeechRecognizer error code=$error")
                        _isListening.value = false
                        _rmsLevel.value = 0f

                        if (error == SpeechRecognizer.ERROR_NO_MATCH && _partialText.value.isNotBlank()) {
                            val recovered = _partialText.value.trim()
                            _errorMessage.value = null
                            onFinalResultCallback?.invoke(recovered)
                            return
                        }

                        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                            error == SpeechRecognizer.ERROR_CLIENT ||
                            error == SpeechRecognizer.ERROR_SERVER
                        ) {
                            destroyRecognizer()
                        }

                        _errorMessage.value = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Awaz samajh nahi aayi. Mic dabakar dobara bolo."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch sunai nahi diya. Mic dabakar phir try karo."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission zaroori hai."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Voice ke liye internet connection check karo."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Mic audio record nahi ho paya. Neeche type karke bhi puch sakte ho."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Voice engine busy tha — ek baar phir mic tap karo."
                            SpeechRecognizer.ERROR_CLIENT ->
                                "Voice service reset ho rahi hai — dubara mic tap karo."
                            SpeechRecognizer.ERROR_SERVER ->
                                "Voice server error. Dobara try karo ya neeche type karo."
                            12 /* ERROR_LANGUAGE_NOT_SUPPORTED */,
                            13 /* ERROR_LANGUAGE_UNAVAILABLE */ ->
                                "Ye language voice pack device par available nahi hai. Settings me English try karo."
                            else -> "Voice input ruk gaya. Dobara tap karo ya neeche type karo."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        if (isReleased) return
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim().ifEmpty {
                            _partialText.value.trim()
                        }
                        _partialText.value = text
                        if (text.isNotEmpty()) {
                            _errorMessage.value = null
                            onFinalResultCallback?.invoke(text)
                        } else {
                            _errorMessage.value = "Awaz samajh nahi aayi. Dobara bolo."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (isReleased) return
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull().orEmpty()
                        if (partial.isNotBlank()) {
                            _partialText.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }.also { speechRecognizer = it }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create SpeechRecognizer", e)
            null
        }
    }

    fun startListening(
        language: String = "English",
        onUnavailable: (() -> Unit)? = null,
        onFinalResult: (String) -> Unit
    ) {
        if (isReleased) return
        stopSpeaking()
        _errorMessage.value = null
        _partialText.value = ""
        onFinalResultCallback = onFinalResult

        mainHandler.post {
            if (isReleased) return@post
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                Log.w(TAG, "SpeechRecognizer is not available on this device.")
                if (onUnavailable != null) {
                    onUnavailable()
                } else {
                    _errorMessage.value = "Is device par voice recognition available nahi hai. Neeche type karke voice chat use karo."
                }
                return@post
            }

            val recognizer = ensureRecognizer()
            if (recognizer == null) {
                if (onUnavailable != null) {
                    onUnavailable()
                } else {
                    _errorMessage.value = "Voice mic start nahi ho paya. Neeche type karke reply sun sakte ho."
                }
                return@post
            }

            val intent = buildRecognizerIntent(language)
            try {
                recognizer.cancel()
                _isListening.value = true
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "startListening failed", e)
                _isListening.value = false
                destroyRecognizer()
                if (onUnavailable != null) {
                    onUnavailable()
                } else {
                    _errorMessage.value = e.localizedMessage ?: "Voice listening start nahi ho payi."
                }
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {}
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun speak(text: String, language: String = "English") {
        if (isReleased || text.isBlank()) return
        if (!ttsReady) {
            pendingSpeak = text to language
            return
        }
        val targetLocale = when (language) {
            "Hindi" -> Locale.forLanguageTag("hi-IN")
            "Spanish" -> Locale.forLanguageTag("es-ES")
            "French" -> Locale.forLanguageTag("fr-FR")
            "German" -> Locale.forLanguageTag("de-DE")
            "Japanese" -> Locale.forLanguageTag("ja-JP")
            else -> Locale.US
        }
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), "Code block omitted.")
            .replace(Regex("[*_#`>]"), "")
            .trim()
        if (cleanText.isEmpty()) return
        try {
            val langResult = tts?.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val fallbackResult = tts?.setLanguage(Locale.getDefault())
                if (fallbackResult == TextToSpeech.LANG_MISSING_DATA || fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.US
                }
            }
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed", e)
            _isSpeaking.value = false
        }
    }

    fun stopSpeaking() {
        pendingSpeak = null
        try {
            tts?.stop()
        } catch (_: Exception) {}
        _isSpeaking.value = false
    }

    fun setError(message: String) {
        _errorMessage.value = message
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun release() {
        isReleased = true
        pendingSpeak = null
        mainHandler.removeCallbacksAndMessages(null)
        stopListening()
        stopSpeaking()
        destroyRecognizer()
        try {
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
    }
}
