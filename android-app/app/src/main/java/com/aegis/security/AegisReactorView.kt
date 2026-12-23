package com.aegis.security
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

class AegisReactorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private var angle = 0f
    private var pulse = 0f
    var isSpeaking = false
    var alertMode = false // false = calm cyan/emerald, true = crimson alert

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = minOf(cx, cy) * 0.88f

        val primaryColor = if (alertMode) Color.parseColor("#EF4444") else Color.parseColor("#38BDF8")
        val secondaryColor = if (alertMode) Color.parseColor("#F97316") else Color.parseColor("#10B981")

        // Soft radial ambient glow
        glowPaint.shader = RadialGradient(
            cx, cy, maxR,
            intArrayOf(Color.argb(55, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, maxR, glowPaint)

        // Outer rotating segmented arc (J.A.R.V.I.S. HUD style)
        ringPaint.color = primaryColor
        ringPaint.strokeWidth = 4f
        val oval1 = RectF(cx - maxR * 0.85f, cy - maxR * 0.85f, cx + maxR * 0.85f, cy + maxR * 0.85f)
        canvas.drawArc(oval1, angle, 110f, false, ringPaint)
        canvas.drawArc(oval1, angle + 180f, 110f, false, ringPaint)

        // Counter-rotating inner precision ring
        ringPaint.color = secondaryColor
        ringPaint.strokeWidth = 3f
        val oval2 = RectF(cx - maxR * 0.64f, cy - maxR * 0.64f, cx + maxR * 0.64f, cy + maxR * 0.64f)
        canvas.drawArc(oval2, -angle * 1.4f, 80f, false, ringPaint)
        canvas.drawArc(oval2, -angle * 1.4f + 120f, 80f, false, ringPaint)
        canvas.drawArc(oval2, -angle * 1.4f + 240f, 80f, false, ringPaint)

        // Reactive voice core wave circle
        val waveScale = 1f + 0.08f * sin(pulse)
        ringPaint.color = Color.WHITE
        ringPaint.strokeWidth = 3.5f
        canvas.drawCircle(cx, cy, maxR * 0.36f * waveScale, ringPaint)

        // Center glowing core dot
        glowPaint.shader = null
        glowPaint.color = primaryColor
        canvas.drawCircle(cx, cy, maxR * 0.14f * waveScale, glowPaint)

        angle = (angle + if (isSpeaking) 2.2f else 0.7f) % 360f
        pulse += if (isSpeaking) 0.28f else 0.07f
        postInvalidateOnAnimation()
    }
}
