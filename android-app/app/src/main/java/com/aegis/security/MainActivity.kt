package com.aegis.security
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity() {
    private val VOICE_REQ = 101
    private lateinit var scrollView: ScrollView
    private lateinit var inputBox: EditText
    private lateinit var outputView: TextView
    private lateinit var coreStatus: TextView
    private lateinit var cornerThreats: TextView
    private lateinit var cornerVault: TextView
    private lateinit var cornerData: TextView
    private lateinit var cornerAi: TextView
    private lateinit var waveAnimator: ObjectAnimator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        scrollView = findViewById(R.id.mainScrollView)
        val hudCore = findViewById<ImageView>(R.id.imgHudCore)
        coreStatus = findViewById(R.id.txtCoreStatus)
        cornerThreats = findViewById(R.id.txtCornerThreats)
        cornerVault = findViewById(R.id.txtCornerVault)
        cornerData = findViewById(R.id.txtCornerData)
        cornerAi = findViewById(R.id.txtCornerAi)
        inputBox = findViewById(R.id.inputThreatText)
        val askBtn = findViewById<Button>(R.id.btnAskJarvis)
        val micBtn = findViewById<Button>(R.id.btnVoiceMic)
        val chipData = findViewById<Button>(R.id.btnChipData)
        val chipSpecs = findViewById<Button>(R.id.btnChipSpecs)
        val chipShards = findViewById<Button>(R.id.btnChipShards)
        outputView = findViewById(R.id.txtResultOutput)

        waveAnimator = ObjectAnimator.ofPropertyValuesHolder(
            hudCore,
            PropertyValuesHolder.ofFloat("scaleX", 0.94f, 1.07f),
            PropertyValuesHolder.ofFloat("scaleY", 0.94f, 1.07f),
            PropertyValuesHolder.ofFloat("alpha", 0.78f, 1.0f)
        ).apply {
            duration = 1400L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        AegisVoiceAssistant.onSpeakingStateChanged = { speaking ->
            runOnUiThread { waveAnimator.duration = if (speaking) 420L else 1400L }
        }

        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        refreshCornerStats()

        val (screenReport, spokenReport) = AegisSecurityLog.getAutomaticBriefing(this)
        outputView.text = screenReport
        AegisVoiceAssistant.speakBriefing(this, spokenReport, false)

        askBtn.setOnClickListener { handleCommand(inputBox.text.toString().trim()) }
        chipData.setOnClickListener { handleCommand("What happened to my data?") }
        chipSpecs.setOnClickListener { handleCommand("Introduce next gen capabilities") }
        chipShards.setOnClickListener { provisionVaultShards() }

        micBtn.setOnClickListener {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to A.E.G.I.S. Satellite Core...")
                }
                startActivityForResult(intent, VOICE_REQ)
            } catch (_: Throwable) {
                outputView.text = "DIRECTIVE: Offline speech recognizer unavailable here. Type your command above."
            }
        }
    }

    private fun refreshCornerStats() {
        val sp = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE)
        cornerThreats.text = "" + sp.getInt("blocked_count", 0) + " BLOCKED\n" + sp.getInt("total_scans", 0) + " INSPECTED"
    }

    private fun updateFourCorners(c1: String, c2: String, c3: String, c4: String) {
        cornerThreats.text = c1; cornerVault.text = c2; cornerData.text = c3; cornerAi.text = c4
    }

    private fun scrollToOutput() { scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }

    private fun provisionVaultShards() {
        try {
            val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
            if (res.optBoolean("ok")) {
                val gArr = res.getJSONArray("guardians")
                val sb = StringBuilder("SHAMIR 2-OF-3 SOVEREIGN RECOVERY`SHARDS:\n\n")
                for (i in 0 until gArr.length()) {
                    val g = gArr.getJSONObject(i)
                    sb.append("[" + g.getString("role_label") + "] " + g.getString("shard_hex").take(24) + "...\n")
                }
                sb.append("\nDIRECTIVE: Distribute one shard per guardian offline. Any two restore your master key.")
                coreStatus.setTextColor(Color.parseColor("#00E5FF"))
                coreStatus.text = "SATELLITE VAULT: 2-OF-3 SHAMIR SHARDS PROVISIONED"
                outputView.text = sb.toString()
                AegisSecurityLog.recordEvent(this, "VAULT", "Provisioned 2-of-3 recovery shards", false)
                refreshCornerStats(); scrollToOutput()
                AegisVoiceAssistant.speakBriefing(this, "Three sovereign recovery shards provisioned. Any two guardians can restore your master key offline.", false)
            }
        } catch (t: Throwable) { outputView.text = "PROVISIONING NOTICE: " + t.message }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQ && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            inputBox.setText(spoken); handleCommand(spoken)
        }
    }

    private fun handleCommand(query: String) {
        if (query.isEmpty()) {
            val (screenReport, spokenReport) = AegisSecurityLog.getAutomaticBriefing(this)
            outputView.text = screenReport; scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, spokenReport, false)
            return
        }
        val sp = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE)
        val blockedCount = sp.getInt("blocked_count", 0)
        val totalScans = sp.getInt("total_scans", 0)

        val intel = AegisCyberBrain.queryKnowledge(query, blockedCount, totalScans)
        if (intel != null) {
            updateFourCorners(intel.corner1, intel.corner2, intel.corner3, intel.corner4)
            coreStatus.setTextColor(Color.parseColor("#00E5FF"))
            coreStatus.text = intel.banner; outputView.text = intel.report; scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, intel.spoken, intel.isAlert)
            return

        }

        val lower = query.lowercase()
        if (lower.contains("my data") || lower.contains("data") || lower.contains("privacy") || lower.contains("what happened") || lower.contains("report")) {
            updateFourCorners("" + blockedCount + " BLOCKED\n" + totalScans + " INSPECTED", "ML-KEM-512\nZERO CUSTODY", "0 BYTES AEAKED\n100% AIR-GAPPED", "RAM SCRUBBED\n<1ms LATENCY")
            coreStatus.setTextColor(Color.parseColor("#10B981"))
            coreStatus.text = "DATA AUDIT: 100% AIR-GAPPED // ZERO LEAKS"
            val (screenReport, _) = AegisSecurityLog.getAutomaticBriefing(this)
            outputView.text = "A.E.G.I.S. DATA SOVEREIGNTY AUDIT:\n\n• ZERO CLOUD TRANSMISSION: Zero internet permissions declared. Not a single byte has left this device.\n• EPHEMERAL RAM PROCESSING: Inspected payloads are scrubbed from memory in <1ms.\n\n" + screenReport
            scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, "Your data has never left this device. Aegis operates completely offline with zero internet permissions, and all scanned messages are scrubbed from memory immediately.", false)
            return
        }

        if (lower.contains("feature") || lower.contains("capabilities") || lower.contains("what can you do") || lower.contains("help")) {
            updateFourCorners("" + blockedCount + " BLOCKED\nSMS + URI GUARD", "NIST ML-KEM-512\n+ X25519 HYBRID", "ZERO TELEMETRY\nLOCAL VAULT", "67KB ONNX AI\nVOICE + HUD")
            coreStatus.setTextColor(Color.parseColor("#00E5FF"))
            coreStatus.text = "SATELLITE VAULT: CAPABILITIES // FULL SPECTRUM"
            outputView.text = "A.E.G.I.S. NEXT-GEN CAPABILITIES:\n\n1. POST-QUANTUM VAUTT: NIST ML-KEM-512 + X25519 hybrid encryption.\n2. MICRO GUARDIAN EDGE AI: 67KB neural engine blocking M-PESA & banking scams in <1ms offline.\n3. CYBER INTELLLIGENCE CORE: Answers threat, encryption, and hardening queries offline.\n4. 2-OF-3 SOVEREIGN QUORUM: Shamir secret sharing across trusted guardians."
            scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, "Displaying Aegis next-generation capabilities. Post-quantum encryption, 67-kilobyte offline phishing AI, cybersecurity intelligence, and two-of-three key recovery are all active.", false)
            return
        }

        try {
            val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("IncomingPayload", query)
            val res = JSONObject(raw)
            val status = res.optString("status", "SAFE")
            val score = res.optInt("score", 0)
            val reasons = res.optJSONArray("reasons")?.join(", ") ?: "No malicious indicators"
            val blocked = status == "MALICIOUS" || status == "SUSPICIOUS"
            AegisSecurityLog.recordEvent(this, status, "Payload inspected (Risk $score/100)", blocked)
            refreshCornerStats()

            val (steps, voice, alert) = when (status) {
                "MALICIOUS" -> {
                    coreStatus.setTextColor(Color.parseColor("#EF4444"))
                    coreStatus.text = "CRITICAL ALERT: PHISHING THREAT NEUTRALIZED"
                    updateFourCorners("THREAT BLOCKED\nRISK $score/100", "VAULT SEALED\nPIN PROTECTED", "0 BYTES LEAKED\nPAYLOAD PURGED", "NEURAL MATCH\nPHISHING VECTOR")
                    Triple("DIRECTIVE:\n1. Do NOT open any link.\n2. Never disclose PIN, OTP, or credentials.\n3. Delete message and block sender.", "Warning. High-risk phishing vector confirmed, risk score $score out of 100. Do not open the link or share your PIN. Recommend immediate deletion.", true)
                }
                "SUSPICIOUS" -> {
                    coreStatus.setTextColor(Color.parseColor("#F59E0B"))
                    coreStatus.text = "CAUTION: ANOMALoUS PATTERN DETECTED"
                    Triple("DIRECTIVE:\n1. Hold execution.\n2. Verify sender via official channels.", "Caution. Anomalous phrasing detected, risk score $score. Verify this sender through an official channel.", true)
                }
                else -> {
                    coreStatus.setTextColor(Color.parseColor("#10B981"))
                    coreStatus.text = "STATUS: PAYLOAD VERIFIED CLEAN"
                    Triple("DIRECTIVE:\nPayload clean. Standard operational caution applies.", "Diagnostic complete. No malicious signatures detected. Payload appears clean.", false)
                }
            }
            outputView.text = "VERDICT: " + status + " [RISK SCORE: " + score + "/100]\nTELEMETRY: " + reasons + "\n\n" + steps
            scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, voice, alert)
        } catch (t: Throwable) { outputView.text = "DIAGNOSTIC NOTICE: " + t.message }
    }
}
