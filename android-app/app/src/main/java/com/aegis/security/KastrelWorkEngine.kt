package com.aegis.security
import android.content.*
import android.net.Uri

object KastrelWorkEngine {
    data class WorkDraft(val recipient: String, val subject: String, val body: String)

    fun generateDraft(prompt: String): WorkDraft {
        val email = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").find(prompt)?.value ?: ""
        val isHw = prompt.lowercase().let { it.contains("assignment") || it.contains("homework") || it.contains("professor") || it.contains("essay") }
        val topic = prompt.replace(email, "").substringAfter("about").substringAfter("on").substringAfter(":").trim().ifEmpty { prompt.take(55) }
        return if (isHw) {
            WorkDraft(email, "Assignment Submission: $topic", "Dear Professor / Instructor,\n\nPlease find my completed assignment analysis on \"$topic\":\n\n1. Core Thesis & Problem Framing\n   Evaluating the theoretical principles, structural constraints, and real-world operational trade-offs of $topic.\n\n2. Analytical Breakdown\n   • First-Principles Architecture: Decomposing key components, latency, and security invariants.\n   • Empirical Validation: Cross-checking practical outcomes against established industry benchmarks.\n\n3. Conclusion\n   Combining rigorous methodology with verifiable execution delivers resilient, reproducible results.\n\nRespectfully submitted,\nPrepared via KASTREL 2027")
        } else {
            WorkDraft(email, "Executive Proposal: $topic", "Dear Partner / Team,\n\nPlease review our structured proposal regarding $topic:\n\n• Strategic Impact: Accelerates execution while lowering operational risk.\n• Security & Compliance: Engineered to meet strict privacy and reliability standards.\n• Next Step: Available for a brief 15-minute alignment call to finalize terms.\n\nWarm regards,\nExecutive Office • KASTREL 2027")
        }
    }

    fun executeEmail(ctx: Context, d: WorkDraft) {
        try {
            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(d.recipient)}")).apply {
                putExtra(Intent.EXTRA_SUBJECT, d.subject); putExtra(Intent.EXTRA_TEXT, d.body); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(i, "Execute & Send Email").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {}
    }
}
