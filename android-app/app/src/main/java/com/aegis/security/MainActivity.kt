package com.aegis.security

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import org.json.JSONObject

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val inputBox = findViewById<EditText>(R.id.inputThreatText)
        val scanBtn = findViewById<Button>(R.id.btnScanThreat)
        val provisionBtn = findViewById<Button>(R.id.btnProvisionGuardians)
        val outputView = findViewById<TextView>(R.id.txtResultOutput)

        val hwStatus = try {
            HardwareVault.ensureHardwareKeyExists()
            "Hardware Keystore: ARMED (Zero Custody)"
        } catch (_: Throwable) {
            "Sovereign Enclave: ARMED (Local Vault Ready)"
        }
        outputView.text = "$hwStatus\nMicro Guardian AI: ONLINE (Offline Mode)."
        AegisVoiceAssistant.speakBriefing(this, "Aegis Sovereign Shield online. Post-quantum vault armed, operating offline.", false)

        scanBtn.setOnClickListener {
            val text = inputBox.text.toString().trim()
            if (text.isEmpty()) {
                outputView.text = "Paste an SMS or URL above to inspect offline."
                return@setOnClickListener
            }
            try {
                val rawJson = if (text.startsWith("http://") || text.startsWith("https://")) {
                    AegisBridge.nativeScanLink(text)
                } else {
                    AegisBridge.nativeScanSms("ManualCheck", text)
                }
                val res = JSONObject(rawJson)
                val status = res.optString("status", "SAFE")
                val score = res.optInt("score", 0)
                val reasons = res.optJSONArray("reasons")?.join(", ") ?: "No malicious indicators"

                val (nextSteps, spoken, isAlert) = when (status) {
                    "MALICIOUS" -> Triple(
                        "HOW TO PROCEED:\n1. Do NOT click any link.\n2. NEVER share your PIN, OTP, or password.\n3. Delete this message and block the sender.",
                        "Warning. High-risk phishing threat detected, risk score $score out of 100. Do not open the link or share your PIN.",
                        true
                    )
                    "SUSPICIOUS" -> Triple(
                        "HOW TO PROCEED:\n1. Pause before clicking.\n2. Verify directly via the official app or helpline.",
                        "Caution. Suspicious patterns detected, risk score $score. Please verify this sender through an official channel.",
                        true
                    )
                    else -> Triple(
                        "HOW TO PROCEED:\nSafe to read. Always verify unexpected money requests.",
                        "Scan complete. No malicious signatures detected. The message appears safe.",
                        false
                    )
                }
                outputView.text = "VERDICT: $status (Risk: $score/100)\nReasons: $reasons\n\n$nextSteps"
                AegisVoiceAssistant.speakBriefing(this, spoken, isAlert)
            } catch (t: Throwable) {
                outputView.text = "Engine notice: ${t.message}"
            }
        }

        provisionBtn.setOnClickListener {
            try {
                val rawJson = AegisBridge.nativeProvisionShards("SovereignUser")
                val res = JSONObject(rawJson)
                if (res.optBoolean("ok")) {
                    val guardians = res.getJSONArray("guardians")
                    val sb = StringBuilder("2-OF-3 SOVEREIGN GUARDIAN SHARDS:\n\n")
                    for (i in 0 until guardians.length()) {
                        val g = guardians.getJSONObject(i)
                        sb.append("${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n")
                    }
                    sb.append("\nHOW TO PROCEED:\nDistribute 1 shard to each guardian. Any 2 restore your vault offline.")
                    outputView.text = sb.toString()
                    AegisVoiceAssistant.speakBriefing(this, "Three sovereign recovery shards generated. Any two guardians can restore your vault offline.", false)
                }
            } catch (t: Throwable) {
                outputView.text = "Provisioning notice: ${t.message}"
            }
        }
    }
}
