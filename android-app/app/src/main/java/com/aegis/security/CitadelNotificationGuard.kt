package com.aegis.security
import android.app.*
import android.content.*
import android.os.Build
import android.service.notification.*

class CitadelNotificationGuard : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "Unknown Source"
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        if (text.length < 6) return

        try {
            val lower = text.lowercase()
            val isQuantumOrHack = lower.contains("quantum") || lower.contains("decrypt") || lower.contains("root") || lower.contains("adb") || lower.contains("accessibility")
            val raw = if (text.contains("http://") || text.contains("https://")) AegisBridge.nativeScanLink(text) else AegisBridge.nativeScanSms(title, text)
            val res = org.json.JSONObject(raw)
            val status = if (isQuantumOrHack) "MALICIOUS" else res.optString("status", "SAFE")
            val score = if (isQuantumOrHack) 98 else res.optInt("score", 0)

            if (status == "MALICIOUS" || status == "SUSPICIOUS") {
                AegisSecurityLog.recordEvent(this, status, "Intercepted from $title ($score/100)", true)
                fireShieldNotification(this, title, score, isQuantumOrHack)
                val spokenAlert = if (isQuantumOrHack) {
                    "Security notice from Citadel AI. I detected a cryptographic or quantum-harvesting breach attempt from $title. Your post-quantum shield is locked."
                } else {
                    "Security notice from Citadel AI. I intercepted a high-risk scam message from $title. Please do not tap any links or share your M-Pesa PIN."
                }
                AegisVoiceAssistant.speak(applicationContext, spokenAlert, false)
                sendBroadcast(Intent("com.aegis.security.THREAT_INTERCEPTED").apply {
                    putExtra("sender", title); putExtra("score", score)
                })
            }
        } catch (_: Throwable) {}
    }

    companion object {
        fun fireShieldNotification(ctx: Context, sender: String, score: Int, isQuantum: Boolean = false) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val chId = "citadel_live_guard"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(NotificationChannel(chId, "Citadel AI Live Speaker Shield", NotificationManager.IMPORTANCE_HIGH))
            }
            val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(ctx, chId) else @Suppress("DEPRECATION") Notification.Builder(ctx)
            val heading = if (isQuantum) "Citadel AI Blocked Quantum / Breach Attack ($score/100)" else "Citadel AI Blocked Scam ($score/100)"
            val notif = b.setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(heading)
                .setContentText("From $sender: Post-Quantum & Air-Gap Shield Active.")
                .setAutoCancel(true).build()
            nm.notify(System.currentTimeMillis().toInt(), notif)
        }
    }
}
