package com.aegis.security
import com.aegis.security.R
import android.app.Activity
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
    private var isSwahili = false
    private var wizardStep = 0
    private val planRows = ArrayList<String>()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var brainView: KastrelGLBrainView
    private lateinit var gateOverlay: LinearLayout
    private lateinit var dashOverlay: LinearLayout
    private lateinit var dashTitle: TextView
    private lateinit var dashActionRow: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var chatContainer: LinearLayout
    private lateinit var inputBox: EditText

    private val stepTags = arrayOf("STEP 1 OF 4 • WAKING TIME", "STEP 2 OF 4 • BREAKFAST", "STEP 3 OF 4 • PRIORITY WORK", "STEP 4 OF 4 • EVENING REVIEW")
    private val stepPrompts = arrayOf("What time should I wake you up?", "What is your breakfast & morning routine?", "What is your #1 priority work block?", "When should we run your evening security sweep?")
    private val stepHints = arrayOf("06:30 AM", "07:15 AM — Breakfast & Briefing", "10:00 AM — Core Work & Meetings", "08:30 PM — Evening Audit")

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

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.ACCESS_FINE_LOCATION), 202)
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { brainView.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        val wStep = findViewById<TextView>(R.id.txtWizardStep)
        val wPrompt = findViewById<TextView>(R.id.txtWizardPrompt)
        val wTable = findViewById<TextView>(R.id.txtWizardTable)
        val wInput = findViewById<EditText>(R.id.inputWizardAnswer)
        val wBtn = findViewById<TextView>(R.id.btnWizardNext)

        AegisVoiceAssistant.speak(this, stepPrompts[0], isSwahili)

        wBtn.setOnClickListener {
            val ans = wInput.text.toString().trim().ifEmpty { stepHints[wizardStep] }
            wInput.setText("")
            planRows.add("• ${stepTags[wizardStep].substringAfter("• ")}: $ans")
            wTable.text = "Scheduled:\n" + planRows.joinToString("\n")
            if (wizardStep == 0) {
                val n = Regex("\\d+").findAll(ans).map { it.value.toInt() }.toList()
                KestrelExecutiveSuite.triggerSystemAlarm(this, n.getOrNull(0) ?: 6, n.getOrNull(1) ?: 30, "KASTREL Wake-Up")
            }
            wizardStep++
            if (wizardStep < 4) {
                wStep.text = stepTags[wizardStep]; wPrompt.text = stepPrompts[wizardStep]; wInput.hint = stepHints[wizardStep]
                if (wizardStep == 3) wBtn.text = "Dissolve into 3D Brain →"
                AegisVoiceAssistant.speak(this, stepPrompts[wizardStep], isSwahili)
            } else {
                getSharedPreferences("kestrel_executive_prefs", MODE_PRIVATE).edit().putString("timetable", planRows.joinToString("\n")).apply()
                gateOverlay.visibility = View.GONE
                brainView.triggerDissolveIn()
                AegisVoiceAssistant.speak(this, "Schedule locked. KASTREL neural cortex initialized.", isSwahili)
            }
        }

        brainView.onPathwaySelected = { idx -> openPersonalDashboard(idx) }
        findViewById<TextView>(R.id.btnDissolve).setOnClickListener { dissolveToBrain() }
        findViewById<TextView>(R.id.btnMuteToggle).setOnClickListener { AegisVoiceAssistant.isMuted = !AegisVoiceAssistant.isMuted; (it as TextView).text = if (AegisVoiceAssistant.isMuted) "MUTED" else "VOICE" }
        findViewById<TextView>(R.id.btnLangToggle).setOnClickListener { isSwahili = !isSwahili; brainView.isSwahili = isSwahili; (it as TextView).text = if (isSwahili) "SW | EN" else "EN | SW" }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US") }, VOICE_REQ) }
            catch (_: Throwable) { streamReply("Voice input unavailable here. Type below.") }
        }
    }
    private fun dissolveToBrain() {
        dashOverlay.visibility = View.GONE
        brainView.triggerDissolveIn()
        AegisVoiceAssistant.speak(this, if (isSwahili) "Inarudi kwenye ubongo." else "Dissolving back to neural core.", isSwahili)
    }

    private fun addActionChip(label: String, onClick: () -> Unit) {
        val chip = TextView(this).apply {
            text = label; setTextColor(Color.parseColor("#38BDF8")); textSize = 11f; isFakeBoldText = true
            setBackgroundResource(R.drawable.frosted_3d_card); setPadding(24, 14, 24, 14)
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = 12 }
            setOnClickListener { onClick() }
        }
        dashActionRow.addView(chip)
    }

    private fun openPersonalDashboard(idx: Int) {
        dashOverlay.visibility = View.VISIBLE
        chatContainer.removeAllViews()
        dashActionRow.removeAllViews()
        when (idx) {
            0 -> {
                dashTitle.text = "CHIEF OF STAFF"
                addActionChip("Draft Reply") { streamReply(KestrelExecutiveSuite.draftEmailReplies(isSwahili)) }
                addActionChip("Day Briefing") { val tt = KestrelExecutiveSuite.getTimetable(this, isSwahili); streamReply(tt); AegisVoiceAssistant.speak(this, tt, isSwahili) }
                streamReply("Chief of Staff Dashboard Active.\n\nReady to draft executive replies, summarize incoming notifications, or brief your day.")
            }
            1 -> {
                dashTitle.text = "TIME & SAFETY"
                addActionChip("Set 06:30 Alarm") { KestrelExecutiveSuite.triggerSystemAlarm(this, 6, 30, "KASTREL Morning"); streamReply("System wake-up alarm triggered for 06:30.") }
                addActionChip("GPS Safety Lock") { streamReply(KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, isSwahili)) }
                val tt = KestrelExecutiveSuite.getTimetable(this, isSwahili)
                val gps = KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, isSwahili)
                streamReply("$tt\n\n$gps")
            }
            2 -> {
                dashTitle.text = "CYBER GUARDIAN"
                addActionChip("Phone Audit") { val a = DeviceSecurityAuditor.runFullAudit(this); streamReply(if (isSwahili) a.reportSw else a.reportEn) }
                addActionChip("Live Shield") { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                addActionChip("Quantum Vault") {
                    try {
                        val r = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
                        if (r.optBoolean("ok")) {
                            val g = r.getJSONArray("guardians")
                            streamReply("NIST ML-KEM-512 Vault Sealed.\n• ${g.getJSONObject(0).getString("role_label")}: ${g.getJSONObject(0).getString("shard_hex").take(16)}...\n• ${g.getJSONObject(1).getString("role_label")}: ${g.getJSONObject(1).getString("shard_hex").take(16)}...")
                        }
                    } catch (_: Throwable) {}
                }
                val a = DeviceSecurityAuditor.runFullAudit(this)
                streamReply(if (isSwahili) a.reportSw else a.reportEn)
            }
            3 -> {
                dashTitle.text = "LIVE RESEARCH"
                addActionChip("Kenyan IP Law") { val b = KestrelUniversalBrain.research("business law"); streamReply(b.textEn) }
                addActionChip("Survival Protocol") { val b = KestrelUniversalBrain.research("survival lost"); streamReply(b.textEn) }
                streamReply("Research Dashboard Active.\n\nAsk any question below or say 'Dissolve' to return to the 2,400-line 3D Brain.")
            }
        }
    }

    private fun addUser(msg: String) { val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; topMargin = 10; bottomMargin = 6; marginStart = 64 } }; chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }
    private fun streamReply(full: String) {
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#F8FAFC")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.frosted_3d_card); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 24 } }
        chatContainer.addView(tv); var idx = 0
        val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 10; handler.postDelayed(this, 10L) } else tv.text = full } }
        handler.post(r)
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) { super.onActivityResult(req, res, data); if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; addUser(s); handleInput(s) } }
    private fun handleInput(q: String) {
        val low = q.lowercase()
        if (low.contains("dissolve") || low.contains("yeyuka")) { dissolveToBrain(); return }
        if (low.contains("alarm") || low.contains("kengele")) { val n = Regex("\\d+").findAll(low).map { it.value.toInt() }.toList(); val hr = n.getOrNull(0)?.coerceIn(0, 23) ?: 7; val mn = n.getOrNull(1)?.coerceIn(0, 59) ?: 0; KestrelExecutiveSuite.triggerSystemAlarm(this, hr, mn, "KASTREL Briefing"); val m = "Alarm set for %02d:%02d".format(hr, mn); streamReply(m); AegisVoiceAssistant.speak(this, m, isSwahili); return }
        if (low.startsWith("http") || low.contains("mpesa") || low.contains("m-pesa") || low.contains("pin")) { val raw = if (low.startsWith("http")) AegisBridge.nativeScanLink(q) else AegisBridge.nativeScanSms("Check", q); val res = JSONObject(raw); val st = res.optString("status", "SAFE"); val sc = res.optInt("score", 0); brainView.alertMode = st != "SAFE"; val out = if (st == "MALICIOUS") "High-Risk Scam ($sc/100): Do NOT tap links or share your M-PESA PIN." else "Verified Safe ($sc/100): No phishing signatures found."; streamReply(out); AegisVoiceAssistant.speak(this, out, isSwahili); return }
        val b = KestrelUniversalBrain.research(q); streamReply(if (isSwahili) b.textSw else b.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) b.voiceSw else b.voiceEn, isSwahili)
    }
}
