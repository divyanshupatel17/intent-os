package com.divyanshupatel.intentos.core.input

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.divyanshupatel.intentos.core.util.AppLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceInputManager(private val context: Context) {

    companion object {
        private const val TAG = "VoiceInput"
    }

    private var speechRecognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _result = MutableStateFlow<String?>(null)
    val result: StateFlow<String?> = _result.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun hasAudioPermission(): Boolean {
        val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
        AppLogger.d(TAG, "Audio permission check: granted=$granted")
        return granted
    }

    fun isRecognitionAvailable(): Boolean {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        AppLogger.d(TAG, "Speech recognition available: $available")
        return available
    }

    fun startListening() {
        if (_isListening.value) {
            AppLogger.w(TAG, "Already listening, ignoring startListening()")
            return
        }

        // Always clear previous errors on new attempt
        _error.value = null

        if (!hasAudioPermission()) {
            AppLogger.e(TAG, "Cannot start: RECORD_AUDIO permission not granted")
            _error.value = "Microphone permission required. Please grant it in Settings."
            return
        }

        if (!isRecognitionAvailable()) {
            AppLogger.e(TAG, "Cannot start: Speech recognition not available on device")
            _error.value = "Speech recognition not available. Install/update Google app."
            return
        }

        AppLogger.i(TAG, "Starting speech recognition...")

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)

        val intent =
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                }

        speechRecognizer?.setRecognitionListener(
                object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        AppLogger.d(TAG, "Ready for speech")
                        _isListening.value = true
                        _error.value = null // Clear any stale error
                    }

                    override fun onBeginningOfSpeech() {
                        AppLogger.v(TAG, "User started speaking")
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        AppLogger.d(TAG, "End of speech detected")
                        _isListening.value = false
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f

                        // Non-critical errors: just log, don't show to user
                        if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        ) {
                            AppLogger.d(
                                    TAG,
                                    "Non-critical recognition error: code=$error (ignored)"
                            )
                            return // Don't set error state — user can just tap mic again
                        }

                        val errorMsg = mapErrorCode(error)
                        AppLogger.e(TAG, "Recognition error: code=$error msg=$errorMsg")
                        _error.value = errorMsg
                    }

                    override fun onResults(results: Bundle?) {
                        val matches =
                                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val bestMatch = matches?.firstOrNull()
                        AppLogger.i(TAG, "Final result: \"$bestMatch\"")
                        _result.value = bestMatch
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches =
                                partialResults?.getStringArrayList(
                                        SpeechRecognizer.RESULTS_RECOGNITION
                                )
                        AppLogger.v(TAG, "Partial: \"${matches?.firstOrNull()}\"")
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                }
        )

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            AppLogger.e(TAG, "Failed to start listening", e)
            _error.value = "Failed to start speech recognition: ${e.message}"
        }
    }

    fun stopListening() {
        AppLogger.d(TAG, "Stopping speech recognition")
        speechRecognizer?.stopListening()
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun clearResult() {
        _result.value = null
    }
    fun clearError() {
        _error.value = null
    }

    fun destroy() {
        AppLogger.d(TAG, "Destroying speech recognizer")
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun mapErrorCode(error: Int): String =
            when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone."
                SpeechRecognizer.ERROR_CLIENT -> "Client error. Try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission not granted. Allow in app settings."
                SpeechRecognizer.ERROR_NETWORK -> "Network error. Check internet."
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout. Try again."
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy. Please wait."
                SpeechRecognizer.ERROR_SERVER -> "Server error. Try again later."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap mic and speak."
                11 -> "Speech service not available. Install/update Google app."
                else -> "Recognition error (code: $error)"
            }
}
