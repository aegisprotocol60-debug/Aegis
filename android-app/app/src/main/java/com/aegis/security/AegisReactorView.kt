package com.aegis.security
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class AegisReactorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private var angle = 0f
    private var pulse = 0f
    var isSpeaking = false
    var alertMode = false

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = minOf(cx, cy) * 0.90f

        val cPrimary = if (alertMode) Color.parseColor("#FF3B30") else Color.parseColor("#00F5D4")
        val cSecondary = if (alertMode) Color.parseColor("#FF9500") else Color.parseColor("#7B2CBF")
        val cAccent = if (alertMode) Color.parseColor("#FFD166") else Color.parseColor("#3A86FF")

        // Rich Nebula Radial Glow
        glowPaint.shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(
                Color.argb(75, Color.red(cPrimary), Color.green(cPrimary), Color.blue(cPrimary)),
                Color.argb(35, Color.red(cSecondary), Color.green(cSecondary), Color.blue(cSecondary)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, maxR, glowPaint)

        // Outer Aurora Arc
        ringPaint.color = cPrimary
        ringPaint.strokeWidth = 4.5f
        val r1 = maxR * 0.84f
        val oval1 = RectF(cx - r1, cy - r1, cx + r1, cy + r1)
        canvas.drawArc(oval1, angle, 115f, false, ringPaint)
        canvas.drawArc(oval1, angle + 180f, 115f, false, ringPaint)

        // Counter-Rotating Royal Violet-Blue Arc
        ringPaint.color = cAccent
        ringPaint.strokeWidth = 3.5f
        val r2 = maxR * 0.65f
        val oval2 = RectF(cx - r2, cy - r2, cx + r2, cy + r2)
        canvas.drawArc(oval2, -angle * 1.5f, 85f, false, ringPaint)
        canvas.drawArc(oval2, -angle * 1.5f + 120f, 85f, false, ringPaint)
        canvas.drawArc(oval2, -angle * 1.5f + 240f, 85f, false, ringPaint)

        // Orbiting Quantum Nodes
        glowPaint.shader = null
        glowPaint.color = Color.parseColor("#FFD166")
        val rad = Math.toRadians(angle.toDouble())
        canvas.drawCircle(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat(), 5f, glowPaint)
        canvas.drawCircle(cx - (r1 * cos(rad)).toFloat(), cy - (r1 * sin(rad)).toFloat(), 5f, glowPaint)

        // Reactive Harmonic Core
        val waveScale = 1f + 0.09f * sin(pulse)
        ringPaint.color = Color.WHITE
        ringPaint.strokeWidth = 3.5f
        canvas.drawCircle(cx, cy, maxR * 0.35f * waveScale, ringPaint)

        glowPaint.color = cPrimary
        canvas.drawCircle(cx, cy, maxR * 0.15f * waveScale, glowPaint)

        angle = (angle + if (isSpeaking) 2.6f else 0.85f) % 360f
        pulse += if (isSpeaking) 0.30f else 0.08f
        postInvalidateOnAnimation()
    }
}
