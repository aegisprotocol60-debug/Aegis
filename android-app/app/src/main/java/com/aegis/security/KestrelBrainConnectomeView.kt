package com.aegis.security
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.*
import kotlin.math.*

class KestrelBrainConnectomeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var isDarkMode = false
    var isSwahili = false
    var isSpeaking = false
    var alertMode = false
    var onRiverSelected: ((Int) -> Unit)? = null

    private var openAmount = 0f
    private var targetOpen = 0f
    private var vel = 0f
    private var time = 0f
    private var dragging = false
    private var hoveredRiver = -1

    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val path = Path()
    private val hemiPath = Path()
    private val riverPts = Array(4) { PointF() }
    private val enTitles = arrayOf("Live Shield & GPS", "Copilot & Research", "Timetable & Alarm", "Quantum Vault")
    private val swTitles = arrayOf("Ulinzi Hai & GPS", "Msaidizi & Utafiti", "Ratiba & Kengele", "Hazina ya Siri")
    private val riverColors = intArrayOf(Color.parseColor("#10B981"), Color.parseColor("#0284C7"), Color.parseColor("#F59E0B"), Color.parseColor("#8B5CF6"))
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val cx = width / 2f; val cy = height * 0.47f
        val dist = hypot(e.x - cx, e.y - cy)
        val maxSpread = minOf(width, height) * 0.35f
        when (e.action) {
            MotionEvent.ACTION_DOWN -> if (dist < maxSpread * 1.15f) { dragging = true; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); return true }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                targetOpen = (dist / maxSpread).coerceIn(0f, 1.15f)
                var nearest = -1; var bestD = maxSpread * 0.42f
                if (openAmount > 0.42f) { for (i in 0..3) { val d = hypot(e.x - riverPts[i].x, e.y - riverPts[i].y); if (d < bestD) { bestD = d; nearest = i } } }
                if (nearest != hoveredRiver) { hoveredRiver = nearest; if (nearest != -1) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                dragging = false
                if (hoveredRiver != -1 && openAmount > 0.42f) {
                    val chosen = hoveredRiver; hoveredRiver = -1; targetOpen = 0f
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onRiverSelected?.invoke(chosen)
                } else targetOpen = if (targetOpen > 0.40f) 1f else 0f
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    private fun drawHemisphere(c: Canvas, cx: Float, cy: Float, r: Float, isLeft: Boolean) {
        val dir = if (isLeft) -1f else 1f
        hemiPath.reset()
        hemiPath.moveTo(cx + dir * r * 0.04f, cy - r * 0.92f)
        hemiPath.cubicTo(cx + dir * r * 0.85f, cy - r * 1.05f, cx + dir * r * 1.18f, cy - r * 0.35f, cx + dir * r * 1.06f, cy + r * 0.12f)
        hemiPath.cubicTo(cx + dir * r * 1.12f, cy + r * 0.65f, cx + dir * r * 0.68f, cy + r * 0.98f, cx + dir * r * 0.04f, cy + r * 0.86f)
        hemiPath.close()
        fillP.shader = RadialGradient(cx + dir * r * 0.35f, cy - r * 0.25f, r * 1.3f,
            intArrayOf(if (alertMode) Color.parseColor("#FCA5A5") else Color.parseColor("#E0F2FE"), if (alertMode) Color.parseColor("#EF4444") else Color.parseColor("#0284C7"), if (isDarkMode) Color.parseColor("#1E1B4B") else Color.parseColor("#0369A1")),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(hemiPath, fillP); fillP.shader = null
        strokeP.color = if (isDarkMode) Color.parseColor("#7DD3FC") else Color.parseColor("#0369A1"); strokeP.strokeWidth = 3f; c.drawPath(hemiPath, strokeP)
        strokeP.color = Color.argb(185, 251, 191, 36); strokeP.strokeWidth = 2.2f
        for (f in 0..3) {
            val yBase = cy - r * 0.52f + f * r * 0.34f
            path.reset(); path.moveTo(cx + dir * r * 0.14f, yBase)
            path.cubicTo(cx + dir * r * 0.48f, yBase - r * 0.14f, cx + dir * r * 0.68f, yBase + r * 0.16f, cx + dir * r * 0.92f, yBase - r * 0.04f)
            c.drawPath(path, strokeP)
        }
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        vel = (vel + (targetOpen - openAmount) * 0.15f) * 0.77f
        openAmount = (openAmount + vel).coerceIn(0f, 1.18f)
        val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2f; val cy = h * 0.47f
        val brainR = minOf(w, h) * 0.175f * (1f + 0.045f * sin(time)); val spreadR = minOf(w, h) * 0.34f * openAmount
        c.drawColor(if (isDarkMode) Color.parseColor("#05070D") else Color.parseColor("#FAF8F5"))
        val angles = doubleArrayOf(-135.0, -45.0, 135.0, 45.0); val titles = if (isSwahili) swTitles else enTitles
        if (openAmount > 0.03f) {
            for (rIdx in 0..3) {
                val baseRad = Math.toRadians(angles[rIdx])
                val destX = cx + (spreadR * cos(baseRad)).toFloat(); val destY = cy + (spreadR * sin(baseRad)).toFloat()
                riverPts[rIdx].set(destX, destY)
                val isHot = hoveredRiver == rIdx; val baseCol = riverColors[rIdx]
                val alpha = if (isHot) 240 else if (hoveredRiver != -1) 55 else 150
                for (s in 0 until 30) {
                    val tNorm = (s - 14.5f) / 14.5f; val originSpread = tNorm * brainR * 0.65f
                    val startX = cx + (-sin(baseRad) * originSpread).toFloat(); val startY = cy + (cos(baseRad) * originSpread).toFloat()
                    val harmonic = sin(time * 1.4f + s * 0.28f + rIdx) * 26f * openAmount * (1f - 0.5f * abs(tNorm))
                    val midX = (startX + destX) * 0.5f - (sin(baseRad) * (originSpread * 0.7f + harmonic)).toFloat()
                    val midY = (startY + destY) * 0.5f + (cos(baseRad) * (originSpread * 0.7f + harmonic)).toFloat()
                    path.reset(); path.moveTo(startX, startY); path.quadTo(midX, midY, destX, destY)
                    strokeP.color = if (isHot && s % 4 == 0) Color.parseColor("#FBBF24") else Color.argb(alpha, Color.red(baseCol), Color.green(baseCol), Color.blue(baseCol))
                    strokeP.strokeWidth = if (isHot) 2.2f else 1.35f; c.drawPath(path, strokeP)
                    if (s % 3 == 0 && openAmount > 0.35f) {
                        val u = ((time * 0.38f + s * 0.09f) % 1f); val inv = 1f - u
                        fillP.color = if (isDarkMode) Color.WHITE else Color.parseColor("#F59E0B")
                        c.drawCircle(inv * inv * startX + 2f * inv * u * midX + u * u * destX, inv * inv * startY + 2f * inv * u * midY + u * u * destY, if (isHot) 3.4f else 2.3f, fillP)
                    }
                }
                val lensR = (if (isHot) 32f else 24f) * openAmount.coerceIn(0.3f, 1f)
                fillP.color = baseCol; c.drawCircle(destX, destY, lensR, fillP)
                textP.color = if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A"); textP.textSize = 31f * openAmount.coerceIn(0.5f, 1f)
                c.drawText(titles[rIdx], destX, destY + lensR + 36f, textP)
            }
        }
        val splitGap = brainR * 0.58f * openAmount
        drawHemisphere(c, cx - splitGap, cy, brainR, true); drawHemisphere(c, cx + splitGap, cy, brainR, false)
        fillP.color = Color.parseColor("#FBBF24")
        for (k in 0..7) { val a = time * 0.9f + k * 0.78f; c.drawCircle(cx + cos(a) * brainR * 0.45f, cy + sin(a * 1.3f) * brainR * 0.45f, 3.2f, fillP) }
        textP.color = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B"); textP.textSize = 32f
        c.drawText(if (openAmount < 0.3f) (if (isSwahili) "Vuta ubongo kufungua nyuzi 120" else "Pull the brain to unfurl 120 living strings") else (if (isSwahili) "Gusa mto mmoja wa nyuzi" else "Release on any braided river"), cx, cy + brainR + 105f, textP)
        time += if (isSpeaking) 0.14f else 0.045f; postInvalidateOnAnimation()
    }
}
