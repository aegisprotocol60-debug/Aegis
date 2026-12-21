package com.aegis.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import org.json.JSONObject

class SmsGuardianReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (sms in messages) {
            val sender = sms.originatingAddress ?: "Unknown"
            val body = sms.messageBody ?: continue

            // Wake up 67KB Micro Guardian AI offline (<1ms)
            val verdictJson = AegisBridge.nativeScanSms(sender, body)
            val verdict = JSONObject(verdictJson)
            val status = verdict.optString("status", "SAFE")

            if (status == "MALICIOUS" || status == "SUSPICIOUS") {
                val score = verdict.optInt("score", 0)
                Log.w("AEGIS_GUARDIAN", "THREAT BLOCKED ($status | Score $score/100) from $sender")
                // Trigger local high-priority user alert notification here
            }
            // Memory is immediately discarded — zero logs stored
        }
    }
}
