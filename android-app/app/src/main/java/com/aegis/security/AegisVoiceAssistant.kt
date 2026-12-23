package com.aegis.security
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object AegisVoiceAssistant {
    private var tts: TextToSpeech? = null
    var onSpeakingStateChanged: ((Boolean) -> Unit)? = null
    fun speakBriefing(context: Context, message: String, isAlert: Boolean = false) { speak(context, message, false) }
    fun speak(context: Context, message: String, isSwahili: Boolean = false) {
        val appCtx = context.applicationContext; tts?.shutdown()
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(if (isSwahili) Locale("sw", "KE") else Locale.US)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) tts?.language = Locale.US
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    try {
                        val best = tts?.voices?.filter { it.locale.language == (if (isSwahili) "sw" else "en") && !it.isNetworkConnectionRequired }?.maxByOrNull { it.quality }
                        if (best != null) tts?.voice = best
                    } catch (_: Throwable) {}
                }
                tts?.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                tts?.setPitch(1.01f); tts?.setSpeechRate(0.93f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { onSpeakingStateChanged?.invoke(true) }
                    override fun onDone(id: String?) { onSpeakingStateChanged?.invoke(false); tts?.shutdown(); tts = null }
                    @Deprecated("Deprecated") override fun onError(id: String?) { onSpeakingStateChanged?.invoke(false); tts?.shutdown(); tts = null }
                })
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) }, "AEGIS_CLAUDE_VOICE")
            }
        }
    }
}
