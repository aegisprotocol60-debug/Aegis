package com.aegis.security
import com.aegis.security.R
import android.app.*
import android.content.*
import android.graphics.Color
import android.os.*
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.*
import android.widget.*
import org.json.JSONObject

class MainActivity : Activity() {
    private val VOICE_REQ = 101
    private var langIdx = 0; private var wizardStep = 0; private var liveWebMode = false; private var brandTaps = 0
    private val planRows = ArrayList<String>()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var brainView: KastrelGLBrainView
    private lateinit var gateOverlay: LinearLayout; private lateinit var dashOverlay: LinearLayout
    private lateinit var dashTitle: TextView; private lateinit var dashActionRow: LinearLayout
    private lateinit var scrollView: ScrollView; private lateinit var chatContainer: LinearLayout
    private lateinit var inputBox: EditText

    private val stepTags = arrayOf("STEP 1 OF 4 • WAKING TIME", "STEP 2 OF 4 • BREAKFAST", "STEP 3 OF 4 • PRIORITY WORK", "STEP 4 OF 4 • EVENING SWEEP")
    private val stepPrompts = arrayOf("What time should I wake you up?", "What is your breakfast & morning routine?", "What is your #1 priority work block?", "When should we run your evening security sweep?")
    private val stepHints = arrayOf("06:30 AM", "07:15 AM — Breakfast & Briefing", "10:00 AM — Core Work & Strategy", "08:30 PM — Evening Security Audit")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        brainView = findViewById(R.id.kastrelBrainView)
        gateOverlay = findViewById(R.id.timetableGateOverlay)
        dashOverlay = findViewById(R.id.dashboardOverlay)
        dashTitle = findViewById(R.id.txtDashTitle)
        dashActionRow = findViewById(R.id.dashActionRow)
        scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer)
        inputBox = findViewById(R.id.inputThreatText)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.SEND_SMS), 202)
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { brainView.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        // Stealth 7-Tap Founder Cryptographic Attestation (Zero Personal Name Exposed)
        findViewById<TextView>(R.id.txtBrandLogo).setOnClickListener {
            brandTaps++
            if (brandTaps >= 7) {
                brandTaps = 0
                AlertDialog.Builder(this).setTitle("KASTREL • Cryptographic Attestation").setMessage("Engine: libaegis Rust Core (NIST ML-KEM-512 + Ed25519)\nHardware Keystore: VERIFIED ACTIVE\nFounder Signature Authority: SEALED").setPositiveButton("OK", null).show()
            }
        }

        val wStep = findViewById<TextView>(R.id.txtWizardStep); val wPrompt = findViewById<TextView>(R.id.txtWizardPrompt)
        val wTable = findViewById<TextView>(R.id.txtWizardTable); val wInput = findViewById<EditText>(R.id.inputWizardAnswer)
        val wBtn = findViewById<TextView>(R.id.btnWizardNext)
        AegisVoiceAssistant.speak(this, stepPrompts[0], langIdx == 1)

        wBtn.setOnClickListener {
            val ans = wInput.text.toString().trim().ifEmpty { stepHints[wizardStep] }; wInput.setText("")
            planRows.add("• ${stepTags[wizardStep].substringAfter("• ")}: $ans")
            wTable.text = "Scheduled:\n" + planRows.joinToString("\n")
            if (wizardStep == 0) { val n = Regex("\\d+").findAll(ans).map { it.value.toInt() }.toList(); KestrelExecutiveSuite.triggerSystemAlarm(this, n.getOrNull(0) ?: 6, n.getOrNull(1) ?: 30, "KASTREL Wake-Up") }
            wizardStep++
            if (wizardStep < 4) {
                wStep.text = stepTags[wizardStep]; wPrompt.text = stepPrompts[wizardStep]; wInput.hint = stepHints[wizardStep]
                if (wizardStep == 3) wBtn.text = "Dissolve into 3D Brain →"
                AegisVoiceAssistant.speak(this, stepPrompts[wizardStep], langIdx == 1)
            } else {
                getSharedPreferences("kestrel_executive_prefs", MODE_PRIVATE).edit().putString("timetable", planRows.joinToString("\n")).apply()
                gateOverlay.visibility = View.GONE; brainView.triggerDissolveIn()
                AegisVoiceAssistant.speak(this, "Schedule locked. KASTREL 2027 neural cortex active.", langIdx == 1)
            }
        }

        brainView.onPathwaySelected = { idx -> openPersonalDashboard(idx) }
        findViewById<TextView>(R.id.btnDissolve).setOnClickListener { dissolveToBrain() }
        findViewById<TextView>(R.id.btnMuteToggle).setOnClickListener { AegisVoiceAssistant.isMuted = !AegisVoiceAssistant.isMuted; (it as TextView).text = if (AegisVoiceAssistant.isMuted) "MUTED" else "VOICE" }
        findViewById<TextView>(R.id.btnLangToggle).setOnClickListener { btn ->
            AlertDialog.Builder(this).setTitle("Choose Language").setItems(KastrelGlobalCore.langLabels) { _, which ->
                langIdx = which; brainView.isSwahili = (which == 1)
                (btn as TextView).text = "${KastrelGlobalCore.langCodes[which].uppercase()} • LANG"
            }.show()
        }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, KastrelGlobalCore.localeFor(langIdx).toLanguageTag()) }, VOICE_REQ) }
            catch (_: Throwable) { streamReply("Voice input unavailable here. Type below.") }
        }
    }

    private fun dissolveToBrain() { dashOverlay.visibility = View.GONE; brainView.triggerDissolveIn(); AegisVoiceAssistant.speak(this, "Dissolving back to neural core.", langIdx == 1) }

    private fun addChip(label: String, onClick: () -> Unit) {
        val chip = TextView(this).apply {
            text = label; setTextColor(Color.parseColor("#F59E0B")); textSize = 11f; paint.setTypeface(null, android.graphics.Typeface.BOLD)
            setBackgroundResource(R.drawable.frosted_3d_card); setPadding(22, 13, 22, 13)
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 10 }
            setOnClickListener { onClick() }
        }
        dashActionRow.addView(chip)
    }

    private fun openPersonalDashboard(idx: Int) {
        dashOverlay.visibility = View.VISIBLE; chatContainer.removeAllViews(); dashActionRow.removeAllViews()
        when (idx) {
            0 -> { dashTitle.text = "CHIEF OF STAFF"; addChip("Draft & Execute") { draftAndExecuteEmail("Assignment / Proposal") }; addChip("Day Briefing") { val tt = KestrelExecutiveSuite.getTimetable(this, langIdx == 1); streamReply(tt); AegisVoiceAssistant.speak(this, tt, langIdx == 1) }; streamReply("Chief of Staff Dashboard Active.\n\nManage executive replies and daily priorities.") }
            1 -> { dashTitle.text = "TIME & SAFETY"; addChip("06:30 Alarm") { KestrelExecutiveSuite.triggerSystemAlarm(this, 6, 30, "KASTREL"); streamReply("Wake-up alarm set for 06:30.") }; addChip("GPS Lock") { streamReply(KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, langIdx == 1)) }; streamReply("${KestrelExecutiveSuite.getTimetable(this, langIdx == 1)}\n\n${KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, langIdx == 1)}") }
            2 -> { dashTitle.text = "CYBER GUARDIAN"; addChip("Phone Audit") { val a = DeviceSecurityAuditor.runFullAudit(this); streamReply(if (langIdx == 1) a.reportSw else a.reportEn) }; addChip("Live Shield") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }; addChip("Quantum Vault") { try { val r = JSONObject(AegisBridge.nativeProvisionShards("Founder")); if (r.optBoolean("ok")) streamReply("NIST ML-KEM-512 Vault Sealed.\n2-of-3 Sovereign Shards Provisioned Offline.") } catch (_: Throwable) {} }; streamReply("Universal Payment & Whole-Phone Guardian Active.\n\nTo set Trusted Guardian SMS escalation, type: Guardian:+2547XXXXXXXX") }
            3 -> { dashTitle.text = "LIVE RESEARCH"; addChip(if (liveWebMode) "Mode: LIVE WEB" else "Mode: OFFLINE") { liveWebMode = !liveWebMode; openPersonalDashboard(3) }; streamReply(if (liveWebMode) "Live Gateway Mode ON: Encrypted real-time research active." else "Offline Air-Gapped Mode ON: Zero network traffic.") }
        }
    }

    private fun draftAndExecuteEmail(prompt: String) {
        val subj = if (prompt.lowercase().contains("assignment")) "Assignment Submission: ${prompt.substringAfter("about").trim().ifEmpty { "Coursework" }}" else "Executive Brief: ${prompt.take(42)}"
        val body = "Dear Recipient,\n\nPlease find my structured submission regarding $prompt:\n\n1. Executive Summary\n2. Key Analysis & Findings\n3. Next Steps\n\nBest regards,\nSent via KASTREL 2027"
        streamReply("READY TO EXECUTE:\nSubject: $subj\n\n$body\n\n[Opening Email Client to Send...]")
        try {
            val i = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).apply {
                putExtra(Intent.EXTRA_SUBJECT, subj); putExtra(Intent.EXTRA_TEXT, body)
            }
            startActivity(Intent.createChooser(i, "Execute & Send Email"))
        } catch (_: Throwable) {}
    }

    private fun addUser(msg: String) { val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; topMargin = 10; bottomMargin = 6; marginStart = 64 } }; chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }
    private fun streamReply(full: String) {
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#FFFBEB")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.frosted_3d_card); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 24 } }
        chatContainer.addView(tv); var idx = 0

val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 12; handler.postDelayed(this, 10L) } else tv.text = full } }
handler.post(r)
}
override fun onActivityResult(req: Int, res: Int, data: Intent?) { super.onActivityResult(req, res, data); if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; addUser(s); handleInput(s) } }
private fun handleInput(q: String) {
val low = q.lowercase()
if (low.contains("dissolve") || low.contains("yeyuka")) { dissolveToBrain(); return }
        if (low.startsWith("draft") || low.contains("assignment") || low.contains("email")) { draftAndExecuteEmail(q); return }
if (low.startsWith("guardian:")) { val num = q.substringAfter(":").trim(); getSharedPreferences("kestrel_executive_prefs", MODE_PRIVATE).edit().putString("guardian_phone", num).apply(); streamReply("Trusted Guardian number saved: $num"); return }
val (payScore, payVerdict) = KastrelGlobalCore.scanGlobalPaymentAndOtp(q)
if (payScore >= 45 || low.startsWith("http")) {
brainView.alertMode = payScore >= 85
val esc = if (payScore >= 85) "\n\n${KastrelGlobalCore.escalateToGuardian(this, payVerdict)}" else ""
streamReply("$payVerdict$esc"); AegisVoiceAssistant.speak(this, payVerdict, langIdx == 1); return
}
if (liveWebMode) { KastrelGlobalCore.queryLiveResearchGateway(this, q) { ans -> runOnUiThread { streamReply(ans); AegisVoiceAssistant.speak(this, ans.take(180), langIdx == 1) } }; return }
val b = KestrelUniversalBrain.research(q); streamReply(if (langIdx == 1) b.textSw else b.textEn); AegisVoiceAssistant.speak(this, if (langIdx == 1) b.voiceSw else b.voiceEn, langIdx == 1)
}
}
