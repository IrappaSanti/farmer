package com.example.farmer.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.*

class TTSManager private constructor(private val context: Context) {

    companion object {
        @Volatile
        private var INSTANCE: TTSManager? = null

        fun getInstance(context: Context): TTSManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TTSManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    private var callback: TTSCallback? = null

    // Interface for callbacks
    interface TTSCallback {
        fun onStart(utteranceId: String)
        fun onDone(utteranceId: String)
        fun onError(utteranceId: String)
    }

    // Initialize TTS engine
    fun initialize(callback: TTSCallback? = null, defaultLanguage: String = "en") {
        this.callback = callback

        textToSpeech = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech?.setLanguage(Locale(defaultLanguage))

                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // Language not supported, fallback to default
                    textToSpeech?.setLanguage(Locale.getDefault())
                }

                isInitialized = true
                setupUtteranceListener()
            } else {
                isInitialized = false
            }
        }
    }

    // Setup utterance progress listener
    private fun setupUtteranceListener() {
        textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                utteranceId?.let { callback?.onStart(it) }
            }

            override fun onDone(utteranceId: String?) {
                utteranceId?.let { callback?.onDone(it) }
            }

            override fun onError(utteranceId: String?) {
                utteranceId?.let { callback?.onError(it) }
            }
        })
    }

    // Speak text
    fun speak(text: String, utteranceId: String = UUID.randomUUID().toString()) {
        if (!isInitialized) {
            return
        }

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }

        textToSpeech?.speak(text, TextToSpeech.QUEUE_ADD, params, utteranceId)
    }

    // Speak text and clear queue
    fun speakNow(text: String, utteranceId: String = UUID.randomUUID().toString()) {
        if (!isInitialized) {
            return
        }

        stop() // Clear queue first

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }

        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    // Stop speaking
    fun stop() {
        textToSpeech?.stop()
    }

    // Set speech rate (0.5 to 2.0, 1.0 is normal)
    fun setSpeechRate(rate: Float) {
        textToSpeech?.setSpeechRate(rate)
    }

    // Set pitch (0.5 to 2.0, 1.0 is normal)
    fun setPitch(pitch: Float) {
        textToSpeech?.setPitch(pitch)
    }

    // Set language
    fun setLanguage(languageCode: String): Boolean {
        val result = textToSpeech?.setLanguage(Locale(languageCode))
        return result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
    }

    // Check if TTS is initialized
    fun isReady(): Boolean = isInitialized

    // Check if TTS is speaking
    fun isSpeaking(): Boolean = textToSpeech?.isSpeaking ?: false

    // Shutdown TTS engine
    fun shutdown() {
        stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        isInitialized = false
        callback = null
    }
}