package com.aegis.security

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object AegisVoiceAssistant {
    private var tts: TextToSpeech? = null

    fun speakBriefing(context: Context, message: String, isAlert: Boolean = false) {
        try {
            val toneType = if (isAlert) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).startTone(toneType, 180)
        } catch (_: Throwable) {}

        val appCtx = context.applicationContext
        tts?.shutdown()
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.UK
                tts?.setPitch(0.88f)
                tts?.setSpeechRate(1.04f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { tts?.shutdown(); tts = null }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { tts?.shutdown(); tts = null }
                })
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "AEGIS_BRIEFING")
            }
        }
    }
}
