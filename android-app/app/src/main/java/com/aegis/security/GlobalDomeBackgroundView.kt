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
    private val netPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f; val cy = h * 0.44f
        val globeR = minOf(w, h) * 0.36f; val domeR = minOf(w, h) * 0.46f
        bgPaint.shader = RadialGradient(cx, cy, maxOf(w, h) * 0.75f, intArrayOf(Color.parseColor("#0A1628"), Color.parseColor("#050811")), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val primary = if (alertMode) Color.parseColor("#FF3B30") else Color.parseColor("#00F5D4")
        val domeCol = if (alertMode) Color.parseColor("#FF9500") else Color.parseColor("#38BDF8")

        bgPaint.shader = RadialGradient(cx, cy, domeR, intArrayOf(Color.argb(30, Color.red(domeCol), Color.green(domeCol), Color.blue(domeCol)), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, domeR, bgPaint)
        netPaint.color = Color.argb(95, Color.red(domeCol), Color.green(domeCol), Color.blue(domeCol)); netPaint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, domeR, netPaint)

        netPaint.color = Color.argb(65, Color.red(primary), Color.green(primary), Color.blue(primary)); netPaint.strokeWidth = 1.6f
        canvas.drawCircle(cx, cy, globeR, netPaint)
        for (lat in listOf(-0.65f, -0.32f, 0f, 0.32f, 0.65f)) {
            val yOff = globeR * lat; val rx = globeR * sqrt(1f - lat * lat)
            canvas.drawOval(RectF(cx - rx, cy + yOff - rx * 0.24f, cx + rx, cy + yOff + rx * 0.24f), netPaint)
        }
        nodePaint.color = Color.argb(170, Color.red(primary), Color.green(primary), Color.blue(primary))
        for (i in 0 until 6) {
            val rad = Math.toRadians(((rot + i * 30f) % 180f).toDouble())
            val rx = abs((globeR * cos(rad)).toFloat())
            canvas.drawOval(RectF(cx - rx, cy - globeR, cx + rx, cy + globeR), netPaint)
            canvas.drawCircle(cx + (globeR * 0.85f * sin(rad)).toFloat(), cy + (globeR * 0.35f * cos(rad * 1.5)).toFloat(), if (isSpeaking) 4.5f else 3.2f, nodePaint)
        }
        rot = (rot + if (isSpeaking) 0.75f else 0.22f) % 360f
        postInvalidateOnAnimation()
    }
}
