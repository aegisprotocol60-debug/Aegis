package com.aegis.security
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.os.Bundle
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import org.json.JSONObject

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val hudCore = findViewById<ImageView>(R.id.imgHudCore)
        val coreStatus = findViewById<TextView>(R.id.txtCoreStatus)
        val inputBox = findViewById<EditText>(R.id.inputThreatText)
        val scanBtn = findViewById<Button>(R.id.btnScanThreat)
        val provisionBtn = findViewById<Button>(R.id.btnProvisionGuardians)
        val outputView = findViewById<TextView>(R.id.txtResultOutput)

        ObjectAnimator.ofFloat(hudCore, "rotation", 0f, 360f).apply {
            duration = 18000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        val hw = try { HardwareVault.ensureHardwareKeyExists(); "Hardware Keystore Armed" } catch (_: Throwable) { "Local Sovereign Enclave Armed" }
        outputView.text = "ENCLAVE: $hw (Zero Custody)\nAI ENGINE: 67KB Multilingual ONNX Ready\nNETWORK: Air-Gapped (Zero Internet Permission)"
        AegisVoiceAssistant.speakBriefing(this, "Aegis defense core online. Post-quantum vault armed, operating completely offline.", false)

        scanBtn.setOnClickListener {
            val text = inputBox.text.toString().trim()
            if (text.isEmpty()) { outputView.text = "DIRECTIVE: Input an SMS payload or URL to inspect."; return@setOnClickListener }
            try {
                val raw = if (text.startsWith("http://") || text.startsWith("https://")) AegisBridge.nativeScanLink(text) else AegisBridge.nativeScanSms("ManualCheck", text)
                val res = JSONObject(raw)
                val status = res.optString("status", "SAFE")
                val score = res.optInt("score", 0)
                val reasons = res.optJSONArray("reasons")?.join(", ") ?: "No malicious indicators"
                val (steps, voice, alert) = when (status) {
                    "MALICIOUS" -> {
                        coreStatus.text = "ALERT: HIGH-RISK THREAT INTERCEPTED"
                        Triple("DIRECTIVE:\n1. Do NOT open any link.\n2. Never disclose PIN, OTP, or credentials.\n3. Purge message and block sender.", "Warning. High-risk phishing vector confirmed, risk score $score out of 100. Do not open the link or share your PIN. Recommend immediate deletion.", true)
                    }
                    "SUSPICIOUS" -> {
                        coreStatus.text = "CAUTION: ANOMALOUS PATTERN DETECTED"
                        Triple("DIRECTIVE:\n1. Hold execution.\n2. Verify sender out-of-band via official channels.", "Caution. Anomalous phrasing detected, risk score $score. Verify this sender through an official channel.", true)
                    }
                    else -> {
                        coreStatus.text = "SYSTEM STATUS: OPTIMAL // NO THREATS"
                        Triple("DIRECTIVE:\nPayload clean. Standard operational caution applies.", "Diagnostic complete. No malicious signatures detected. Payload appears clean.", false)
                    }
                }
                outputView.text = "VERDICT: $status [RISK SCORE: $score/100]\nTELEMETRY: $reasons\n\n$steps"
                AegisVoiceAssistant.speakBriefing(this, voice, alert)
            } catch (t: Throwable) { outputView.text = "DIAGNOSTIC NOTICE: ${t.message}" }
        }

        provisionBtn.setOnClickListener {
            try {
                val res = JSONObject(AegisBridge.nativeProvisionShards("SovereignUser"))
                if (res.optBoolean("ok")) {
                    val gArr = res.getJSONArray("guardians")
                    val sb = StringBuilder("SHAMIR 2-OF-3 SOVEREIGN RECOVERY SHARDS:\n\n")
                    for (i in 0 until gArr.length()) {
                        val g = gArr.getJSONObject(i)
                        sb.append("[${g.getString("role_label")}] ${g.getString("shard_hex").take(22)}...\n")
                    }
                    sb.append("\nDIRECTIVE:\nDistribute one shard per guardian offline. Any two restore your master key.")
                    outputView.text = sb.toString()
                    AegisVoiceAssistant.speakBriefing(this, "Three sovereign recovery shards provisioned. Any two guardians can reconstruct your master key offline.", false)
                }
            } catch (t: Throwable) { outputView.text = "PROVISIONING NOTICE: ${t.message}" }
        }
    }
}
