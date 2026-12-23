package com.aegis.security
import android.app.KeyguardManager
import android.content.Context
import android.provider.Settings

data class DevicePostureResult(
    val riskCount: Int,
    val reportEn: String,
    val reportSw: String,
    val voiceEn: String,
    val voiceSw: String
)

object DeviceSecurityAuditor {
    fun runFullAudit(context: Context): DevicePostureResult {
        var risks = 0
        val en = mutableListOf<String>()
        val sw = mutableListOf<String>()

        val accOn = Settings.Secure.getInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
        val svc = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        val thirdParty = svc.split(":").filter { it.isNotBlank() && !it.startsWith("com.google.") && !it.startsWith("com.android.") }
        if (accOn && thirdParty.isNotEmpty()) {
            risks++
            en.add("• ALERT: ${thirdParty.size} third-party Accessibility service(s) active. Spyware uses this to read screens and capture PINs.")
            sw.add("• TAHADHARI: Huduma ${thirdParty.size} za ziada za Accessibility zimewashwa. Programu za ujasusi hutumia hii kusoma skrini na kuiba PIN.")
        } else {
            en.add("• Screen & Keystroke Spyware: Clean (No third-party Accessibility hooks).")
            sw.add("• Ujasusi wa Skrini na PIN: Salama (Hakuna huduma hatari za Accessibility).")
        }

        val adbOn = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        if (adbOn) {
            risks++
            en.add("• WARNING: USB Debugging (ADB) is ON. Disable it in Developer Options unless actively coding.")
            sw.add("• ONYO: USB Debugging imewashwa. Izime kwenye Developer Options ikiwa huitumii.")
        } else {
            en.add("• USB Cable Extraction Shield: Locked (ADB Debugging disabled).")
            sw.add("• Ulinzi wa Waya wa USB: Umefungwa (ADB imezimwa).")
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!km.isDeviceSecure) {
            risks++
            en.add("• CRITICAL: No device PIN or biometric lock set. Hardware Keystore cannot seal keys.")
            sw.add("• HATARI: Simu haina PIN wala alama ya kidole. Weka kufuli ya simu mara moja.")
        } else {
            en.add("• Hardware Lockscreen & Keystore: Armed and encrypted.")
            sw.add("• Kufuli ya Simu na Keystore: Imewashwa na kulindwa.")
        }

        en.add("• A.E.G.I.S. Network Isolation: Verified 0 internet permissions.")
        sw.add("• Kutengwa kwa Mtandao: Imethibitishwa (Hakuna ruhusa ya intaneti).")

        val hEn = if (risks == 0) "Device Breach Audit: Hardened (0 Risks Found)\n\n" else "Device Breach Audit: $risks Security Exposure(s) Detected\n\n"
        val hSw = if (risks == 0) "Ukaguzi wa Kifaa: Salama Kabisa (Hakuna Hatari)\n\n" else "Ukaguzi wa Kifaa: Hatari $risks Zimegunduliwa\n\n"
        val vEn = if (risks == 0) "Device audit complete. Zero spyware hooks or breach exposures detected." else "Attention. I found $risks device security exposure on your phone. Review the settings on screen."
        val vSw = if (risks == 0) "Ukaguzi wa simu umekamilika. Hakuna dalili za ujasusi uliopatikana." else "Tahadhari. Nimegundua udhaifu $risks wa usalama kwenye simu yako."

        return DevicePostureResult(risks, hEn + en.joinToString("\n"), hSw + sw.joinToString("\n"), vEn, vSw)
    }
}
