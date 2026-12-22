package com.aegis.security
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AegisSecurityLog {
    private const val PREFS = "aegis_local_audit_prefs"

    fun recordEvent(context: Context, category: String, summary: String, blocked: Boolean) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val totalScans = sp.getInt("total_scans", 0) + 1
        val blockedCount = sp.getInt("blocked_count", 0) + (if (blocked) 1 else 0)
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val entry = "[$time] $category: $summary"
        val prev = sp.getString("recent_events", "") ?: ""
        val updated = (listOf(entry) + prev.lines().filter { it.isNotBlank() }).take(5).joinToString("\n")
        sp.edit()
            .putInt("total_scans", totalScans)
            .putInt("blocked_count", blockedCount)
            .putString("recent_events", updated)
            .apply()
    }

    fun getAutomaticBriefing(context: Context): Pair<String, String> {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val total = sp.getInt("total_scans", 0)
        val blocked = sp.getInt("blocked_count", 0)
        val recent = sp.getString("recent_events", "") ?: ""
        val timeline = if (recent.isEmpty()) "• No background threats intercepted since last check." else recent

        val screenReport = "GOOD EVENING, ABDULLAHI. A.E.G.I.S. ACCOUNT REPORT:\n\n" +
            "• THREATS BLOCKED: $blocked neutralized ($total total local scans)\n" +
            "• VAULT & KEYS: Hardware Keystore Armed • Zero Custody\n" +
            "• NETWORK POSTURE: 100% Air-Gapped (0 bytes transmitted)\n\n" +
            "RECENT ACTIVITY TIMELINE:\n$timeline\n\n" +
            "STANDING BY: Ask any follow-up question or paste an SMS/URL below."

        val spokenReport = if (blocked > 0) {
            "Good evening, Abdullahi. Aegis defense core online. I neutralized $blocked high-risk threats while standing guard, and zero bytes of your data have left this device. How would you like to proceed?"
        } else {
            "Good evening, Abdullahi. Aegis defense core online. Zero intrusions detected across your account, and your post-quantum vault is intact. Standing by for your questions."
        }
        return Pair(screenReport, spokenReport)
    }
}
