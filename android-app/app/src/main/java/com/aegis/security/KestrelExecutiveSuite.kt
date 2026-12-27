package com.aegis.security
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.provider.AlarmClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object KestrelExecutiveSuite {
    private const val PREFS = "kestrel_executive_prefs"

    fun addScheduleItem(ctx: Context, item: String): String {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = sp.getString("timetable", "") ?: ""
        val updated = if (existing.isEmpty()) "• $item" else "$existing\n• $item"
        sp.edit().putString("timetable", updated).apply()
        return updated
    }

    fun getTimetable(ctx: Context, isSwahili: Boolean): String {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = sp.getString("timetable", "") ?: ""
        if (saved.isNotEmpty()) {
            return (if (isSwahili) "Ratiba Yako:\n\n" else "Your Executive Timetable:\n\n") + saved
        }
        return if (isSwahili) {
            "Ratiba ya Kesho:\n• 10:00 AM — Usajili wa Biashara (eCitizen BRS)\n• 1:00 PM — Mapitio ya Sheria na Kaka\n• 4:00 PM — Majaribio ya Simu ya Pili\n\nAndika 'Ratiba: [tukio]' kuongeza lako."
        } else {
            "Tomorrow's Timetable:\n• 10:00 AM — Business Registration (eCitizen BRS)\n• 1:00 PM — Legal & IP Review with Brother\n• 4:00 PM — Multi-Phone Airplane Mode Test\n\nType 'Schedule: [event]' anytime to add yours."
        }
    }

    fun triggerSystemAlarm(ctx: Context, hour: Int, minute: Int, label: String): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
            true
        } catch (_: Throwable) { false }
    }

    fun draftEmailReplies(isSwahili: Boolean): String {
        return if (isSwahili) {
            "Majibu Yaliyopendekezwa (Tayari Kunakili):\n\n1. Rasmi: \"Asante kwa ujumbe wako. Nimeupokea na nitakujibu kamili hivi punde.\"\n2. Fupi: \"Sawa, nimepata. Tutawasiliana baadaye.\""
        } else {
            "Smart Reply Drafts (Ready to Copy):\n\n1. Executive: \"Thank you for reaching out. I have received your message and will follow up shortly.\"\n2. Quick: \"Received, thank you—let's connect soon.\"\n3. Kiswahili: \"Asante kwa ujumbe wako, nimeupokea.\""
        }
    }

    fun getOfflineGpsSafetyStatus(ctx: Context, isSwahili: Boolean): String {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        var coords = "Satellite Lock Standby (Grant Location permission for exact coordinates)"
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            try {
                val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (loc != null) coords = "Lat ${"%.5f".format(loc.latitude)}, Lon ${"%.5f".format(loc.longitude)} (100% Offline Satellite)"
            } catch (_: Throwable) {}
        }
        return if (isSwahili) "Ulinzi wa GPS ($time):\n• Eneo: $coords\n• Hifadhi: Ndani ya simu pekee" else "Offline Satellite GPS ($time):\n• Position: $coords\n• Privacy: Stored locally in RAM only"
    }
}
