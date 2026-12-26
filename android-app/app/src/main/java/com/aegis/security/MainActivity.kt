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
    private var lastReportForShare = ""
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var domeBg: GlobalDomeBackgroundView
    private lateinit var scrollView: ScrollView
    private lateinit var chatContainer: LinearLayout
    private lateinit var inputBox: EditText
    private lateinit var coreStatus: TextView
    private lateinit var langBtn: TextView
    private lateinit var liveGuardBtn: TextView
    private lateinit var chipData: TextView
    private lateinit var chipSpecs: TextView
    private lateinit var chipShards: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        domeBg = findViewById(R.id.globeDomeBg); scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer); inputBox = findViewById(R.id.inputThreatText)
        coreStatus = findViewById(R.id.txtCoreStatus); langBtn = findViewById(R.id.btnLangToggle)
        liveGuardBtn = findViewById(R.id.btnLiveGuard); chipData = findViewById(R.id.btnChipData)
        chipSpecs = findViewById(R.id.btnChipSpecs); chipShards = findViewById(R.id.btnChipShards)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 202)
        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { domeBg.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        updateLabels(); runWelcome()
        liveGuardBtn.setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        langBtn.setOnClickListener { isSwahili = !isSwahili; updateLabels(); runWelcome() }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        chipData.setOnClickListener { addUser("Breach Audit"); runAudit() }
        chipSpecs.setOnClickListener { addUser("Cyber Intel"); handleInput("cyber") }
        chipShards.setOnClickListener { addUser("Key Backup"); provisionShards() }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US") }, VOICE_REQ) }
            catch (_: Throwable) { streamAegis("Voice input unavailable here. Type below.") }
        }
    }
    private fun updateLabels() {
        langBtn.text = if (isSwahili) "SW | EN" else "EN | SW"
        liveGuardBtn.text = if (isSwahili) "Ulinzi Hai" else "Live Guard"
        inputBox.hint = if (isSwahili) "Zungumza na Citadel AI..." else "Chat with Citadel AI or paste SMS..."
        chipData.text = if (isSwahili) "Kagua Simu" else "Breach Audit"
        chipSpecs.text = if (isSwahili) "Elimu Cyber" else "Cyber Intel"
        chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
    }
    private fun addUser(msg: String) {
        val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END; topMargin = 12; bottomMargin = 6; marginStart = 64 } }
        chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }
    private fun streamAegis(full: String) {
        handler.removeCallbacksAndMessages(null)
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#0F172A")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.bubble_aegis); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(-1, -2).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 32 } }
        chatContainer.addView(tv); var idx = 0
        val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 6; handler.postDelayed(this, 12L) } else tv.text = full } }
        handler.post(r)
    }
    private fun runWelcome() {
        val blocked = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE).getInt("blocked_count", 0)
        val msg = if (isSwahili) "Habari Abdullahi! Citadel AI iko hai nje ya mtandao. Jumbe zilizozuiwa: $blocked." else "Hello Abdullahi! Citadel AI is active offline ($blocked threats blocked). Tap Live Guard to protect notifications automatically or chat with me!"
        streamAegis(msg); AegisVoiceAssistant.speak(this, msg, isSwahili)
    }
    private fun runAudit() { val a = DeviceSecurityAuditor.runFullAudit(this); domeBg.alertMode = a.riskCount > 0; streamAegis(if (isSwahili) a.reportSw else a.reportEn); AegisVoiceAssistant.speak(this, if (isSwahili) a.voiceSw else a.voiceEn, isSwahili) }
    private fun provisionShards() { try { val r = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed")); if (r.optBoolean("ok")) streamAegis("3 Sovereign Recovery Keys generated offline.") } catch (_: Throwable) {} }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) { super.onActivityResult(req, res, data); if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; addUser(s); handleInput(s) } }
    private fun handleInput(q: String) {
        CitadelChatEngine.replyToHuman(q)?.let { streamAegis(if (isSwahili) it.textSw else it.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) it.voiceSw else it.voiceEn, isSwahili); return }
        if (q.lowercase().contains("audit") || q.lowercase().contains("kagua")) { runAudit(); return }
        GlobalCyberKnowledge.lookup(q)?.let { streamAegis(if (isSwahili) it.textSw else it.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) it.voiceSw else it.voiceEn, isSwahili); return }
        val raw = if (q.startsWith("http")) AegisBridge.nativeScanLink(q) else AegisBridge.nativeScanSms("Check", q)
        val res = JSONObject(raw); val st = res.optString("status", "SAFE"); val sc = res.optInt("score", 0); domeBg.alertMode = st != "SAFE"
        val out = if (st == "MALICIOUS") { CitadelNotificationGuard.fireShieldNotification(this, "Scanned", sc); "High-Risk Scam ($sc/100): Do NOT tap links or share your M-PESA PIN." } else "Verified Safe ($sc/100): No phishing signatures found."
        streamAegis(out); AegisVoiceAssistant.speak(this, out, isSwahili)
    }
}
