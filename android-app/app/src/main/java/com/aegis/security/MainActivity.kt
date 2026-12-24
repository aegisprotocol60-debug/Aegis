package com.aegis.security
import android.app.Activity
import android.content.*
import android.graphics.Color
import android.os.*
import android.provider.Settings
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
    private lateinit var liveGuardBtn: TextView
    private lateinit var chipData: TextView
    private lateinit var chipSpecs: TextView
    private lateinit var chipShards: TextView

    private val threatReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val sender = intent?.getStringExtra("sender") ?: "Unknown"
            val score = intent?.getIntExtra("score", 90) ?: 90
            domeBg.alertMode = true
            coreStatus.setTextColor(Color.parseColor("#EF4444"))
            coreStatus.text = "Live Guard Intercepted Threat ($score/100)"
            AegisVoiceAssistant.speak(this@MainActivity, "Alert! I just intercepted a suspicious notification from $sender. Do not tap it or share your PIN.", isSwahili)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        domeBg = findViewById(R.id.globeDomeBg); scrollView = findViewById(R.id.mainScrollView)
        chatContainer = findViewById(R.id.chatContainer); inputBox = findViewById(R.id.inputThreatText)
        coreStatus = findViewById(R.id.txtCoreStatus); langBtn = findViewById(R.id.btnLangToggle)
        liveGuardBtn = findViewById(R.id.btnLiveGuard)
        chipData = findViewById(R.id.btnChipData); chipSpecs = findViewById(R.id.btnChipSpecs); chipShards = findViewById(R.id.btnChipShards)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 202)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            registerReceiver(threatReceiver, IntentFilter("com.aegis.security.THREAT_INTERCEPTED"), Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(threatReceiver, IntentFilter("com.aegis.security.THREAT_INTERCEPTED"))
        }

        AegisVoiceAssistant.onSpeakingStateChanged = { s -> runOnUiThread { domeBg.isSpeaking = s } }
        try { HardwareVault.ensureHardwareKeyExists() } catch (_: Throwable) {}
        updateLabels(); runWelcome()

        liveGuardBtn.setOnClickListener {
            addUser(if (isSwahili) "Washa Ulinzi wa Arifa" else "Enable Live Notification Guard")
            streamAegis(if (isSwahili) "Ninafungua mipangilio ya Arifa. Washa 'Citadel AI Live Shield' ili nikague WhatsApp na SMS zako kiotomatiki bila intaneti." else "Opening Android Notification Access. Enable 'Citadel AI Live Shield' so I can scan incoming WhatsApp & SMS alerts automatically offline and send you instant warnings.")
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
---

### Step 3: Wire Daylight Layout, Notification Permission Button & Live Alert Receiver, Push & Build
Click **Copy** on this box, paste into your terminal, and press **Enter** (wait ~2 minutes until 
