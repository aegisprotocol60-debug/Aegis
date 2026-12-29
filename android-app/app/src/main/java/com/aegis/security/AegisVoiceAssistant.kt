package com.aegis.security
import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.*
import java.util.Locale

object AegisVoiceAssistant {
    private var tts: TextToSpeech? = null; private var ready = false; var isMuted = false
    var onSpeakingStateChanged: ((Boolean) -> Unit)? = null

    fun speak(ctx: Context, text: String, isSwahili: Boolean = false) {
        if (isMuted || text.isBlank()) return
        val clean = text.replace("•", ",").replace("→", "to").replace("\n", ". ").trim()
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { st ->
                if (st == TextToSpeech.SUCCESS) {
                    ready = true
                    tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) { onSpeakingStateChanged?.invoke(true) }
                        override fun onDone(id: String?) { onSpeakingStateChanged?.invoke(false) }
                        override fun onError(id: String?) { onSpeakingStateChanged?.invoke(false) }
                    })
                    runSpeech(clean, isSwahili)
                }
            }
        } else if (ready) runSpeech(clean, isSwahili)
    }

    private fun runSpeech(text: String, isSwahili: Boolean) {
        val loc = if (isSwahili) Locale("sw", "KE") else Locale.US
        tts?.language = loc
        try {
            val best = tts?.voices?.filter { it.locale.language == loc.language && !it.name.contains("legacy", true) }
                ?.sortedWith(compareByDescending<Voice> { it.quality }.thenByDescending { it.name.contains("neural", true) || it.name.contains("network", true) })?.firstOrNull()
            if (best != null) tts?.voice = best
        } catch (_: Throwable) {}
        tts?.setPitch(0.96f); tts?.setSpeechRate(0.96f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }, "KASTREL_${System.currentTimeMillis()}")
    }
    fun stop() { tts?.stop(); onSpeakingStateChanged?.invoke(false) }
}
