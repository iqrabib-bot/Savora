package com.example.services.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class VoiceIntroService(private val context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeak = false
    private var pendingIsEnabled = true
    private val tag = "VoiceIntroService"

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(tag, "Failed to instantiate TextToSpeech engine: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e(tag, "US Locale language not supported in TTS engine")
            } else {
                // Pitch slightly higher for a friendly, natural female voice profile (e.g., 1.15f)
                tts?.setPitch(1.15f)
                tts?.setSpeechRate(0.95f) // Slightly slower and clearer pronunciation
                
                // Select a high-quality female voice if available from device voices
                try {
                    val voices = tts?.voices
                    if (!voices.isNullOrEmpty()) {
                        // Find any voice containing "female" or an elegant US local/network female voice model
                        val femaleVoice = voices.find { voice ->
                            val name = voice.name.lowercase()
                            voice.locale.language == "en" && (
                                name.contains("female") || 
                                name.contains("network") || 
                                name.contains("sfg") || 
                                name.contains("local")
                            )
                        } ?: voices.find { it.locale.language == "en" && !it.isNetworkConnectionRequired }
                        
                        if (femaleVoice != null) {
                            tts?.voice = femaleVoice
                            Log.d(tag, "Selected best female voice: ${femaleVoice.name}")
                        }
                    }
                } catch (e: Exception) {
                    Log.d(tag, "Exception during voice selection: ${e.message}")
                }

                isInitialized = true
                Log.d(tag, "TTS Voice successfully initialized")
                
                if (pendingSpeak) {
                    pendingSpeak = false
                    speakSavora(pendingIsEnabled)
                }
            }
        } else {
            Log.e(tag, "TTS Initialization failed with state: $status")
        }
    }

    fun speakSavora(isEnabled: Boolean = true) {
        if (!isEnabled) {
            Log.d(tag, "TTS announcement requested but disabled via user settings.")
            return
        }
        if (isInitialized && tts != null) {
            try {
                // Speak Savora greeting with queue flush mode
                tts?.speak("Welcome to Savora", TextToSpeech.QUEUE_FLUSH, null, "SavoraSplashGreeting")
                Log.d(tag, "Playing TTS verbal announcement: Welcome to Savora")
            } catch (e: Exception) {
                Log.e(tag, "Failed to execute speak operation: ${e.message}")
            }
        } else {
            Log.w(tag, "TTS not fully initialized yet. Queueing fallback...")
            pendingSpeak = true
            pendingIsEnabled = isEnabled
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
            Log.d(tag, "TTS resources released successfully")
        } catch (e: Exception) {
            Log.e(tag, "Failed to shut down TTS resources: ${e.message}")
        }
    }
}
