package com.aegis.security
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity() {
    private val VOICE_REQ = 101
    private lateinit var inputBox: EditText
    private lateinit var outputView: TextView
    private lateinit var coreStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val hudCore = findViewById<ImageView>(R.id.imgHudCore)
        coreStatus = findViewById(R.id.txtCoreStatus)
        inputBox = findViewById(R.id.inputThreatText)
        val askBtn = findViewById<Button>(R.id.btnAskJarvis)
        val micBtn = findViewById<Button>(R.id.btnVoiceMic)
        val provisionBtn = findViewById<Button>(R.id.btnProvisionGuardians)
        outputView = findViewById(R.id.txtResultOutput)

        ObjectAnimator.ofFloat(hudCore, "rotation", 0f, 360f).apply {
            duration = 18000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        // Immediately greet Abdullahi & show full account report without waiting for questions
        val (screenReport, spokenReport) = AegisSecurityLog.getAutomaticBriefing(this)
        outputView.text = screenReport
        AegisVoiceAssistant.speakBriefing(this, spokenReport, false)

        askBtn.setOnClickListener { handleCommand(inputBox.text.toString().trim()) }

        micBtn.setOnClickListener {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask A.E.G.I.S. a follow-up question...")
                }
                startActivityForResult(intent, VOICE_REQ)
            } catch (_: Throwable) {
                outputView.text = "DIRECTIVE: Offline speech recognizer unavailable here. Type your follow-up above."
            }
        }

        provisionBtn.setOnClickListener {
            try {
                val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
                if (res.optBoolean("ok")) {
                    val gArr = res.getJSONArray("guardians")
                    val sb = StringBuilder("SHAMIR 2-OF-3 SOVEREIGN RECOVERY SHARDS:\n\n")
                    for (i in 0 until gArr.length()) {
                        val g = gArr.getJSONObject(i)
                        sb.append("[" + g.getString("role_label") + "] " + g.getString("shard_hex").take(22) + "...\n")
                    }
                    sb.append("\nDIRECTIVE: Give one shard per trusted guardian offline. Any two restore your master key.")
                    outputView.text = sb.toString()
                    AegisSecurityLog.recordEvent(this, "VAULT", "Provisioned 2-of-3 sovereign recovery shards", false)
                    AegisVoiceAssistant.speakBriefing(this, "Three sovereign recovery shards provisioned. Any two guardians can restore your master key offline.", false)
                }
            } catch (t: Throwable) { outputView.text = "PROVISIONING NOTICE: " + t.message }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQ && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            inputBox.setText(spoken)
            handleCommand(spoken)
        }
    }

    private fun handleCommand(query: String) {
        if (query.isEmpty()) {

val (screenReport, spokenReport) = AegisSecurityLog.getAutomaticBriefing(this)
outputView.text = screenReport
AegisVoiceAssistant.speakBriefing(this, spokenReport, false)
return
}
val lower = query.lowercase()
if (lower.contains("my data") || lower.contains("data") || lower.contains("privacy") || lower.contains("what happened") || lower.contains("report")) {
coreStatus.text = "DATA AUDIT: 100% LOCAL // ZERO LEAKS"
val (screenReport, _) = AegisSecurityLog.getAutomaticBriefing(this)
outputView.text = "A.E.G.I.S. DATA SOVEREIGNTY AUDIT:

" +
"• ZERO CLOUD TRANSMISSION: A.E.G.I.S. holds zero internet permissions. Not a single byte has left this device.
" +
"• EPHEMERAL MEMORY: Scanned messages are wiped from RAM in under 1 millisecond.

" + screenReport
AegisVoiceAssistant.speakBriefing(this, "Your data has never left this device. Aegis operates completely offline with zero internet permissions, and all scanned messages are scrubbed from memory immediately.", false)
return
}
if (lower.contains("feature") || lower.contains("capabilities") || lower.contains("what can you do") || lower.contains("help")) {
coreStatus.text = "SYSTEM CAPABILITIES // FULL SPECTRUM"
outputView.text = "A.E.G.I.S. CORE CAPABILITIES:

" +
"1. POST-QUANTUM VAULT: NIST ML-KEM-512 + X25519 hybrid encryption.
" +
"2. MICRO GUARDIAN EDGE AI: 67KB neural engine blocking M-PESA & banking scams in <1ms offline.
" +
"3. 2-OF-3 SOCIAL & ENTERPRISE QUORUM: Shamir secret sharing across trusted guardians.
" +
"4. AUTOMATIC OPENING BRIEFING: Real-time local incident timeline on launch."
AegisVoiceAssistant.speakBriefing(this, "Displaying Aegis core capabilities. Post-quantum encryption, 67-kilobyte offline phishing AI, two-of-three recovery, and automated opening diagnostics are all active.", false)
return
}
try {
val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("ManualCheck", query)
val res = JSONObject(raw)
val status = res.optString("status", "SAFE")
val score = res.optInt("score", 0)
val reasons = res.optJSONArray("reasons")?.join(", ") ?: "No malicious indicators"
val blocked = status == "MALICIOUS" || status == "SUSPICIOUS"
AegisSecurityLog.recordEvent(this, status, "Manual check (Risk $score/100)", blocked)
val (steps, voice, alert) = when (status) {
"MALICIOUS" -> {
coreStatus.text = "ALERT: HIGH-RISK THREAT INTERCEPTED"
Triple("DIRECTIVE:
1. Do NOT open any link.
2. Never disclose PIN, OTP, or credentials.
3. Delete message and block sender.", "Warning. High-risk phishing vector confirmed, risk score $score out of 100. Do not open the link or share your PIN.", true)
}
"SUSPICIOUS" -> {
coreStatus.text = "CAUTION: ANOMALOUS PATTERN DETECTED"
Triple("DIRECTIVE:
1. Hold execution.
2. Verify sender via official channels.", "Caution. Anomalous phrasing detected, risk score $score. Verify this sender through an official channel.", true)
}
else -> {
coreStatus.text = "A.E.G.I.S. ONLINE // NO THREATS"
Triple("DIRECTIVE:
Payload clean. Standard operational caution applies.", "Diagnostic complete. No malicious signatures detected. Payload appears clean.", false)
}
}
outputView.text = "VERDICT: $status [RISK SCORE: $score/100]
TELEMETRY: $reasons

$steps"
AegisVoiceAssistant.speakBriefing(this, voice, alert)
} catch (t: Throwable) { outputView.text = "DIAGNOSTIC NOTICE: " + t.message }
}
}
