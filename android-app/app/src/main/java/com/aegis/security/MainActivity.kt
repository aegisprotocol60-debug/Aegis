package com.aegis.security
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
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
    private lateinit var chipData: TextView
    private lateinit var chipSpecs: TextView
    private lateinit var chipShards: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        domeBg = findViewById(R.id.globeDomeBg); scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer); inputBox = findViewById(R.id.inputThreatText)
        coreStatus = findViewById(R.id.txtCoreStatus); langBtn = findViewById(R.id.btnLangToggle)
        chipData = findViewById(R.id.btnChipData); chipSpecs = findViewById(R.id.btnChipSpecs); chipShards = findViewById(R.id.btnChipShards)

        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { domeBg.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        updateLabels(); runWelcome()

        langBtn.setOnClickListener { isSwahili = !isSwahili; updateLabels(); runWelcome() }
        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener { val q = inputBox.text.toString().trim(); inputBox.setText(""); if (q.isNotEmpty()) { addUser(q); handleInput(q) } }
        chipData.setOnClickListener { addUser(if (isSwahili) "Kagua simu" else "Run breach audit"); runAudit() }
        chipSpecs.setOnClickListener { addUser(if (isSwahili) "Elimu ya usalama" else "Global cyber defense"); handleInput("cyber") }
        chipShards.setOnClickListener {
            val l = chipShards.text.toString()
            if (lastReportForShare.isNotEmpty() && (l.contains("Share", true) || l.contains("Shiriki", true))) startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, lastReportForShare) }, "Share Alert"))
            else { addUser(if (isSwahili) "Funguo za uokoaji" else "Generate recovery keys"); provisionShards() }
        }
        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US") }, VOICE_REQ) }
            catch (_: Throwable) { streamAegis(if (isSwahili) "Kinasa sauti hakipatikani hapa." else "Voice input unavailable here. Type below.") }
        }
    }

    private fun updateLabels() {
        langBtn.text = if (isSwahili) "SW | EN" else "EN | SW"
        inputBox.hint = if (isSwahili) "Zungumza na A.E.G.I.S. au bandika SMS..." else "Talk to A.E.G.I.S. or paste an SMS..."
        chipData.text = if (isSwahili) "Kagua Simu" else "Breach Audit"
        chipSpecs.text = if (isSwahili) "Elimu Cyber" else "Cyber Intel"
        chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
    }

    private fun addUser(msg: String) {
        val tv = TextView(this).apply { text = msg; setTextColor(Color.parseColor("#F8FAFC")); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.END; topMargin = 12; bottomMargin = 6; marginStart = 64 } }
        chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun streamAegis(full: String) {
        handler.removeCallbacksAndMessages(null)

val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#F1F5F9")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.bubble_aegis); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 32 } }
chatContainer.addView(tv); var idx = 0
val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 6; handler.postDelayed(this, 12L) } else tv.text = full } }
handler.post(r)
}
private fun runWelcome() {
val audit = DeviceSecurityAuditor.runFullAudit(this); domeBg.alertMode = audit.riskCount > 0
val blocked = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE).getInt("blocked_count", 0)
coreStatus.setTextColor(Color.parseColor("#00F5D4"))
coreStatus.text = if (isSwahili) "Kuba la Ulinzi wa Dunia • Nje ya Mtandao" else "Global Cyber Dome Active • Air-Gapped"
val msg = if (isSwahili) "Habari Abdullahi.\n\nKuba la ulinzi la A.E.G.I.S. liko hai nje ya mtandao. Nimezuia jumbe $blocked za ulaghai, na hakuna taarifa yako iliyotoka nje ya simu.\n\nNiulize swali lolote la usalama wa mtandao duniani au bandika SMS nikukagulie." else "Good evening, Abdullahi.\n\nYour Global Cyber Dome is active offline. I've blocked $blocked phishing attempts so far, and zero bytes of your data have ever left this phone.\n\nAsk me anything about global cybersecurity—or paste any SMS or link to inspect it immediately."
val voice = if (isSwahili) "Habari Abdullahi. Kuba la ulinzi la Aegis liko hai nje ya mtandao. Niulize swali lolote au bandika ujumbe nikukagulie." else "Good evening, Abdullahi. Your Global Cyber Dome is active offline, and zero bytes of your data have left this device. How can I help protect you today?"
streamAegis(msg); AegisVoiceAssistant.speak(this, voice, isSwahili)
}
private fun runAudit() {
val audit = DeviceSecurityAuditor.runFullAudit(this); domeBg.alertMode = audit.riskCount > 0
coreStatus.setTextColor(Color.parseColor(if (audit.riskCount > 0) "#FF9500" else "#00F5D4"))
coreStatus.text = if (isSwahili) (if (audit.riskCount > 0) "Onyo: Udhaifu ${audit.riskCount}" else "Kifaa Kiko Salama") else (if (audit.riskCount > 0) "Exposure Found • ${audit.riskCount} Risk(s)" else "Device Hardened • 0 Spyware Hooks")
streamAegis(if (isSwahili) audit.reportSw else audit.reportEn); AegisVoiceAssistant.speak(this, if (isSwahili) audit.voiceSw else audit.voiceEn, isSwahili)
}
private fun provisionShards() {
try {
val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
if (res.optBoolean("ok")) {
val gArr = res.getJSONArray("guardians"); val sb = StringBuilder(if (isSwahili) "Funguo 3 za Uokoaji (Chagua 2):\n\n" else "Your 3 Sovereign Recovery Keys (Any 2 restore vault):\n\n")
for (i in 0 until gArr.length()) { val g = gArr.getJSONObject(i); sb.append("• ${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n") }
streamAegis(sb.toString()); AegisVoiceAssistant.speak(this, if (isSwahili) "Nimetengeneza funguo tatu za uokoaji." else "Three offline recovery keys generated.", isSwahili)
}
} catch (t: Throwable) { streamAegis("Notice: ${t.message}") }
}
override fun onActivityResult(req: Int, res: Int, data: Intent?) {
super.onActivityResult(req, res, data)
if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; addUser(s); handleInput(s) }
}
private fun handleInput(query: String) {
val q = query.lowercase()
if (q.contains("breach") || q.contains("hack") || q.contains("audit") || q.contains("kagua")) { runAudit(); return }
val intel = GlobalCyberKnowledge.lookup(query)
if (intel != null) {
domeBg.alertMode = false; coreStatus.setTextColor(Color.parseColor("#38BDF8"))
coreStatus.text = if (isSwahili) "Elimu ya Usalama wa Mtandao" else "Global Cyber Intelligence • Verified"
streamAegis(if (isSwahili) intel.textSw else intel.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) intel.voiceSw else intel.voiceEn, isSwahili); return
}
if (q.contains("data") || q.contains("privacy") || q.contains("taarifa")) {
domeBg.alertMode = false; streamAegis(if (isSwahili) "A.E.G.I.S. haina ruhusa ya intaneti kabisa. Hakuna taarifa inayotoka nje ya simu." else "Zero internet permissions declared. Not a single byte of your data ever leaves this device.")
AegisVoiceAssistant.speak(this, if (isSwahili) "Taarifa zako ziko salama kabisa." else "Your data has never left this device.", isSwahili); return
}
try {
val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("UserCheck", query)
val res = JSONObject(raw); val status = res.optString("status", "SAFE"); val score = res.optInt("score", 0)
val isThreat = status == "MALICIOUS" || status == "SUSPICIOUS"
AegisSecurityLog.recordEvent(this, status, "Score $score", isThreat); domeBg.alertMode = isThreat
val (reply, spoken) = if (status == "MALICIOUS") {
coreStatus.setTextColor(Color.parseColor("#FF3B30")); coreStatus.text = if (isSwahili) "HATARI: Ulaghai ($score/100)" else "Threat Neutralized • Risk $score/100"
chipShards.text = if (isSwahili) "Shiriki Tahadhari" else "Share Proof"
lastReportForShare = CitadelThreatTelemetry.buildSignedProofPacket("HIGH_RISK_PHISHING", score)
if (isSwahili) Pair("Tahadhari! Ulaghai umegunduliwa ($score/100).\n1. Usibonyeze kiungo.\n2. Usiweke PIN ya M-PESA.\n3. Futa ujumbe.", "Tahadhari! Huu ni ujumbe hatari wa ulaghai. Usiweke PIN yako.") else Pair("High-Risk Phishing ($score/100)\n1. Do not tap any link.\n2. Never enter your M-PESA PIN.\n3. Delete and block sender.", "Warning. This is a high-risk phishing attempt. Do not share your PIN.")
} else if (status == "SUSPICIOUS") {
coreStatus.setTextColor(Color.parseColor("#FF9500")); coreStatus.text = if (isSwahili) "CHUKUA TAHADHARI ($score/100)" else "Caution • Suspicious ($score/100)"
if (isSwahili) Pair("Ujumbe unatia shaka ($score/100). Thibitisha kupitia huduma rasmi.", "Ujumbe huu unatia shaka.") else Pair("Suspicious Pattern ($score/100). Verify via official customer care.", "This message looks suspicious.")
} else {
coreStatus.setTextColor(Color.parseColor("#00F5D4")); coreStatus.text = if (isSwahili) "SALAMA: Hakuna Hatari" else "Verified Safe • Clean"
chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
if (isSwahili) Pair("Ujumbe uko salama. Hakuna dalili za ulaghai.", "Ujumbe huu uko salama.") else Pair("Verified Clean. No phishing or fraud signatures found.", "This message looks safe.")
}
streamAegis(reply); AegisVoiceAssistant.speak(this, spoken, isSwahili)
} catch (t: Throwable) { streamAegis("Notice: ${t.message}") }
}
}
    override fun onDestroy() { super.onDestroy(); try { unregisterReceiver(threatReceiver) } catch (_: Throwable) {} }

    private fun updateLabels() {
        langBtn.text = if (isSwahili) "SW | EN" else "EN | SW"
        liveGuardBtn.text = if (isSwahili) "Ulinzi Hai" else "Live Guard"
        inputBox.hint = if (isSwahili) "Zungumza na Citadel AI au bandika SMS..." else "Chat with Citadel AI or paste an SMS..."
        chipData.text = if (isSwahili) "Kagua Simu" else "Breach Audit"
        chipSpecs.text = if (isSwahili) "Elimu Cyber" else "Cyber Intel"
        chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
    }

    private fun addUser(msg: String) {
        val tv = TextView(this).apply { text = msg; setTextColor(Color.WHITE); textSize = 14f; setBackgroundResource(R.drawable.bubble_user); setPadding(34, 22, 34, 22); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.END; topMargin = 12; bottomMargin = 6; marginStart = 64 } }
        chatContainer.addView(tv); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun streamAegis(full: String) {
        handler.removeCallbacksAndMessages(null)
        val tv = TextView(this).apply { text = ""; setTextColor(Color.parseColor("#0F172A")); textSize = 14.5f; setLineSpacing(6f, 1f); setBackgroundResource(R.drawable.bubble_aegis); setPadding(36, 26, 36, 26); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.START; topMargin = 8; bottomMargin = 10; marginEnd = 32 } }
        chatContainer.addView(tv); var idx = 0
        val r = object : Runnable { override fun run() { if (idx <= full.length) { tv.text = full.substring(0, idx); scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }; idx += 6; handler.postDelayed(this, 12L) } else tv.text = full } }
        handler.post(r)
    }

    private fun runWelcome() {
        val audit = DeviceSecurityAuditor.runFullAudit(this); domeBg.alertMode = audit.riskCount > 0
        val blocked = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE).getInt("blocked_count", 0)
        coreStatus.setTextColor(Color.parseColor("#0284C7"))
        coreStatus.text = if (isSwahili) "Ulinzi wa Dunia • Nje ya Mtandao" else "Global Earth Shield Active • Air-Gapped"
        val msg = if (isSwahili) "Habari Abdullahi!\n\nCitadel AI iko hai nje ya mtandao. Nimezuia jumbe $blocked za ulaghai. Gusa 'Ulinzi Hai' juu kuruhusu nikague arifa zako za WhatsApp na SMS kiotomatiki, au zungumza nami kuhusu chochote!" else "Hello Abdullahi!\n\nCitadel AI is active offline. I've blocked $blocked phishing attempts so far. Tap 'Live Guard' at the top to let me protect your incoming WhatsApp & SMS notifications in real time—or just chat with me about anything!"
        val voice = if (isSwahili) "Habari Abdullahi! Citadel AI iko hai nje ya mtandao. Tunaweza kuzungumza kawaida au kukagua arifa zako." else "Hello Abdullahi! Citadel AI is active offline. Tap Live Guard to protect your notifications automatically, or just chat with me about anything!"
        streamAegis(msg); AegisVoiceAssistant.speak(this, voice, isSwahili)
    }

    private fun runAudit() {
        val audit = DeviceSecurityAuditor.runFullAudit(this); domeBg.alertMode = audit.riskCount > 0
        coreStatus.setTextColor(Color.parseColor(if (audit.riskCount > 0) "#EA580C" else "#059669"))
        coreStatus.text = if (isSwahili) (if (audit.riskCount > 0) "Onyo: Udhaifu ${audit.riskCount}" else "Kifaa Kiko Salama") else (if (audit.riskCount > 0) "Exposure Found • ${audit.riskCount} Risk(s)" else "Device Hardened • 0 Spyware Hooks")
        streamAegis(if (isSwahili) audit.reportSw else audit.reportEn); AegisVoiceAssistant.speak(this, if (isSwahili) audit.voiceSw else audit.voiceEn, isSwahili)
    }

    private fun provisionShards() {
        try {
            val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
            if (res.optBoolean("ok")) {
                val gArr = res.getJSONArray("guardians"); val sb = StringBuilder(if (isSwahili) "Funguo 3 za Uokoaji (Chagua 2):\n\n" else "Your 3 Sovereign Recovery Keys (Any 2 restore vault):\n\n")
                for (i in 0 until gArr.length()) { val g = gArr.getJSONObject(i); sb.append("• ${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n") }
                streamAegis(sb.toString()); AegisVoiceAssistant.speak(this, if (isSwahili) "Nimetengeneza funguo tatu za uokoaji." else "Three offline recovery keys generated.", isSwahili)
            }
        } catch (t: Throwable) { streamAegis("Notice: ${t.message}") }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == VOICE_REQ && res == RESULT_OK) { val s = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return; addUser(s); handleInput(s) }
    }

    private fun handleInput(query: String) {
        val chatReply = CitadelChatEngine.replyToHuman(query)
        if (chatReply != null) {
            domeBg.alertMode = false
            streamAegis(if (isSwahili) chatReply.textSw else chatReply.textEn)
            AegisVoiceAssistant.speak(this, if (isSwahili) chatReply.voiceSw else chatReply.voiceEn, isSwahili); return
        }
        val q = query.lowercase()
        if (q.contains("breach") || q.contains("hack") || q.contains("audit") || q.contains("kagua")) { runAudit(); return }
        val intel = GlobalCyberKnowledge.lookup(query)
        if (intel != null) {
            domeBg.alertMode = false; coreStatus.setTextColor(Color.parseColor("#0284C7"))
            coreStatus.text = if (isSwahili) "Elimu ya Usalama wa Mtandao" else "Global Cyber Intelligence • Verified"
            streamAegis(if (isSwahili) intel.textSw else intel.textEn); AegisVoiceAssistant.speak(this, if (isSwahili) intel.voiceSw else intel.voiceEn, isSwahili); return
        }
        try {
            val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("UserCheck", query)
            val res = JSONObject(raw); val status = res.optString("status", "SAFE"); val score = res.optInt("score", 0)
            val isThreat = status == "MALICIOUS" || status == "SUSPICIOUS"
            AegisSecurityLog.recordEvent(this, status, "Score $score", isThreat); domeBg.alertMode = isThreat
            val (reply, spoken) = if (status == "MALICIOUS") {
                coreStatus.setTextColor(Color.parseColor("#DC2626")); coreStatus.text = if (isSwahili) "HATARI: Ulaghai ($score/100)" else "Threat Neutralized • Risk $score/100"
                chipShards.text = if (isSwahili) "Shiriki Tahadhari" else "Share Proof"
                lastReportForShare = CitadelThreatTelemetry.buildSignedProofPacket("HIGH_RISK_PHISHING", score)
                CitadelNotificationGuard.fireShieldNotification(this, "Scanned Message", score)
                if (isSwahili) Pair("Tahadhari! Ulaghai umegunduliwa ($score/100).\n1. Usibonyeze kiungo.\n2. Usiweke PIN ya M-PESA.\n3. Futa ujumbe.", "Tahadhari! Huu ni ujumbe hatari wa ulaghai. Usiweke PIN yako.") else Pair("High-Risk Phishing ($score/100)\n1. Do not tap any link.\n2. Never enter your M-PESA PIN.\n3. Delete and block sender.", "Warning. High-risk phishing confirmed. Do not share your PIN.")
            } else if (status == "SUSPICIOUS") {
                coreStatus.setTextColor(Color.parseColor("#D97706")); coreStatus.text = if (isSwahili) "CHUKUA TAHADHARI ($score/100)" else "Caution • Suspicious ($score/100)"
                if (isSwahili) Pair("Ujumbe unatia shaka ($score/100). Thibitisha kupitia huduma rasmi.", "Ujumbe huu unatia shaka.") else Pair("Suspicious Pattern ($score/100). Verify via official customer care.", "This message looks suspicious.")
            } else {
                coreStatus.setTextColor(Color.parseColor("#059669")); coreStatus.text = if (isSwahili) "SALAMA: Hakuna Hatari" else "Verified Safe • Clean"
                chipShards.text = if (isSwahili) "Hifadhi Funguo" else "Key Backup"
                if (isSwahili) Pair("Ujumbe uko salama. Hakuna dalili za ulaghai.", "Ujumbe huu uko salama.") else Pair("Verified Clean. No phishing or fraud signatures found.", "This message looks safe.")
            }
            streamAegis(reply); AegisVoiceAssistant.speak(this, spoken, isSwahili)
        } catch (t: Throwable) { streamAegis("Notice: ${t.message}") }
    }
}
