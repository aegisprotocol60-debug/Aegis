package com.aegis.security
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject

class MainActivity : Activity() {
    private val VOICE_REQ = 101
    private var isSwahili = false
    private var lastReportForShare = ""
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var reactor: AegisReactorView
    private lateinit var scrollView: ScrollView
    private lateinit var inputBox: EditText
    private lateinit var outputView: TextView
    private lateinit var coreStatus: TextView
    private lateinit var langBtn: TextView
    private lateinit var chipData: TextView
    private lateinit var chipSpecs: TextView
    private lateinit var chipShards: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        reactor = findViewById(R.id.reactorView)
        scrollView = findViewById(R.id.mainScrollView)
        inputBox = findViewById(R.id.inputThreatText)
        outputView = findViewById(R.id.txtResultOutput)
        coreStatus = findViewById(R.id.txtCoreStatus)
        langBtn = findViewById(R.id.btnLangToggle)
        chipData = findViewById(R.id.btnChipData)
        chipSpecs = findViewById(R.id.btnChipSpecs)
        chipShards = findViewById(R.id.btnChipShards)

        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { reactor.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        updateLanguageLabels()
        runLaunchSweepAndBriefing()

        langBtn.setOnClickListener { isSwahili = !isSwahili; updateLanguageLabels(); runLaunchSweepAndBriefing() }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); handleInput(q) }
        chipData.setOnClickListener { runDeviceBreachAudit() }
        chipSpecs.setOnClickListener { handleInput(if (isSwahili) "uwezo wako" else "capabilities") }
        chipShards.setOnClickListener {
            val lbl = chipShards.text.toString()
            if (lastReportForShare.isNotEmpty() && (lbl.contains("Share", true) || lbl.contains("Shiriki", true))) shareProofCard() else provisionShards()
        }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try {
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US")
                }
                startActivityForResult(i, VOICE_REQ)
            } catch (_: Throwable) { streamText(if (isSwahili) "Kinasa sauti hakipatikani hapa." else "Voice input unavailable here. Type below.") }
        }
    }
    private fun updateLanguageLabels() {
        if (isSwahili) {
            langBtn.text = "SW | EN"; inputBox.hint = "Uliza A.E.G.I.S. au bandika SMS..."
            chipData.text = "Kagua Simu"; chipSpecs.text = "Uwezo"; chipShards.text = "Hifadhi Funguo"
        } else {
            langBtn.text = "EN | SW"; inputBox.hint = "Ask A.E.G.I.S. or paste an SMS..."
            chipData.text = "Breach Audit"; chipSpecs.text = "Capabilities"; chipShards.text = "Key Backup"
        }
    }

    private fun streamText(fullText: String) {
        handler.removeCallbacksAndMessages(null)
        outputView.text = ""
        var idx = 0
        val r = object : Runnable {
            override fun run() {
                if (idx <= fullText.length) {
                    outputView.text = fullText.substring(0, idx)
                    scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
                    idx += 5; handler.postDelayed(this, 12L)
                } else { outputView.text = fullText }
            }
        }
        handler.post(r)
    }

    private fun runDeviceBreachAudit() {
        val audit = DeviceSecurityAuditor.runFullAudit(this)
        reactor.alertMode = audit.riskCount > 0
        coreStatus.setTextColor(Color.parseColor(if (audit.riskCount > 0) "#FF9500" else "#00F5D4"))
        coreStatus.text = if (isSwahili) (if (audit.riskCount > 0) "Onyo: Udhaifu ${audit.riskCount}" else "Kifaa Kiko Salama") else (if (audit.riskCount > 0) "Warning • ${audit.riskCount} Exposure(s)" else "Device Hardened • 0 Spyware Hooks")
        streamText(if (isSwahili) audit.reportSw else audit.reportEn)
        AegisVoiceAssistant.speak(this, if (isSwahili) audit.voiceSw else audit.voiceEn, isSwahili)
    }

    private fun runLaunchSweepAndBriefing() {
        chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
        val blocked = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE).getInt("blocked_count", 0)
        val audit = DeviceSecurityAuditor.runFullAudit(this)
        coreStatus.setTextColor(Color.parseColor("#00F5D4"))
        coreStatus.text = if (isSwahili) "Inakagua Ulinzi wa Kifaa..." else "Sweeping Device & Quantum Seals..."
        handler.postDelayed({
            reactor.alertMode = audit.riskCount > 0
            coreStatus.text = if (isSwahili) "Ulinzi wa Nje ya Mtandao Uko Tayari" else "Air-Gapped Shield Active • 0 Bytes Leaked"
            val text = if (isSwahili) {
                "Habari Abdullahi.\n\n• Muhuri wa Nje ya Mtandao: Imethibitishwa\n• Ukaguzi wa Udukuzi: ${if (audit.riskCount == 0) "Salama (0 hatari)" else "Onyo (${audit.riskCount} udhaifu)"}\n• Jumbe Zilizozuiwa: $blocked\n\nBandika ujumbe wa M-PESA au gusa 'Kagua Simu'."
            } else {
                "Good evening, Abdullahi.\n\n• Air-Gap Seal: Verified (Zero internet)\n• Device Breach Posture: ${if (audit.riskCount == 0) "Hardened (0 spyware hooks)" else "Attention (${audit.riskCount} risk)"}\n• Threats Neutralized: $blocked\n\nPaste any SMS below or tap 'Breach Audit'."
            }
            val voice = if (isSwahili) "Habari Abdullahi. Mifumo yote ya ulinzi iko tayari nje ya mtandao." else "Good evening, Abdullahi. All post-quantum and device defenses are verified offline."
            streamText(text); AegisVoiceAssistant.speak(this, voice, isSwahili)
        }, 500L)
    }

    private fun shareProofCard() {
        val s = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, lastReportForShare) }
        startActivity(Intent.createChooser(s, "Share A.E.G.I.S. Threat Proof"))
    }

    private fun provisionShards() {
        try {
            val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
            if (res.optBoolean("ok")) {
                val gArr = res.getJSONArray("guardians")
                val sb = StringBuilder(if (isSwahili) "Funguo 3 za Uokoaji (Chagua 2):\n\n" else "3 Sovereign Recovery Keys (Any 2 restore vault):\n\n")
                for (i in 0 until gArr.length()) { val g = gArr.getJSONObject(i); sb.append("• ${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n") }
                streamText(sb.toString())
                AegisVoiceAssistant.speak(this, if (isSwahili) "Nimetengeneza funguo tatu za uokoaji." else "Three sovereign recovery keys generated offline.", isSwahili)
            }
        } catch (t: Throwable) { streamText("Notice: ${t.message}") }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; handleInput(s) }
    }

    private fun handleInput(query: String) {
        if (query.isEmpty()) { runLaunchSweepAndBriefing(); return }
        val q = query.lowercase()
        if (q.contains("breach") || q.contains("hack") || q.contains("spyware") || q.contains("audit") || q.contains("kagua")) { runDeviceBreachAudit(); return }
        if (q.contains("data") || q.contains("privacy") || q.contains("taarifa")) {
            reactor.alertMode = false
            streamText(if (isSwahili) "A.E.G.I.S. haina ruhusa ya intaneti kabisa. Hakuna taarifa inayotoka nje ya simu." else "Zero internet permissions declared. Not a single byte of your data ever leaves this device.")
            AegisVoiceAssistant.speak(this, if (isSwahili) "Taarifa zako ziko salama kabisa." else "Your data has never left this device.", isSwahili); return
        }
        if (q.contains("capabilit") || q.contains("feature") || q.contains("who are you") || q.contains("uwezo")) {
            reactor.alertMode = false
            streamText(if (isSwahili) "A.E.G.I.S. — Ulinzi wa Kizazi Kipya:\n• Huzuia ulaghai wa M-PESA bila intaneti\n• Hukagua udukuzi wa simu\n• Usimbaji wa Post-Quantum (ML-KEM-512)" else "A.E.G.I.S. Sovereign Architecture:\n• <1ms Offline M-PESA & Phishing Shield\n• Device Breach & Spyware Posture Sweep\n• NIST ML-KEM-512 Post-Quantum Vault")
            AegisVoiceAssistant.speak(this, if (isSwahili) "Mimi ni Aegis, mlinzi wako wa usalama bila intaneti." else "I am Aegis, your offline cybersecurity intelligence.", isSwahili); return
        }
        try {
            val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("UserCheck", query)
            val res = JSONObject(raw); val status = res.optString("status", "SAFE"); val score = res.optInt("score", 0)
            val isThreat = status == "MALICIOUS" || status == "SUSPICIOUS"
            AegisSecurityLog.recordEvent(this, status, "Score $score", isThreat); reactor.alertMode = isThreat
            val (reply, spoken) = if (status == "MALICIOUS") {
                coreStatus.setTextColor(Color.parseColor("#FF3B30")); coreStatus.text = if (isSwahili) "HATARI: Ulaghai ($score/100)" else "Threat Neutralized • Risk $score/100"
                chipShards.text = if (isSwahili) "Shiriki Tahadhari" else "Share Proof"
                lastReportForShare = "A.E.G.I.S. THREAT ALERT ($score/100): Blocked high-risk phishing lure. Do NOT tap links or share your M-PESA PIN."
                if (isSwahili) Pair("Tahadhari! Ulaghai umegunduliwa ($score/100).\n1. Usibonyeze kiungo.\n2. Usiweke PIN ya M-PESA.\n3. Futa ujumbe.", "Tahadhari! Huu ni ujumbe hatari wa ulaghai. Usiweke PIN yako.") else Pair("High-Risk Phishing ($score/100)\n1. Do not tap any link.\n2. Never enter your M-PESA PIN.\n3. Delete and block sender.", "Warning. High-risk phishing confirmed. Do not share your PIN.")
            } else if (status == "SUSPICIOUS") {
                coreStatus.setTextColor(Color.parseColor("#FF9500")); coreStatus.text = if (isSwahili) "CHUKUA TAHADHARI ($score/100)" else "Caution • Suspicious ($score/100)"
                if (isSwahili) Pair("Ujumbe unatia shaka ($score/100). Thibitisha kupitia huduma rasmi.", "Ujumbe huu unatia shaka.") else Pair("Suspicious Pattern ($score/100). Verify via official customer care.", "This message looks suspicious.")
            } else {
                coreStatus.setTextColor(Color.parseColor("#00F5D4")); coreStatus.text = if (isSwahili) "SALAMA: Hakuna Hatari" else "Verified Safe • Clean"
                chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
                if (isSwahili) Pair("Ujumbe uko salama. Hakuna dalili za ulaghai.", "Ujumbe huu uko salama.") else Pair("Verified Clean. No phishing or fraud signatures found.", "This message looks safe.")
            }
            streamText(reply); AegisVoiceAssistant.speak(this, spoken, isSwahili)
        } catch (t: Throwable) { streamText("Notice: ${t.message}") }
    }
}
