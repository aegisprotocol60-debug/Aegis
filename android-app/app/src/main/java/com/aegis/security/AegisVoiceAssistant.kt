package com.aegis.security
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object AegisVoiceAssistant {
    private var tts: TextToSpeech? = null
    var onSpeakingStateChanged: ((Boolean) -> Unit)? = null

    fun speakBriefing(context: Context, message: String, isAlert: Boolean = false) {
        try {
            val tone = if (isAlert) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK
            ToneGenerator(AudioManager.STREAM_MUSIC, 95).startTone(tone, 160)
        } catch (_: Throwable) {}
        val appCtx = context.applicationContext
        tts?.shutdown()
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.US)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.getDefault()
                }
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts?.setPitch(0.96f)
                tts?.setSpeechRate(0.95f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { onSpeakingStateChanged?.invoke(true) }
                    override fun onDone(id: String?) { onSpeakingStateChanged?.invoke(false); tts?.shutdown(); tts = null }
                    @Deprecated("Deprecated")
                    override fun onError(id: String?) { onSpeakingStateChanged?.invoke(false); tts?.shutdown(); tts = null }
                })
                val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, params, "AEGIS_SATELLITE_VOICE")
            }
        }
    }
}
