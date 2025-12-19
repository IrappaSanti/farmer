package com.example.farmer.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.example.farmer.speech.STTManager.Companion.REQUEST_CODE_AUDIO_PERMISSION

class STTManager private constructor(private val context: Context) {

    // Singleton pattern - one instance for entire app
    companion object {
        @Volatile
        private var INSTANCE: STTManager? = null

        const val REQUEST_CODE_AUDIO_PERMISSION = 100
        const val ERROR_PERMISSION_DENIED = -1

        fun getInstance(context: Context): STTManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: STTManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var callback: STTCallback? = null

    // Interface for callbacks
    interface STTCallback {
        fun onResult(text: String)
        fun onError(errorCode: Int, errorMessage: String)
        fun onStartListening()
        fun onStopListening()
    }

    // Initialize SpeechRecognizer
    fun initialize() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            setupRecognitionListener()
        }
    }

    // Check if microphone permission is granted
    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Request permission (for Activity)
    fun requestPermission(activity: FragmentActivity) {
        activity.requestPermissions(
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQUEST_CODE_AUDIO_PERMISSION
        )
    }

    // Request permission (for Fragment)
    fun requestPermission(fragment: Fragment) {
        fragment.requestPermissions(
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQUEST_CODE_AUDIO_PERMISSION
        )
    }

    // Start listening to speech
    fun startListening(callback: STTCallback) {
        if (!hasPermission()) {
            callback.onError(ERROR_PERMISSION_DENIED, "Microphone permission not granted")
            return
        }

        if (isListening) {
            stopListening()
        }

        this.callback = callback

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US") // Change language as needed
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true) // Get partial results
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.startListening(intent)
        isListening = true
        callback.onStartListening()
    }

    // Stop listening
    fun stopListening() {
        speechRecognizer?.stopListening()
        isListening = false
        callback?.onStopListening()
    }

    // Cancel listening
    fun cancel() {
        speechRecognizer?.cancel()
        isListening = false
        callback?.onStopListening()
    }

    // Setup recognition listener
    private fun setupRecognitionListener() {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                // Ready to receive speech
            }

            override fun onBeginningOfSpeech() {
                // User started speaking
            }

            override fun onRmsChanged(rmsdB: Float) {
                // Audio level changed (can be used for visual feedback)
            }

            override fun onBufferReceived(buffer: ByteArray?) {
                // Audio buffer received
            }

            override fun onEndOfSpeech() {
                // User stopped speaking
                isListening = false
                callback?.onStopListening()
            }

            override fun onError(error: Int) {
                isListening = false
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permission denied"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                    else -> "Unknown error"
                }
                callback?.onError(error, errorMessage)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.get(0) ?: ""
                callback?.onResult(text)
                isListening = false
            }

            override fun onPartialResults(partialResults: Bundle?) {
                // Get partial results while user is speaking
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partialText = matches?.get(0) ?: ""
                // You can use this for real-time text display
            }

            override fun onEvent(eventType: Int, params: Bundle?) {
                // Additional events
            }
        })
    }

    // Clean up resources
    fun destroy() {
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        callback = null
    }

}