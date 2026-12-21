package com.aegis.security

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import org.json.JSONObject

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. Bind device identity to hardware Android Keystore on launch
        HardwareVault.ensureHardwareKeyExists()

        val inputBox = findViewById<EditText>(R.id.inputThreatText)
        val scanBtn = findViewById<Button>(R.id.btnScanThreat)
        val provisionBtn = findViewById<Button>(R.id.btnProvisionGuardians)
        val outputView = findViewById<TextView>(R.id.txtResultOutput)

        // 2. Wake-on-Tap Offline Micro Guardian Scan (<1ms)
        scanBtn.setOnClickListener {
            val text = inputBox.text.toString().trim()
            if (text.isEmpty()) {
                outputView.text = "Enter an SMS or URL to inspect offline."
                return@setOnClickListener
            }
            val rawJson = if (text.startsWith("http://") || text.startsWith("https://")) {
                AegisBridge.nativeScanLink(text)
            } else {
                AegisBridge.nativeScanSms("ManualCheck", text)
            }
            val res = JSONObject(rawJson)
            val status = res.optString("status")
            val score = res.optInt("score")
            val reasons = res.optJSONArray("reasons")?.join(", ") ?: "None"
            outputView.text = "VERDICT: $status\nRisk Score: $score/100\nDetails: $reasons\n(Zero telemetry • Inspected 100% offline)"
        }

        // 3. Zero-Custody 3-Friend Shamir Recovery Setup
        provisionBtn.setOnClickListener {
            val rawJson = AegisBridge.nativeProvisionShards("SovereignUser")
            val res = JSONObject(rawJson)
            if (res.optBoolean("ok")) {
                val guardians = res.getJSONArray("guardians")
                val sb = StringBuilder("2-OF-3 SOVEREIGN GUARDIAN SHARDS GENERATED:\n\n")
                for (i in 0 until guardians.length()) {
                    val g = guardians.getJSONObject(i)
                    sb.append("${g.getString("role_label")}: ${g.getString("shard_hex").take(20)}...\n")
                }
                sb.append("\nShare 1 QR shard with each trusted friend or enterprise officer.")
                outputView.text = sb.toString()
            }
        }
    }
}
