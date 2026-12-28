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

    private var openAmount = 0f; private var targetOpen = 0f; private var vel = 0f
    private var yaw = 0.25f; private var pitch = 0.12f; private var time = 0f
    private var dragging = false; private var lastX = 0f; private var lastY = 0f
    private var hoveredRiver = -1

    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val path = Path()
    private val riverPts = Array(4) { PointF() }
    private val tmp3D = FloatArray(3)

    private val enTitles = arrayOf("Live Shield & GPS", "Copilot & Research", "Timetable & Alarm", "Quantum Vault")
    private val swTitles = arrayOf("Ulinzi Hai & GPS", "Msaidizi & Utafiti", "Ratiba & Kengele", "Hazina ya Siri")
    private val palette = intArrayOf(Color.parseColor("#10B981"), Color.parseColor("#0284C7"), Color.parseColor("#F59E0B"), Color.parseColor("#8B5CF6"))

    private fun project3D(x: Float, y: Float, z: Float, cx: Float, cy: Float, focal: Float) {
        val cyw = cos(yaw); val syw = sin(yaw)
        val x1 = x * cyw - z * syw; val z1 = x * syw + z * cyw
        val cpx = cos(pitch); val spx = sin(pitch)
        val y2 = y * cpx - z1 * spx; val z2 = y * spx + z1 * cpx
        val scale = focal / (focal + z2).coerceAtLeast(120f)
        tmp3D[0] = cx + x1 * scale; tmp3D[1] = cy + y2 * scale; tmp3D[2] = scale
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val cx = width / 2f; val cy = height * 0.47f
        val dist = hypot(e.x - cx, e.y - cy)
        val maxR = minOf(width, height) * 0.35f
        when (e.action) {
            MotionEvent.ACTION_DOWN -> if (dist < maxR * 1.2f) {
                dragging = true; lastX = e.x; lastY = e.y
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); return true
            }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                yaw += (e.x - lastX) * 0.006f; pitch = (pitch + (e.y - lastY) * 0.004f).coerceIn(-0.6f, 0.6f)
                lastX = e.x; lastY = e.y
                targetOpen = (dist / maxR).coerceIn(0f, 1.15f)
                var best = -1; var minD = maxR * 0.42f
                if (openAmount > 0.42f) { for (i in 0..3) { val d = hypot(e.x - riverPts[i].x, e.y - riverPts[i].y); if (d < minD) { minD = d; best = i } } }
                if (best != hoveredRiver) { hoveredRiver = best; if (best != -1) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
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

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        vel = (vel + (targetOpen - openAmount) * 0.15f) * 0.77f
        openAmount = (openAmount + vel).coerceIn(0f, 1.18f)
        if (!dragging) yaw += 0.008f

        val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2f; val cy = h * 0.47f
        val focal = minOf(w, h) * 1.45f
        val brainR = minOf(w, h) * 0.18f * (1f + 0.04f * sin(time))
        val spreadR = minOf(w, h) * 0.34f * openAmount

        c.drawColor(if (isDarkMode) Color.parseColor("#05070D") else Color.parseColor("#FAF8F5"))
        val theta = doubleArrayOf(-135.0, -45.0, 135.0, 45.0)
        val titles = if (isSwahili) swTitles else enTitles

        // 1. 120 3D-Projected Fiber-Optic Neural Strings (Z-depth curved across 4 braided rivers)
        if (openAmount > 0.03f) {
            for (rIdx in 0..3) {
                val rad = Math.toRadians(theta[rIdx])
                val dx = (spreadR * cos(rad)).toFloat(); val dy = (spreadR * sin(rad)).toFloat()
                project3D(dx, dy, 0f, cx, cy, focal)
                val destX = tmp3D[0]; val destY = tmp3D[1]; val destScale = tmp3D[2]
                riverPts[rIdx].set(destX, destY)

                val isHot = hoveredRiver == rIdx; val col = palette[rIdx]
                val alpha = if (isHot) 240 else if (hoveredRiver != -1) 55 else 155

                for (s in 0 until 30) {
                    val tNorm = (s - 14.5f) / 14.5f
                    val phi = (s / 30.0) * Math.PI * 2.0
                    val ox = (-sin(rad) * tNorm * brainR * 0.65f).toFloat()
                    val oy = (cos(rad) * tNorm * brainR * 0.65f).toFloat()
                    val oz = (sin(phi) * brainR * 0.55f).toFloat()
                    project3D(ox, oy, oz, cx, cy, focal)
                    val sx = tmp3D[0]; val sy = tmp3D[1]; val sScale = tmp3D[2]

                    val wave = sin(time * 1.4f + s * 0.3f + rIdx) * 28f * openAmount
                    val mx = (sx + destX) * 0.5f - (sin(rad) * wave).toFloat()
                    val my = (sy + destY) * 0.5f + (cos(rad) * wave).toFloat()

                    path.reset(); path.moveTo(sx, sy); path.quadTo(mx, my, destX, destY)
                    strokeP.color = if (isHot && s % 4 == 0) Color.parseColor("#FBBF24") else Color.argb((alpha * sScale).toInt().coerceIn(30, 255), Color.red(col), Color.green(col), Color.blue(col))
                    strokeP.strokeWidth = (if (isHot) 2.3f else 1.4f) * sScale
                    c.drawPath(path, strokeP)

                    if (s % 3 == 0 && openAmount > 0.35f) {
                        val u = ((time * 0.38f + s * 0.09f) % 1f); val inv = 1f - u
                        fillP.color = if (isDarkMode) Color.WHITE else Color.parseColor("#F59E0B")
                        c.drawCircle(inv * inv * sx + 2f * inv * u * mx + u * u * destX, inv * inv * sy + 2f * inv * u * my + u * u * destY, (if (isHot) 3.4f else 2.3f) * destScale, fillP)
                    }
                }
                val lensR = (if (isHot) 32f else 24f) * openAmount.coerceIn(0.3f, 1f) * destScale
                fillP.color = col; c.drawCircle(destX, destY, lensR, fillP)
                textP.color = if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
                textP.textSize = 30f * openAmount.coerceIn(0.5f, 1f) * destScale
                c.drawText(titles[rIdx], destX, destY + lensR + 34f, textP)
            }
        }

        // 2. 3D Sculpted Cortical Brain Lobes & Golden Gyri Folds
        val split = brainR * 0.58f * openAmount
        for (hemi in intArrayOf(-1, 1)) {
            val hx = hemi * (brainR * 0.42f + split)
            project3D(hx, 0f, 0f, cx, cy, focal)
            val px = tmp3D[0]; val py = tmp3D[1]; val sc = tmp3D[2]
            val rx = brainR * 0.62f * sc; val ry = brainR * 0.92f * sc
            fillP.shader = RadialGradient(px - rx * 0.25f, py - ry * 0.25f, ry * 1.3f,
                intArrayOf(if (alertMode) Color.parseColor("#FCA5A5") else Color.parseColor("#E0F2FE"), if (alertMode) Color.parseColor("#EF4444") else Color.parseColor("#0284C7"), if (isDarkMode) Color.parseColor("#1E1B4B") else Color.parseColor("#0369A1")),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawOval(px - rx, py - ry, px + rx, py + ry, fillP); fillP.shader = null
            strokeP.color = Color.argb(190, 251, 191, 36); strokeP.strokeWidth = 2.2f * sc
            for (f in -2..2) {
                val fy = py + f * ry * 0.32f
                path.reset(); path.moveTo(px - rx * 0.65f, fy)
                path.cubicTo(px - rx * 0.2f, fy - ry * 0.14f, px + rx * 0.2f, fy + ry * 0.14f, px + rx * 0.65f, fy)
                c.drawPath(path, strokeP)
            }
        }

        textP.color = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B"); textP.textSize = 31f
        c.drawText(if (openAmount < 0.3f) (if (isSwahili) "Zungusha au vuta ubongo wa 3D kufungua nyuzi 120" else "Rotate or pull the 3D brain to unfurl 120 strings") else (if (isSwahili) "Gusa mto mmoja wa nyuzi" else "Release on any 3D braided river"), cx, cy + brainR + 105f, textP)
        time += if (isSpeaking) 0.14f else 0.045f; postInvalidateOnAnimation()
    }
}
