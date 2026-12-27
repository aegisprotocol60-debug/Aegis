package com.aegis.security
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.*
import kotlin.math.*

class KestrelFilamentView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var isDarkMode = false
    var isSwahili = false
    var isSpeaking = false
    var alertMode = false
    var onThreadSelected: ((Int) -> Unit)? = null

    private var pull = 0f
    private var target = 0f
    private var vel = 0f
    private var phase = 0f
    private var dragging = false
    private var hovered = -1

    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val spline = Path()
    private val pts = Array(4) { PointF() }

    private val enLabels = arrayOf("Live Shield & GPS", "Copilot & Research", "Timetable & Alarm", "Quantum Vault")
    private val swLabels = arrayOf("Ulinzi Hai & GPS", "Msaidizi & Utafiti", "Ratiba & Kengele", "Hazina ya Siri")
    private val palette = intArrayOf(Color.parseColor("#10B981"), Color.parseColor("#0284C7"), Color.parseColor("#F59E0B"), Color.parseColor("#8B5CF6"))

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val cx = width / 2f; val cy = height * 0.48f
        val rNorm = hypot(e.x - cx, e.y - cy)
        val maxR = minOf(width, height) * 0.34f

        when (e.action) {
            MotionEvent.ACTION_DOWN -> if (rNorm < maxR * 1.15f) {
                dragging = true; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); return true
            }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                target = (rNorm / maxR).coerceIn(0f, 1.15f)
                var best = -1; var minD = maxR * 0.42f
                if (pull > 0.45f) {
                    for (i in 0..3) {
                        val d = hypot(e.x - pts[i].x, e.y - pts[i].y)
                        if (d < minD) { minD = d; best = i }
                    }
                }
                if (best != hovered) { hovered = best; if (best != -1) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                dragging = false
                if (hovered != -1 && pull > 0.45f) {
                    val chosen = hovered; hovered = -1; target = 0f
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onThreadSelected?.invoke(chosen)
                } else target = if (target > 0.42f) 1f else 0f
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        vel = (vel + (target - pull) * 0.16f) * 0.76f
        pull = (pull + vel).coerceIn(0f, 1.2f)

        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f; val cy = h * 0.48f
        val baseR = minOf(w, h) * 0.16f
        val spreadR = minOf(w, h) * 0.33f * pull

        c.drawColor(if (isDarkMode) Color.parseColor("#080C14") else Color.parseColor("#FAFAFA"))
        val coreCol = if (alertMode) Color.parseColor("#EF4444") else Color.parseColor("#0284C7")
        val theta = doubleArrayOf(-135.0, -45.0, 135.0, 45.0)
        val labels = if (isSwahili) swLabels else enLabels

        if (pull > 0.04f) {
            for (i in 0..3) {
                val rad = Math.toRadians(theta[i])
                val nx = cx + (spreadR * cos(rad)).toFloat()
                val ny = cy + (spreadR * sin(rad)).toFloat()
                pts[i].set(nx, ny)

                val wave = sin(phase + i * 1.5f) * 18f * pull
                val qx = (cx + nx) / 2f - (sin(rad) * wave).toFloat()
                val qy = (cy + ny) / 2f + (cos(rad) * wave).toFloat()

                spline.reset(); spline.moveTo(cx, cy); spline.quadTo(qx, qy, nx, ny)
                strokeP.color = palette[i]; strokeP.strokeWidth = if (hovered == i) 6.5f else 3.8f
                c.drawPath(spline, strokeP)

                val nr = (if (hovered == i) 34f else 26f) * pull.coerceIn(0.3f, 1f)
                fillP.shader = null; fillP.color = palette[i]
                c.drawCircle(nx, ny, nr, fillP)

                textP.color = if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
                textP.textSize = 32f * pull.coerceIn(0.5f, 1f)
                c.drawText(labels[i], nx, ny + nr + 38f, textP)
            }
        }

        val rNow = baseR * (1f - 0.35f * pull.coerceIn(0f, 1f)) * (1f + 0.06f * sin(phase))
        fillP.shader = RadialGradient(cx - rNow * 0.25f, cy - rNow * 0.25f, rNow * 1.35f,
            intArrayOf(Color.parseColor("#7DD3FC"), coreCol, Color.parseColor("#10B981")), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rNow, fillP); fillP.shader = null

        textP.color = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
        textP.textSize = 33f
        val cue = if (pull < 0.3f) (if (isSwahili) "Vuta duara kufungua nyuzi 4" else "Pull sphere to divide into 4 threads") else (if (isSwahili) "Vuta uzi mmoja kufungua" else "Pull any thread to enter")
        c.drawText(cue, cx, cy + baseR + 95f, textP)

        phase += if (isSpeaking) 0.22f else 0.06f
        postInvalidateOnAnimation()
    }
}
