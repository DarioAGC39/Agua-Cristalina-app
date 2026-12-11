package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class PurchaseVoiceHelper(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var isTtsUsable = false
    private var pendingSpeak = false

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    if (engine != null) {
                        configureFriendlyCartoonVoice(engine)
                        isReady = true
                        if (pendingSpeak) {
                            pendingSpeak = false
                            speakNow(engine)
                        }
                    }
                } else {
                    isReady = true
                    isTtsUsable = false
                    if (pendingSpeak) {
                        pendingSpeak = false
                        playFallbackCheerfulChime()
                    }
                }
            }
        }.onFailure {
            isReady = true
            isTtsUsable = false
        }
    }

    private fun configureFriendlyCartoonVoice(engine: TextToSpeech) {
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )

        val selectedVoice = pickFriendlySpanishVoice(engine)
        if (selectedVoice != null) {
            engine.voice = selectedVoice
            isTtsUsable = true
        } else {
            val locales = listOf(
                Locale("es", "CO"),
                Locale("es", "419"),
                Locale("es", "US"),
                Locale("es", "ES"),
                Locale("es")
            )
            var matched = false
            for (loc in locales) {
                val res = engine.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    matched = true
                    break
                }
            }
            isTtsUsable = matched
        }

        // Elevated pitch + upbeat speech rate for an animated, friendly cartoon-like tone
        engine.setPitch(1.75f)
        engine.setSpeechRate(1.06f)
    }

    private fun pickFriendlySpanishVoice(engine: TextToSpeech): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val spanishVoices = voices.filter {
            it.locale.language.equals("es", ignoreCase = true)
        }
        if (spanishVoices.isEmpty()) return null

        val femaleTokens = setOf(
            "female", "fem", "mujer", "eef", "eea", "eec", "sfb", "esf", "sfe", "sab",
            "paola", "monica", "lucia", "elena", "sofia", "camila", "conchita",
            "penelope", "marisol", "lupe", "mia", "valentina", "isabela"
        )
        val maleTokens = setOf(
            "male", "hombre", "varon", "eed", "esd", "esc", "esg", "esj", "esm", "sfd",
            "jorge", "diego", "enrique", "carlos", "miguel", "raul", "tomas", "andres",
            "pedro", "mateo", "antonio", "sergio"
        )

        return spanishVoices.maxByOrNull { voice ->
            var score = 0
            val tokens = voice.name.lowercase(Locale.ROOT)
                .split('-', '_', '.', ' ')
                .filter { it.isNotBlank() }
                .toSet()
            val features = voice.features.orEmpty().map { it.lowercase(Locale.ROOT) }

            val hasFemaleFeature = features.any { it.contains("female") }
            val hasMaleFeature = features.any { it.contains("male") && !it.contains("female") }

            if (hasFemaleFeature || tokens.any { it in femaleTokens }) score += 120
            if (hasMaleFeature || tokens.any { it in maleTokens }) score -= 120

            if (!voice.isNetworkConnectionRequired) score += 35
            when (voice.locale.country.uppercase(Locale.ROOT)) {
                "CO" -> score += 20
                "419", "MX", "US" -> score += 15
                "ES" -> score += 5
            }
            score -= (voice.latency / 100)
            score
        }
    }

    fun speakThankYou() {
        val engine = tts
        if (!isReady || engine == null) {
            pendingSpeak = true
            return
        }
        if (isTtsUsable) {
            speakNow(engine)
        } else {
            playFallbackCheerfulChime()
        }
    }

    private fun speakNow(engine: TextToSpeech) {
        runCatching {
            engine.setPitch(1.75f)
            engine.setSpeechRate(1.06f)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val result = engine.speak(
                "¡Muchas gracias por tu compra!",
                TextToSpeech.QUEUE_FLUSH,
                params,
                "agua_purchase_thank_you_${System.currentTimeMillis()}"
            )
            if (result != TextToSpeech.SUCCESS) {
                playFallbackCheerfulChime()
            }
        }.onFailure {
            playFallbackCheerfulChime()
        }
    }

    private fun playFallbackCheerfulChime() {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val notesHz = listOf(523.25, 659.25, 783.99, 1046.50)
                val noteMs = 95
                val samplesPerNote = (sampleRate * noteMs) / 1000
                val pcm = ShortArray(samplesPerNote * notesHz.size)

                notesHz.forEachIndexed { idx, freq ->
                    val offset = idx * samplesPerNote
                    for (i in 0 until samplesPerNote) {
                        val env = when {
                            i < 120 -> i / 120.0
                            i > samplesPerNote - 240 -> (samplesPerNote - i) / 240.0
                            else -> 1.0
                        }.coerceIn(0.0, 1.0)
                        val wave = sin(2.0 * PI * freq * i / sampleRate)
                        pcm[offset + i] = (wave * env * 12000.0).toInt().toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((notesHz.size * noteMs + 80).toLong())
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        pendingSpeak = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        scope.cancel()
    }
}
