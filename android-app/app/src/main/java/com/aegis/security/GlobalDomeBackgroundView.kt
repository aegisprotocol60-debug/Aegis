package com.aegis.security
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.*

class GlobalDomeBackgroundView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private var rot = 0f
    var isSpeaking = false
    var alertMode = false
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f; val cy = h * 0.45f
        val globeR = minOf(w, h) * 0.34f; val domeR = minOf(w, h) * 0.44f

        canvas.drawColor(Color.WHITE)

        val domeColor = if (alertMode) Color.parseColor("#EF4444") else Color.parseColor("#0284C7")
        fillPaint.shader = RadialGradient(cx, cy, domeR, intArrayOf(Color.argb(26, Color.red(domeColor), Color.green(domeColor), Color.blue(domeColor)), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, domeR, fillPaint)
        strokePaint.color = Color.argb(75, Color.red(domeColor), Color.green(domeColor), Color.blue(domeColor)); strokePaint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, domeR, strokePaint)

        fillPaint.shader = RadialGradient(cx - globeR * 0.25f, cy - globeR * 0.25f, globeR * 1.25f, intArrayOf(Color.parseColor("#38BDF8"), Color.parseColor("#0284C7"), Color.parseColor("#0369A1")), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, globeR, fillPaint); fillPaint.shader = null

        canvas.save()
        canvas.clipPath(Path().apply { addCircle(cx, cy, globeR, Path.Direction.CW) })
        fillPaint.color = Color.parseColor("#10B981")
        val shift = ((rot / 360f) * globeR * 2f) - globeR
        canvas.drawOval(RectF(cx - globeR * 0.35f + shift, cy - globeR * 0.45f, cx + globeR * 0.32f + shift, cy + globeR * 0.55f), fillPaint)
        canvas.drawOval(RectF(cx + globeR * 0.25f + shift, cy - globeR * 0.65f, cx + globeR * 0.85f + shift, cy - globeR * 0.05f), fillPaint)
        canvas.drawOval(RectF(cx - globeR * 1.35f + shift, cy - globeR * 0.50f, cx - globeR * 0.70f + shift, cy + globeR * 0.45f), fillPaint)

        strokePaint.color = Color.argb(215, 255, 255, 255); strokePaint.strokeWidth = 1.8f
        for (lat in listOf(-0.6f, -0.3f, 0f, 0.3f, 0.6f)) {
            val yOff = globeR * lat; val rx = globeR * sqrt(1f - lat * lat)
            canvas.drawOval(RectF(cx - rx, cy + yOff - rx * 0.22f, cx + rx, cy + yOff + rx * 0.22f), strokePaint)
        }
        fillPaint.color = Color.WHITE
        for (i in 0 until 6) {
            val rad = Math.toRadians(((rot + i * 30f) % 180f).toDouble())
            val rx = abs((globeR * cos(rad)).toFloat())
            canvas.drawOval(RectF(cx - rx, cy - globeR, cx + rx, cy + globeR), strokePaint)
            canvas.drawCircle(cx + (globeR * 0.82f * sin(rad)).toFloat(), cy + (globeR * 0.38f * cos(rad * 1.4)).toFloat(), if (isSpeaking) 5f else 3.6f, fillPaint)
        }
        canvas.restore()
        rot = (rot + if (isSpeaking) 0.85f else 0.25f) % 360f
        postInvalidateOnAnimation()
    }
}
