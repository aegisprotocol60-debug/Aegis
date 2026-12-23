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
        outputView = findViewById(R.id.txtResultOutput)
        waveAnimator = ObjectAnimator.ofPropertyValuesHolder(
            hudCore,
            PropertyValuesHolder.ofFloat("scaleX", 0.94f, 1.07f),
            PropertyValuesHolder.ofFloat("scaleY", 0.94f, 1.07f),
            PropertyValuesHolder.ofFloat("alpha", 0.78f, 1.0f)
        ).apply { duration = 1400L; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE; interpolator = AccelerateDecelerateInterpolator(); start() }
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { waveAnimator.duration = if (s) 420L else 1400L } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        refreshCornerStats()
        val (scr, spk) = AegisSecurityLog.getAutomaticBriefing(this)
        outputView.text = scr
        AegisVoiceAssistant.speakBriefing(this, spk, false)
        findViewById<Button>(R.id.btnAskJarvis).setOnClickListener { handleCommand(inputBox.text.toString().trim()) }
        findViewById<Button>(R.id.btnChipData).setOnClickListener { handleCommand("What happened to my data?") }
        findViewById<Button>(R.id.btnChipSpecs).setOnClickListener { handleCommand("Introduce next gen capabilities") }
        findViewById<Button>(R.id.btnChipShards).setOnClickListener { provisionVaultShards() }
        findViewById<Button>(R.id.btnVoiceMic).setOnClickListener {
            try {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                }
                startActivityForResult(i, VOICE_REQ)
            } catch (_: Throwable) { outputView.text = "Offline speech recognizer unavailable here. Type your command above." }
        }
    }
    private fun refreshCornerStats() {
        val sp = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE)
        cornerThreats.text = "${sp.getInt("blocked_count", 0)} Blocked (${sp.getInt("total_scans", 0)} Scanned)"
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
                val sb = StringBuilder("2-of-3 Sovereign Recovery Shards:\n\n")
                for (i in 0 until gArr.length()) { val g = gArr.getJSONObject(i); sb.append("[${g.getString("role_label")}] ${g.getString("shard_hex").take(24)}...\n") }
                coreStatus.setTextColor(Color.parseColor("#FAFAFA")); coreStatus.text = "2-of-3 Recovery Shards Provisioned"
                outputView.text = sb.toString(); AegisSecurityLog.recordEvent(this, "VAULT", "Provisioned 2-of-3 recovery shards", false)
                refreshCornerStats(); scrollToOutput()
                AegisVoiceAssistant.speakBriefing(this, "Three sovereign recovery shards provisioned. Any two guardians can restore your master key offline.", false)
            }
        } catch (t: Throwable) { outputView.text = "Notice: ${t.message}" }
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; inputBox.setText(s); handleCommand(s) }
    }
    private fun handleCommand(query: String) {
        if (query.isEmpty()) { val (scr, spk) = AegisSecurityLog.getAutomaticBriefing(this); outputView.text = scr; scrollToOutput(); AegisVoiceAssistant.speakBriefing(this, spk, false); return }
        val sp = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE)
        val blockedCount = sp.getInt("blocked_count", 0); val totalScans = sp.getInt("total_scans", 0)
        val intel = AegisCyberBrain.queryKnowledge(query, blockedCount, totalScans)
        if (intel != null) { updateFourCorners(intel.corner1, intel.corner2, intel.corner3, intel.corner4); coreStatus.setTextColor(Color.parseColor("#FAFAFA")); coreStatus.text = intel.banner; outputView.text = intel.report; scrollToOutput(); AegisVoiceAssistant.speakBriefing(this, intel.spoken, intel.isAlert); return }
        val lower = query.lowercase()
        if (lower.contains("data") || lower.contains("privacy") || lower.contains("what happened") || lower.contains("report")) {
            updateFourCorners("$blockedCount Blocked", "ML-KEM-512", "0 Bytes Leaked", "RAM Scrubbed")
            coreStatus.setTextColor(Color.parseColor("#10B981")); coreStatus.text = "Data Audit • 100% Air-Gapped"
            val (scr, _) = AegisSecurityLog.getAutomaticBriefing(this)
            outputView.text = "Zero internet permissions declared. Not a single byte has left this device.\n\n$scr"; scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, "Your data has never left this device. Aegis operates completely offline with zero internet permissions.", false); return
        }
        if (lower.contains("feature") || lower.contains("capabilities") || lower.contains("what can you do") || lower.contains("help")) {
            updateFourCorners("$blockedCount Blocked", "ML-KEM-512 + X25519", "Zero Telemetry", "67KB • <1ms")
            coreStatus.setTextColor(Color.parseColor("#FAFAFA")); coreStatus.text = "Next-Gen Capabilities Active"
            outputView.text = "1. Post-Quantum Vault (ML-KEM-512 + X25519)\n2. 67KB Offline Phishing Neural Engine (<1ms)\n3. Offline Cybersecurity Intelligence\n4. 2-of-3 Sovereign Key Recovery"; scrollToOutput()
            AegisVoiceAssistant.speakBriefing(this, "Displaying Aegis next-generation capabilities. Post-quantum encryption, 67-kilobyte offline phishing AI, cybersecurity intelligence, and two-of-three key recovery are active.", false); return
        }
        try {
            val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("Payload", query)
            val res = JSONObject(raw); val status = res.optString("status", "SAFE"); val score = res.optInt("score", 0)
            val reasons = res.optJSONArray("reasons")?.join(", ") ?: "No malicious indicators"
            AegisSecurityLog.recordEvent(this, status, "Inspected (Risk $score/100)", status != "SAFE"); refreshCornerStats()
            val (steps, voice, alert) = when (status) {
                "MALICIOUS" -> { coreStatus.setTextColor(Color.parseColor("#EF4444")); coreStatus.text = "Threat Neutralized • Risk $score/100"; Triple("1. Do NOT open any link.\n2. Never share PIN or OTP.\n3. Delete message and block sender.", "Warning. High-risk phishing vector confirmed, risk score $score out of 100. Do not open the link or share your PIN.", true) }
                "SUSPICIOUS" -> { coreStatus.setTextColor(Color.parseColor("#F59E0B")); coreStatus.text = "Caution • Anomalous Pattern ($score/100)"; Triple("1. Pause before clicking.\n2. Verify via official channels.", "Caution. Anomalous phrasing detected, risk score $score. Verify this sender through an official channel.", true) }
                else -> { coreStatus.setTextColor(Color.parseColor("#10B981")); coreStatus.text = "Verified Clean • Safe"; Triple("Payload verified clean.", "Diagnostic complete. No malicious signatures detected. Payload appears clean.", false) }
            }
            outputView.text = "Verdict: $status ($score/100)\nTelemetry: $reasons\n\n$steps"; scrollToOutput(); AegisVoiceAssistant.speakBriefing(this, voice, alert)
        } catch (t: Throwable) { outputView.text = "Notice: ${t.message}" }
    }
}
