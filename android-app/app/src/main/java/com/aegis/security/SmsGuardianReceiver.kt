package com.aegis.security

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import org.json.JSONObject

class SmsGuardianReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val sender = sms.originatingAddress ?: "Unknown"
            val body = sms.messageBody ?: continue
            val verdict = JSONObject(AegisBridge.nativeScanSms(sender, body))
            val status = verdict.optString("status", "SAFE")
            if (status == "MALICIOUS" || status == "SUSPICIOUS") {
                val score = verdict.optInt("score", 0)
                val advice = if (status == "MALICIOUS") {
                    "HOW TO PROCEED: Do NOT click links or share your PIN/OTP. Delete this SMS and block $sender."
                } else {
                    "HOW TO PROCEED: Verify this sender through an official app or helpline first."
                }
                showAlert(context, sender, status, score, advice)
                AegisVoiceAssistant.speakBriefing(context, "Aegis alert. Incoming $status message intercepted from $sender.", true)
            }
        }
    }

    private fun showAlert(context: Context, sender: String, status: String, score: Int, advice: String) {
        val channelId = "aegis_threat_alerts"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Aegis Threat Alerts", NotificationManager.IMPORTANCE_HIGH))
        }
        val n = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("AEGIS $status ALERT ($score/100) — From $sender")
            .setContentText(advice)
            .setStyle(NotificationCompat.BigTextStyle().bigText(advice))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), n)
    }
}
