package com.aegis.security
import android.content.Context
import android.media.AudioAttributes
import android.os.*
import android.speech.tts.*
import java.util.Locale

object AegisVoiceAssistant {
    private var tts: TextToSpeech? = null
    private var ready = false
    var isMuted = false
    var onSpeakingStateChanged: ((Boolean) -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun speak(ctx: Context, text: String, isSwahili: Boolean = false) {
        if (isMuted || text.isBlank()) return
        val clauses = text.replace("•", ".").replace("→", "to").split(Regex("(?<=[.!?\\n])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) { mainHandler.post { onSpeakingStateChanged?.invoke(true) } }
                        override fun onDone(id: String?) { mainHandler.post { onSpeakingStateChanged?.invoke(false) } }
                        override fun onError(id: String?) { mainHandler.post { onSpeakingStateChanged?.invoke(false) } }
                    })
                    streamClauses(clauses, isSwahili)
                }
            }
        } else if (ready) {
            streamClauses(clauses, isSwahili)
        }
    }

    private fun streamClauses(clauses: List<String>, isSwahili: Boolean) {
        val loc = if (isSwahili) Locale("sw", "KE") else Locale.US
        tts?.language = loc
        try {
            val voices = tts?.voices?.filter { it.locale.language == loc.language && !it.name.contains("legacy", true) } ?: emptyList()
            val studio = voices.sortedWith(compareByDescending<Voice> { it.quality }.thenByDescending { it.name.contains("neural", true) || it.name.contains("network", true) || it.name.contains("wavenet", true) }).firstOrNull()
            if (studio != null) tts?.voice = studio
        } catch (_: Throwable) {}
        tts?.setPitch(0.94f)
        tts?.setSpeechRate(0.95f)
        tts?.stop()
        clauses.forEachIndexed { idx, clause ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val b = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }
            tts?.speak(clause, mode, b, "KASTREL_${System.currentTimeMillis()}_$idx")
            if (idx < clauses.lastIndex) tts?.playSilentUtterance(140L, TextToSpeech.QUEUE_ADD, "PAUSE_$idx")
        }
    }

    fun stop() { tts?.stop(); onSpeakingStateChanged?.invoke(false) }
}
