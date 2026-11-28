package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.io.File
import java.util.Locale

class UltronAudioManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var restartRunnable: Runnable? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun playMp3Bytes(bytes: ByteArray, onEnded: () -> Unit = {}, onError: (String) -> Unit = {}) {
        stopMp3()
        try {
            val tmpFile = File.createTempFile("ultron_tts_", ".mp3", context.cacheDir)
            tmpFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .build()
                )
                setDataSource(tmpFile.absolutePath)
                setOnCompletionListener {
                    tmpFile.delete()
                    stopMp3()
                    onEnded()
                }
                setOnErrorListener { _, what, extra ->
                    tmpFile.delete()
                    stopMp3()
                    onError("MediaPlayer error ($what/$extra)")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            onError(e.message ?: "Audio playback failed")
        }
    }

    fun stopMp3() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun speakFallback(text: String, rate: Float, pitch: Float) {
        if (!ttsReady) return
        val hasDevanagari = Regex("[\\u0900-\\u097F]").containsMatchIn(text)
        val locale = Locale.forLanguageTag(if (hasDevanagari) "hi-IN" else "en-IN")
        tts?.language = locale
        tts?.setSpeechRate(rate.coerceIn(0.75f, 1.35f))
        tts?.setPitch(pitch.coerceIn(0.8f, 1.3f))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ultron_tts_${System.currentTimeMillis()}")
    }

    fun stopAllAudio() {
        stopMp3()
        runCatching { tts?.stop() }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        languageTag: String,
        continuousMode: Boolean,
        onStarted: () -> Unit,
        onPartial: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit,
        onEnded: () -> Unit
    ) {
        mainHandler.post {
            stopListeningInternal()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onError("Speech recognition service is not available on this device.")
                return@post
            }

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onStarted()
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client recognition error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech matched"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                        SpeechRecognizer.ERROR_SERVER -> "Speech server error"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                        else -> "Microphone error ($error)"
                    }
                    onError(msg)
                    if (continuousMode && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        onEnded()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val phrase = matches?.firstOrNull()?.trim().orEmpty()
                    if (phrase.isNotEmpty()) {
                        onFinalResult(phrase)
                    }
                    onEnded()
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val phrase = matches?.firstOrNull()?.trim().orEmpty()
                    if (phrase.isNotEmpty()) {
                        onPartial(phrase)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching {
                recognizer.startListening(intent)
            }.onFailure {
                onError(it.message ?: "Could not start microphone")
            }
        }
    }

    fun scheduleRestart(delayMs: Long = 650L, block: () -> Unit) {
        cancelScheduledRestart()
        val runnable = Runnable { block() }
        restartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    fun cancelScheduledRestart() {
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    fun stopListening() {
        cancelScheduledRestart()
        mainHandler.post { stopListeningInternal() }
    }

    private fun stopListeningInternal() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        stopListening()
        stopAllAudio()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
