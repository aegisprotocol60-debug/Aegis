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
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var brainView: KastrelGLBrainView
    private lateinit var gateOverlay: LinearLayout
    private lateinit var pageOverlay: LinearLayout
    private lateinit var pageTitle: TextView
    private lateinit var morphSub: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var chatContainer: LinearLayout
    private lateinit var inputBox: EditText
    private lateinit var langBtn: TextView
    private var morphIdx = 0
    private val morphStages = arrayOf("Chief of Staff • Active", "Time & Safety • Armed", "Cyber Guardian • Air-Gapped", "Real-Time Research • Ready")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        brainView = findViewById(R.id.kastrelBrainView)
        gateOverlay = findViewById(R.id.timetableGateOverlay)
        pageOverlay = findViewById(R.id.pageOverlay)
        pageTitle = findViewById(R.id.txtPageTitle)
        morphSub = findViewById(R.id.txtKastrelMorph)
        scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer)
        inputBox = findViewById(R.id.inputThreatText)
        langBtn = findViewById(R.id.btnLangToggle)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.ACCESS_FINE_LOCATION), 202)
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { brainView.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        val gateInput = findViewById<EditText>(R.id.inputGateSchedule)
        findViewById<TextView>(R.id.btnEnter4D).setOnClickListener {
            val sched = gateInput.text.toString().trim()
            if (sched.isNotEmpty()) getSharedPreferences("kestrel_executive_prefs", MODE_PRIVATE).edit().putString("timetable", sched).apply()
            gateOverlay.visibility = View.GONE
            startMorphHeader()
            AegisVoiceAssistant.speak(this, if (isSwahili) "Karibu kwenye ulimwengu wa KASTREL 4D. Gusa ubongo kufungua njia nne." else "Welcome to KASTREL 4D. Tap the glowing brain to reveal the core sphere and four pathways.", isSwahili)
        }

        brainView.onPathwaySelected = { idx -> openDedicatedPage(idx) }
        findViewById<TextView>(R.id.btnBack4D).setOnClickListener { pageOverlay.visibility = View.GONE }
        langBtn.setOnClickListener { isSwahili = !isSwahili; brainView.isSwahili = isSwahili; langBtn.text = if (isSwahili) "SW | EN" else "EN | SW" }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US") }, VOICE_REQ) }
            catch (_: Throwable) { streamReply("Voice input unavailable here. Type below.") }
        }
    }
    private fun startMorphHeader() {
        val r = object : Runnable {
            override fun run() {
                morphSub.text = morphStages[morphIdx % morphStages.size]
                morphIdx++; handler.postDelayed(this, 2600L)
            }
        }
        handler.post(r)
    }
    private fun openDedicatedPage(idx: Int) {
        pageOverlay.visibility = View.VISIBLE
        chatContainer.removeAllViews()
        when (idx) {
            0 -> { pageTitle.text = if (isSwahili) "Mkuu wa Kazi" else "Chief of Staff"; streamReply(KestrelExecutiveSuite.draftEmailReplies(isSwahili)) }
            1 -> { pageTitle.text = if (isSwahili) "Muda & Usalama" else "Time & Safety"; val tt = KestrelExecutiveSuite.getTimetable(this, isSwahili); val gps = KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, isSwahili); streamReply("$tt\n\n$gps"); AegisVoiceAssistant.speak(this, tt, isSwahili) }
            2 -> { pageTitle.text = if (isSwahili) "Mlinzi wa Mtandao" else "Cyber Guardian"; val a = DeviceSecurityAuditor.runFullAudit(this); streamReply("${if (isSwahili) a.reportSw else a.reportEn}\n\nOpening Notification Shield."); startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            3 -> { pageTitle.text = if (isSwahili) "Utafiti wa Moja kwa Moja" else "Real-Time Research"; streamReply(if (isSwahili) "Uliza swali lolote la utafiti hapa." else "Ask any research question—KASTREL synthesizes intelligence cleanly.") }
        }
    }
    private fun addUser(msg: String) { val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; topMargin = 10; bottomMargin = 6; marginStart = 64 } }; chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) } }
    private fun streamReply(full: String) {
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#F8FAFC")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.dark_glass_card); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 24 } }
        chatContainer.addView(tv); var idx = 0
        val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 8; handler.postDelayed(this, 12L) } else tv.text = full } }
        handler.post(r)
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) { super.onActivityResult(req, res, data); if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; openDedicatedPage(3); addUser(s); handleInput(s) } }
    private fun handleInput(q: String) {
        val low = q.lowercase()
        if (low.contains("alarm") || low.contains("kengele")) { val n = Regex("\\d+").findAll(low).map { it.value.toInt() }.toList(); val hr = n.getOrNull(0)?.coerceIn(0, 23) ?: 7; val mn = n.getOrNull(1)?.coerceIn(0, 59) ?: 0; KestrelExecutiveSuite.triggerSystemAlarm(this, hr, mn, "KASTREL Briefing"); val m = "Alarm set for %02d:%02d".format(hr, mn); streamReply(m); AegisVoiceAssistant.speak(this, m, isSwahili); return }
        if (low.startsWith("http") || low.contains("mpesa") || low.contains("m-pesa") || low.contains("pin")) { val raw = if (low.startsWith("http")) AegisBridge.nativeScanLink(q) else AegisBridge.nativeScanSms("Check", q); val res = JSONObject(raw); val st = res.optString("status", "SAFE"); val sc = res.optInt("score", 0); brainView.alertMode = st != "SAFE"; val out = if (st == "MALICIOUS") "High-Risk Scam ($sc/100): Do NOT tap links or share your M-PESA PIN." else "Verified Safe ($sc/100): No phishing signatures found."; streamReply(out); AegisVoiceAssistant.speak(this, out, isSwahili); return }
        val b = KestrelUniversalBrain.research(q); streamReply(if (isSwahili) b.textSw else b.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) b.voiceSw else b.voiceEn, isSwahili)
    }
}
