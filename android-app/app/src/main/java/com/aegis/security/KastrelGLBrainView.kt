package com.aegis.security
import android.content.Context
import android.graphics.*
import android.opengl.*
import android.opengl.Matrix
import android.util.AttributeSet
import android.view.*
import android.widget.FrameLayout
import java.nio.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

class KastrelGLBrainView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    var isSwahili = false; var isSpeaking = false; var alertMode = false
    var onPathwaySelected: ((Int) -> Unit)? = null
    private var rotY = 0.32f; private var rotX = 0.14f; private var zoom = 1.0f
    private var openFactor = 0f; private var targetOpen = 0f; private var morphProgress = 0f
    private var lastX = 0f; private var lastY = 0f; private var downX = 0f; private var downY = 0f
    private var hoveredIdx = -1; private var wavePhase = 0f
    private val labelPts = Array(4) { PointF() }
    private val glView = GLSurfaceView(context)
    private val hudOverlay: View

    fun triggerDissolveIn() { morphProgress = 0f; targetOpen = 0f; openFactor = 0f }

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean { zoom = (zoom * d.scaleFactor).coerceIn(0.6f, 2.8f); return true }
    })

    init {
        glView.setEGLContextClientVersion(3)
        glView.setRenderer(BrainRenderer())
        addView(glView, LayoutParams(-1, -1))

        hudOverlay = object : View(context) {
            private val cleanFont = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            private val boldFont = Typeface.create("sans-serif-black", Typeface.BOLD)
            private val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = cleanFont }
            private val tendrilP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
            private val glowP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            private val pillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
            private val tendrilPath = Path()
            private val enNames = arrayOf("CHIEF OF STAFF", "TIME & SAFETY", "CYBER GUARDIAN", "LIVE RESEARCH")
            private val swNames = arrayOf("MKUU WA KAZI", "MUDA & USALAMA", "MLINZI WA MTANDAO", "UTAFITI WA MOJA")

            override fun onDraw(c: Canvas) {
                super.onDraw(c)
                if (morphProgress < 1f) morphProgress = (morphProgress + 0.014f).coerceAtMost(1f)
                openFactor += (targetOpen - openFactor) * 0.14f
                wavePhase += if (isSpeaking) 0.12f else 0.045f
                val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2f; val cy = h * 0.50f

                if (morphProgress < 0.55f) {
                    val alpha = ((1f - morphProgress / 0.55f) * 255).toInt().coerceIn(0, 255)
                    textP.typeface = boldFont; textP.letterSpacing = 0.28f; textP.textSize = 68f
                    textP.color = Color.argb(alpha, 254, 240, 138)
                    c.drawText("KASTREL", cx, cy, textP)
                    textP.typeface = cleanFont; textP.letterSpacing = 0.06f
                }

                val spread = minOf(w, h) * 0.34f * openFactor * zoom.coerceAtMost(1.35f)
                val angles = doubleArrayOf(-135.0, -45.0, 135.0, 45.0)
                val names = if (isSwahili) swNames else enNames

                if (openFactor > 0.06f) {
                    for (i in 0..3) {
                        val rad = Math.toRadians(angles[i] + rotY * 18.0)
                        val px = cx + (spread * cos(rad)).toFloat(); val py = cy + (spread * sin(rad)).toFloat()
                        labelPts[i].set(px, py)
                        val hot = hoveredIdx == i

                        for (strand in -3..3) {
                            val offset = strand * 11f * openFactor
                            val ripple = sin(wavePhase + strand * 0.7f + i) * 34f * openFactor
                            val c1x = cx + (spread * 0.35f * cos(rad)).toFloat() - (sin(rad) * (offset + ripple)).toFloat()
                            val c1y = cy + (spread * 0.35f * sin(rad)).toFloat() + (cos(rad) * (offset + ripple)).toFloat()
                            val c2x = cx + (spread * 0.70f * cos(rad)).toFloat() + (sin(rad) * (offset - ripple * 0.8f)).toFloat()
                            val c2y = cy + (spread * 0.70f * sin(rad)).toFloat() - (cos(rad) * (offset - ripple * 0.8f)).toFloat()

                            tendrilPath.reset(); tendrilPath.moveTo(cx, cy); tendrilPath.cubicTo(c1x, c1y, c2x, c2y, px, py)
                            tendrilP.color = if (hot && strand == 0) Color.parseColor("#FEF08A") else Color.argb(((if (hot) 215 else 120) * openFactor).toInt().coerceIn(20, 255), 245, 158, 11)
                            tendrilP.strokeWidth = if (strand == 0) 3.2f else 1.5f
                            c.drawPath(tendrilPath, tendrilP)

                            if (strand % 2 == 0 && openFactor > 0.35f) {
                                val u = ((wavePhase * 0.25f + (strand + 4) * 0.14f) % 1f); val inv = 1f - u
                                val bx = inv*inv*inv*cx + 3f*inv*inv*u*c1x + 3f*inv*u*u*c2x + u*u*u*px
                                val by = inv*inv*inv*cy + 3f*inv*inv*u*c1y + 3f*inv*u*u*c2y + u*u*u*py
                                glowP.color = Color.parseColor("#FEF08A")
                                c.drawCircle(bx, by, if (hot) 3.8f else 2.5f, glowP)
                            }
                        }

                        pillP.color = if (hot) Color.argb(235, 217, 119, 6) else Color.argb(215, 14, 12, 16)
                        strokeP.color = if (hot) Color.parseColor("#FEF08A") else Color.parseColor("#F59E0B")
                        val boxW = 200f * openFactor; val boxH = 42f * openFactor
                        c.drawRoundRect(px - boxW, py - boxH, px + boxW, py + boxH, 18f, 18f, pillP)
                        c.drawRoundRect(px - boxW, py - boxH, px + boxW, py + boxH, 18f, 18f, strokeP)
                        textP.color = Color.parseColor("#FFFBEB"); textP.textSize = 24f * openFactor.coerceIn(0.5f, 1f)
                        c.drawText(names[i], px, py + 8f * openFactor, textP)
                    }
                }
                if (morphProgress > 0.45f) {
                    textP.color = Color.parseColor("#A8A29E"); textP.textSize = 26f
                    val cue = if (openFactor < 0.3f) (if (isSwahili) "Gusa ubongo kufungua nyuzi za dhahabu • Vuta kukuza" else "Tap cortex to unfurl flowing neural tendrils • Pinch to zoom") else (if (isSwahili) "Chagua dashibodi" else "Select a personal dashboard")
                    c.drawText(cue, cx, h * 0.89f, textP)
                }
                postInvalidateOnAnimation()
            }
        }
        addView(hudOverlay, LayoutParams(-1, -1))
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.x; lastY = e.y; downX = e.x; downY = e.y
                if (openFactor > 0.4f) for (i in 0..3) if (hypot(e.x - labelPts[i].x, e.y - labelPts[i].y) < 170f) { hoveredIdx = i; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) { rotY += (e.x - lastX) * 0.008f; rotX = (rotX + (e.y - lastY) * 0.006f).coerceIn(-1.1f, 1.1f) }
                lastX = e.x; lastY = e.y; return true
            }
            MotionEvent.ACTION_UP -> {
                if (hypot(e.x - downX, e.y - downY) < 28f) {
                    if (openFactor > 0.45f) for (i in 0..3) if (hypot(e.x - labelPts[i].x, e.y - labelPts[i].y) < 185f) { hoveredIdx = -1; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onPathwaySelected?.invoke(i); return true }
                    targetOpen = if (targetOpen < 0.5f) 1f else 0f; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
                hoveredIdx = -1; return true
            }
        }
        return super.onTouchEvent(e)
    }

    private inner class BrainRenderer : GLSurfaceView.Renderer {
        private var prog = 0; private var mvpLoc = 0; private var colLoc = 0
        private lateinit var brainBuf: FloatBuffer; private var brainVerts = 0
        private lateinit var coreBuf: FloatBuffer; private var coreVerts = 0
        private val projM = FloatArray(16); private val viewM = FloatArray(16); private val modelM = FloatArray(16); private val mvpM = FloatArray(16)
        private var pulse = 0f

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES30.glClearColor(0.020f, 0.018f, 0.024f, 1f)
            GLES30.glEnable(GLES30.GL_BLEND); GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
            val vs = "uniform mat4 uMVP; attribute vec4 aPos; varying float vDepth; void main(){ gl_Position = uMVP * aPos; vDepth = clamp(1.35 - gl_Position.z * 0.35, 0.25, 1.4); gl_PointSize = 2.8 * vDepth; }"
            val fs = "precision mediump float; uniform vec4 uCol; varying float vDepth; void main(){ gl_FragColor = vec4(uCol.rgb * vDepth, uCol.a * vDepth); }"
            val vSh = GLES30.glCreateShader(GLES30.GL_VERTEX_SHADER).also { GLES30.glShaderSource(it, vs); GLES30.glCompileShader(it) }

val fSh = GLES30.glCreateShader(GLES30.GL_FRAGMENT_SHADER).also { GLES30.glShaderSource(it, fs); GLES30.glCompileShader(it) }
prog = GLES30.glCreateProgram().also { GLES30.glAttachShader(it, vSh); GLES30.glAttachShader(it, fSh); GLES30.glLinkProgram(it) }
mvpLoc = GLES30.glGetUniformLocation(prog, "uMVP"); colLoc = GLES30.glGetUniformLocation(prog, "uCol")
val pts = ArrayList<Float>()
for (hemi in intArrayOf(-1, 1)) {
for (uStep in 0..42) {
val u = (uStep / 42.0) * Math.PI
for (vStep in 0..34) {
val v = (vStep / 34.0) * Math.PI * 2.0
val fold = 1.0 + 0.08 * sin(u * 11.0) * cos(v * 9.0) + 0.035 * cos(u * 17.0)
pts.add((hemi * (0.12 + 0.58 * sin(u) * abs(cos(v))) * fold).toFloat()); pts.add((0.76 * cos(u) * fold).toFloat()); pts.add((0.95 * sin(u) * sin(v) * fold).toFloat())
}
}
}
brainVerts = pts.size / 3
brainBuf = ByteBuffer.allocateDirect(pts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(pts.toFloatArray()); position(0) }
val cPts = ArrayList<Float>()
for (i in 0..16) { val u = (i / 16.0) * Math.PI; for (j in 0..22) { val v = (j / 22.0) * Math.PI * 2.0; cPts.add((0.25 * sin(u) * cos(v)).toFloat()); cPts.add((0.25 * cos(u)).toFloat()); cPts.add((0.25 * sin(u) * sin(v)).toFloat()) } }
coreVerts = cPts.size / 3
coreBuf = ByteBuffer.allocateDirect(cPts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cPts.toFloatArray()); position(0) }
}
override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) { GLES30.glViewport(0, 0, w, h); val r = w.toFloat() / h.coerceAtLeast(1); Matrix.frustumM(projM, 0, -r, r, -1f, 1f, 1.5f, 12f) }
override fun onDrawFrame(gl: GL10?) {
GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT); GLES30.glUseProgram(prog)
pulse += if (isSpeaking) 0.12f else 0.035f; rotY += 0.005f
Matrix.setLookAtM(viewM, 0, 0f, 0f, 3.4f / zoom, 0f, 0f, 0f, 0f, 1f, 0f)
Matrix.setIdentityM(modelM, 0)
Matrix.rotateM(modelM, 0, Math.toDegrees(rotX.toDouble()).toFloat(), 1f, 0f, 0f)
Matrix.rotateM(modelM, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
val mScale = (0.35f + 0.65f * morphProgress) * (1f + 0.025f * sin(pulse))
Matrix.scaleM(modelM, 0, mScale, mScale, mScale)
val tmp = FloatArray(16); Matrix.multiplyMM(tmp, 0, viewM, 0, modelM, 0); Matrix.multiplyMM(mvpM, 0, projM, 0, tmp, 0)
GLES30.glUniformMatrix4fv(mvpLoc, 1, false, mvpM, 0)
GLES30.glEnableVertexAttribArray(0)
GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, brainBuf)
val bAlpha = ((0.30f - 0.14f * openFactor) * morphProgress).coerceAtLeast(0.06f)
if (alertMode) GLES30.glUniform4f(colLoc, 0.98f, 0.35f, 0.35f, bAlpha) else GLES30.glUniform4f(colLoc, 0.98f, 0.80f, 0.34f, bAlpha)
GLES30.glDrawArrays(if (morphProgress < 0.65f) GLES30.GL_POINTS else GLES30.GL_LINE_STRIP, 0, brainVerts)
if (openFactor > 0.05f) {
GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, coreBuf)
GLES30.glUniform4f(colLoc, 1.0f, 0.90f, 0.45f, 0.88f * openFactor)
GLES30.glDrawArrays(GLES30.GL_LINE_LOOP, 0, coreVerts)
}
GLES30.glDisableVertexAttribArray(0)
}
}
}
