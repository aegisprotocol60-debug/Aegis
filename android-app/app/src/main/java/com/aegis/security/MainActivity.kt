package com.aegis.security
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity() {
    private val VOICE_REQ = 101
    private var isSwahili = false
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

        AegisVoiceAssistant.onSpeakingStateChanged = { speaking ->
            runOnUiThread { reactor.isSpeaking = speaking }
        }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}

        showWelcomeBriefing()

        langBtn.setOnClickListener {
            isSwahili = !isSwahili
            updateLanguageLabels()
            showWelcomeBriefing()
        }

        findViewById<TextView>(R.id.btnAskJarvis).setOnClickListener {
            val q = inputBox.text.toString().trim()
            inputBox.setText("")
            handleInput(q)
        }
        chipData.setOnClickListener { handleInput(if (isSwahili) "data yangu" else "my data") }
        chipSpecs.setOnClickListener { handleInput(if (isSwahili) "uwezo wako" else "capabilities") }
        chipShards.setOnClickListener { provisionShards() }

        findViewById<TextView>(R.id.btnVoiceMic).setOnClickListener {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSwahili) "sw-KE" else "en-US")
                }
                startActivityForResult(intent, VOICE_REQ)
            } catch (_: Throwable) {
                outputView.text = if (isSwahili) "Kinasa sauti hakipatikani hapa. Andika swali lako hapa chini." else "Voice input isn't available on this device. Type your message below."
            }
        }
    }

    private fun updateLanguageLabels() {
        if (isSwahili) {
            langBtn.text = "SW | EN"
            coreStatus.text = "Ulinzi wa Nje ya Mtandao • Data Yako Iko Salama"
            inputBox.hint = "Uliza A.E.G.I.S. au bandika SMS..."
            chipData.text = "Data Yangu"
            chipSpecs.text = "Uwezo"
            chipShards.text = "Hifadhi Funguo"
        } else {
            langBtn.text = "EN | SW"
            coreStatus.text = "Offline Shield Active • Zero Data Shared"
            inputBox.hint = "Ask A.E.G.I.S. or paste an SMS..."
            chipData.text = "My Data"
            chipSpecs.text = "Capabilities"
            chipShards.text = "Key Backup"
        }
    }

    private fun showWelcomeBriefing() {
        reactor.alertMode = false
        val sp = getSharedPreferences("aegis_local_audit_prefs", MODE_PRIVATE)
        val blocked = sp.getInt("blocked_count", 0)
        val text = if (isSwahili) {
            "Habari Abdullahi.\n\nNimekuwa nikilinda simu yako nje ya mtandao. Hadi sasa nimezuia jumbe $blocked za ulaghai, na hakuna taarifa yako hata moja iliyotoka nje ya simu hii.\n\nBandika ujumbe wowote wa M-PESA au kiungo hapa chini nikukagulie mara moja."
        } else {
            "Good evening, Abdullahi.\n\nI’ve been guarding your device offline. So far I have blocked $blocked phishing attempts, and zero bytes of your personal data have ever left this phone.\n\nPaste any suspicious SMS or link below and I will inspect it for you immediately."
        }
        val voice = if (isSwahili) {
            "Habari Abdullahi. Nimekuwa nikilinda simu yako nje ya mtandao. Hakuna taarifa yako iliyotoka nje ya simu. Bandika ujumbe wowote nikukagulie."
        } else {
            "Good evening, Abdullahi. I've been guarding your device offline, and zero bytes of your data have left this phone. Paste any suspicious message below and I'll inspect it for you."
        }
        outputView.text = text
        AegisVoiceAssistant.speak(this, voice, isSwahili)
    }

    private fun provisionShards() {
        try {
            val res = JSONObject(AegisBridge.nativeProvisionShards("Abdullahi Ahmed"))
            if (res.optBoolean("ok")) {
                val gArr = res.getJSONArray("guardians")
                val sb = StringBuilder(if (isSwahili) "Funguo 3 za Uokoaji (Chagua 2 kurejesha):\n\n" else "Your 3 Sovereign Recovery Keys (Any 2 restore your vault):\n\n")
                for (i in 0 until gArr.length()) {
                    val g = gArr.getJSONObject(i)
                    sb.append("• ${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n")
                }
                sb.append(if (isSwahili) "\nMpe kila rafiki wa karibu ufunguo mmoja. Ukipoteza simu, wawili wao wanatosha kurejesha akaunti yako." else "\nGive one key to each trusted friend offline. If you ever lose your phone, any two of them can restore your vault.")
                outputView.text = sb.toString()
                AegisVoiceAssistant.speak(this, if (isSwahili) "Nimetengeneza funguo tatu za uokoaji. Wawili kati ya marafiki zako wanaweza kurejesha akaunti yako wakati wowote." else "I've generated your three recovery keys. Give one to each trusted friend—any two can restore your vault offline.", isSwahili)
            }
        } catch (t: Throwable) { outputView.text = "Error: ${t.message}" }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == VOICE_REQ && res == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            handleInput(spoken)
        }
    }

    private fun handleInput(query: String) {
        if (query.isEmpty()) { showWelcomeBriefing(); return }
        val q = query.lowercase()

        if (q.contains("data") || q.contains("privacy") || q.contains("what happened") || q.contains("taarifa")) {
            reactor.alertMode = false
            val msg = if (isSwahili) {
                "Taarifa zako ziko salama kabisa.\n\nA.E.G.I.S. haina ruhusa ya kutumia intaneti kabisa. Kila ujumbe unaokaguliwa unachambuliwa ndani ya simu yako kwa chini ya sekunde moja na kufutwa mara moja kwenye kumbukumbu."
            } else {
                "Your data has never left this phone.\n\nA.E.G.I.S. holds zero internet permissions, making it physically impossible to upload your messages. Every scan runs locally in under a millisecond and is wiped from memory immediately."
            }
            outputView.text = msg
            AegisVoiceAssistant.speak(this, if (isSwahili) "Taarifa zako ziko salama kabisa. Aegis haina ruhusa ya intaneti, kwa hivyo hakuna ujumbe wako unaoweza kutoka nje ya simu." else "Your data has never left this phone. Aegis has zero internet permissions, so nothing you scan can ever be uploaded.", isSwahili)
            return
        }

        if (q.contains("capabilit") || q.contains("feature") || q.contains("who are you") || q.contains("uwezo") || q.contains("wewe ni nani")) {
            reactor.alertMode = false
            val msg = if (isSwahili) {
                "Mimi ni A.E.G.I.S. — mlinzi wako wa usalama wa kidijitali anayefanya kazi bila intaneti.\n\n• Huzuia ulaghai wa M-PESA na viungo hatari papo hapo.\n• Hulinda siri zako kwa usimbaji wa kisasa wa Post-Quantum (ML-KEM-512).\n• Hukupa funguo 3 za uokoaji kupitia marafiki wako wa karibu."
            } else {
                "I am A.E.G.I.S. — your offline cybersecurity intelligence.\n\n• Instant Scam Defense: Blocks fake M-PESA alerts and phishing links in under 1 millisecond without internet.\n• Post-Quantum Vault: Protects your secrets using NIST ML-KEM-512 encryption.\n• Social Key Recovery: Splits your backup key across 3 trusted friends."
            }
            outputView.text = msg
            AegisVoiceAssistant.speak(this, if (isSwahili) "Mimi ni Aegis, mlinzi wako wa usalama anayefanya kazi bila intaneti. Ninazuia ulaghai wa M-Pesa na kulinda siri zako." else "I am Aegis, your offline cybersecurity intelligence. I block M-Pesa scams and phishing links in under a millisecond without needing internet.", isSwahili)
            return
        }

        try {
            val raw = if (query.startsWith("http://") || query.startsWith("https://")) AegisBridge.nativeScanLink(query) else AegisBridge.nativeScanSms("UserCheck", query)
            val res = JSONObject(raw)
            val status = res.optString("status", "SAFE")
            val score = res.optInt("score", 0)
            val isThreat = status == "MALICIOUS" || status == "SUSPICIOUS"
            AegisSecurityLog.recordEvent(this, status, "Score $score", isThreat)
            reactor.alertMode = isThreat

            val (reply, spoken) = if (status == "MALICIOUS") {

coreStatus.setTextColor(Color.parseColor("#EF4444"))
coreStatus.text = if (isSwahili) "HATARI: Ulaghai Umegunduliwa" else "Threat Blocked • High-Risk Phishing"
if (isSwahili) {
Pair("Tahadhari! Huu ni ujumbe hatari wa ulaghai.\n\n1. Usibonyeze kiungo chochote kilichomo.\n2. Usiweke PIN yako ya M-PESA wala neno la siri.\n3. Futa ujumbe huu na umzuie aliyetuma.", "Tahadhari! Huu ni ujumbe hatari wa ulaghai. Usibonyeze kiungo chochote na usiweke PIN yako ya M-Pesa. Futa ujumbe huu mara moja.")
} else {
Pair("Warning — this is a high-risk phishing attempt.\n\n1. Do not tap any link inside this message.\n2. Never enter your M-PESA PIN or password.\n3. Delete this message and block the sender.", "Warning. This is a high-risk phishing attempt. Do not tap the link or share your PIN. I recommend deleting this message right away.")
}
} else if (status == "SUSPICIOUS") {
coreStatus.setTextColor(Color.parseColor("#F59E0B"))
coreStatus.text = if (isSwahili) "CHUKUA TAHADHARI: Ujumbe Unatia Shaka" else "Caution • Suspicious Pattern"
if (isSwahili) {
Pair("Ujumbe huu unatia shaka.\n\nThibitisha kwanza kupitia nambari rasmi ya huduma kwa wateja kabla ya kutuma pesa au kubonyeza kiungo.", "Ujumbe huu unatia shaka. Tafadhali thibitisha kupitia huduma rasmi kwa wateja kabla ya kuchukua hatua yoyote.")
} else {
Pair("This message looks suspicious.\n\nVerify directly through the official app or customer care number before replying or sending money.", "This message looks suspicious. Please verify directly through an official channel before taking any action.")
}
} else {
coreStatus.setTextColor(Color.parseColor("#10B981"))
coreStatus.text = if (isSwahili) "SALAMA: Hakuna Hatari Iliyogunduliwa" else "Verified Safe • No Threats Found"
if (isSwahili) {
Pair("Ujumbe huu uko salama. Hakuna dalili za ulaghai zilizogunduliwa.", "Ujumbe huu uko salama. Hakuna dalili za ulaghai zilizogunduliwa.")
} else {
Pair("This message looks safe. No phishing links or fraud signatures were detected.", "This message looks safe. No phishing links or fraud signatures were detected.")
}
}
outputView.text = reply
scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
AegisVoiceAssistant.speak(this, spoken, isSwahili)
} catch (t: Throwable) { outputView.text = "Notice: ${t.message}" }
}
}
