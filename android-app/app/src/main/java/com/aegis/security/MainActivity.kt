package com.aegis.security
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
    private lateinit var filamentView: KestrelFilamentView
    private lateinit var workspaceOverlay: LinearLayout
    private lateinit var workspaceTitle: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var chatContainer: LinearLayout
    private lateinit var inputBox: EditText
    private lateinit var langBtn: TextView
    private lateinit var themeBtn: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        filamentView = findViewById(R.id.filamentView)
        workspaceOverlay = findViewById(R.id.workspaceOverlay)
        workspaceTitle = findViewById(R.id.txtWorkspaceTitle)
        scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer)
        inputBox = findViewById(R.id.inputThreatText)
        langBtn = findViewById(R.id.btnLangToggle)
        themeBtn = findViewById(R.id.btnThemeToggle)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.ACCESS_FINE_LOCATION), 202)
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { filamentView.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        filamentView.onThreadSelected = { idx -> openThreadWorkspace(idx) }
        findViewById<TextView>(R.id.btnBackSphere).setOnClickListener { workspaceOverlay.visibility = View.GONE }
        themeBtn.setOnClickListener { filamentView.isDarkMode = !filamentView.isDarkMode; themeBtn.text = if (filamentView.isDarkMode) "Light" else "Dark" }
        langBtn.setOnClickListener { isSwahili = !isSwahili; filamentView.isSwahili = isSwahili; langBtn.text = if (isSwahili) "SW | EN" else "EN | SW"; greetUser() }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US") }, VOICE_REQ) }
            catch (_: Throwable) { streamAegis("Voice input unavailable here. Type below.") }
        }
        greetUser(); handleSharedIntent(intent)
    }
    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); handleSharedIntent(intent) }
    private fun handleSharedIntent(i: Intent?) {
        val s = i?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString() ?: i?.getStringExtra(Intent.EXTRA_TEXT) ?: return
        if (s.isNotBlank()) { openThreadWorkspace(1); addUser(s.trim()); handleInput(s.trim()) }
    }
    private fun greetUser() {
        val v = if (isSwahili) "Habari Abdullahi! Vuta duara la kati kufungua nyuzi nne za Kestrel AI." else "Good evening, Abdullahi! Pull the center sphere to divide into your four Kestrel AI threads."
        AegisVoiceAssistant.speak(this, v, isSwahili)
    }
    private fun openThreadWorkspace(idx: Int) {
        workspaceOverlay.visibility = View.VISIBLE
        when (idx) {
            0 -> {
                workspaceTitle.text = if (isSwahili) "Ulinzi Hai & GPS" else "Live Shield & GPS"
                val gps = KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, isSwahili)
                streamAegis("$gps\n\nOpening Notification Access so Kestrel AI can read safe emails & block scams aloud.")
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            1 -> {
                workspaceTitle.text = if (isSwahili) "Msaidizi & Utafiti" else "Copilot & Researcher"
                streamAegis(if (isSwahili) "Niulize chochote (mfano: 'Jinsi ya kupika pancake'), andika jibu la barua pepe, au bandika SMS." else "Ask me anything (e.g. 'How to cook pancakes'), draft email replies, set alarms, or paste any SMS.")
            }
            2 -> {
                workspaceTitle.text = if (isSwahili) "Ratiba & Kengele" else "Timetable & Alarm"
                val tt = KestrelExecutiveSuite.getTimetable(this, isSwahili)
                val audit = DeviceSecurityAuditor.runFullAudit(this)
                streamAegis("$tt\n\n${if (isSwahili) audit.reportSw else audit.reportEn}")
                AegisVoiceAssistant.speak(this, tt, isSwahili)
            }
            3 -> {
                workspaceTitle.text = if (isSwahili) "Hazina ya Quantum" else "Quantum Vault"
                try {
                    val r = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
                    if (r.optBoolean("ok")) {
                        val g = r.getJSONArray("guardians")
                        streamAegis("NIST ML-KEM-512 Vault Sealed.\n\n2-of-3 Recovery Shards:\n• ${g.getJSONObject(0).getString("role_label")}: ${g.getJSONObject(0).getString("shard_hex").take(18)}...\n• ${g.getJSONObject(1).getString("role_label")}: ${g.getJSONObject(1).getString("shard_hex").take(18)}...\n• ${g.getJSONObject(2).getString("role_label")}: ${g.getJSONObject(2).getString("shard_hex").take(18)}...")
                    }
                } catch (_: Throwable) {}
            }
        }
    }
    private fun addUser(msg: String) {
        val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; topMargin = 10; bottomMargin = 6; marginStart = 64 } }
        chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }
    private fun streamAegis(full: String) {
        handler.removeCallbacksAndMessages(null)
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#0F172A")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.bubble_aegis); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 28 } }
        chatContainer.addView(tv); var idx = 0
        val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 6; handler.postDelayed(this, 12L) } else tv.text = full } }
        handler.post(r)
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) { super.onActivityResult(req, res, data); if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; openThreadWorkspace(1); addUser(s); handleInput(s) } }
    private fun handleInput(q: String) {
        val low = q.lowercase()
        if (low.contains("alarm") || low.contains("wake me") || low.contains("kengele")) {
            val nums = Regex("\\d+").findAll(low).map { it.value.toInt() }.toList()
            val hr = nums.getOrNull(0)?.coerceIn(0, 23) ?: 7; val mn = nums.getOrNull(1)?.coerceIn(0, 59) ?: 0
            KestrelExecutiveSuite.triggerSystemAlarm(this, hr, mn, "Kestrel AI Briefing")
            val msg = "Setting your system alarm for %02d:%02d with Kestrel AI morning briefing.".format(hr, mn)
            streamAegis(msg); AegisVoiceAssistant.speak(this, msg, isSwahili); return
        }
        if (low.startsWith("schedule:") || low.startsWith("ratiba:")) {
            val item = q.substringAfter(":").trim()
            val updated = KestrelExecutiveSuite.addScheduleItem(this, item)
            streamAegis(updated); AegisVoiceAssistant.speak(this, "Added to your timetable.", isSwahili); return
        }
        if (low.contains("reply") || low.contains("email") || low.contains("write") || low.contains("jibu")) {
            val drafts = KestrelExecutiveSuite.draftEmailReplies(isSwahili)
            streamAegis(drafts); AegisVoiceAssistant.speak(this, "Here are ready-to-send reply drafts.", isSwahili); return
        }
        if (low.contains("gps") || low.contains("track") || low.contains("location") || low.contains("safety")) {
            val gps = KestrelExecutiveSuite.getOfflineGpsSafetyStatus(this, isSwahili)
            streamAegis(gps); AegisVoiceAssistant.speak(this, "Offline satellite GPS tracker verified.", isSwahili); return
        }
        if (low.startsWith("http") || low.contains("mpesa") || low.contains("m-pesa") || low.contains("pin") || low.contains("bit.ly")) {
            val raw = if (low.startsWith("http")) AegisBridge.nativeScanLink(q) else AegisBridge.nativeScanSms("Check", q)
            val res = JSONObject(raw); val st = res.optString("status", "SAFE"); val sc = res.optInt("score", 0); filamentView.alertMode = st != "SAFE"
            val out = if (st == "MALICIOUS") { CitadelNotificationGuard.fireShieldNotification(this, "Kestrel Scan", sc); "High-Risk Scam ($sc/100): Do NOT tap links or share your M-PESA PIN." } else "Verified Safe ($sc/100): No phishing signatures found."
            streamAegis(out); AegisVoiceAssistant.speak(this, out, isSwahili); return
        }
        val brief = KestrelUniversalBrain.research(q)
        streamAegis(if (isSwahili) brief.textSw else brief.textEn)
        AegisVoiceAssistant.speak(this, if (isSwahili) brief.voiceSw else brief.voiceEn, isSwahili)
    }
}
