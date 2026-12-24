package com.aegis.security
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CitadelNotificationGuard : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "Notification"
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        if (text.length < 6) return

        try {
            val raw = if (text.contains("http://") || text.contains("https://")) {
                AegisBridge.nativeScanLink(text)
            } else {
                AegisBridge.nativeScanSms(title, text)
            }
            val res = org.json.JSONObject(raw)
            val status = res.optString("status", "SAFE")
            val score = res.optInt("score", 0)
            if (status == "MALICIOUS" || status == "SUSPICIOUS") {
                AegisSecurityLog.recordEvent(this, status, "Notification from $title ($score/100)", true)
                fireShieldNotification(this, title, score, text)
                sendBroadcast(Intent("com.aegis.security.THREAT_INTERCEPTED").apply {
                    putExtra("sender", title)
                    putExtra("score", score)
                    putExtra("body", text)
                })
            }
        } catch (_: Throwable) {}
    }

    companion object {
        fun fireShieldNotification(ctx: Context, sender: String, score: Int, snippet: String) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val chId = "citadel_live_guard"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(NotificationChannel(chId, "Citadel AI Live Guard", NotificationManager.IMPORTANCE_HIGH))
            }
            val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(ctx, chId)
            } else {
                @Suppress("DEPRECATION") Notification.Builder(ctx)
            }
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Citadel AI Blocked Scam ($score/100)")
                .setContentText("From $sender: Do NOT tap links or share your PIN.")
                .setAutoCancel(true)
                .build()
            nm.notify(System.currentTimeMillis().toInt(), notif)
        }
    }
}
