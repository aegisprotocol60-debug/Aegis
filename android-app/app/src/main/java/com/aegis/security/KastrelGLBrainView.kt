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
    var isSwahili = false
    var isSpeaking = false
    var alertMode = false
    var onPathwaySelected: ((Int) -> Unit)? = null

    private var rotY = 0.35f; private var rotX = 0.15f
    private var zoom = 1.0f; private var openFactor = 0f; private var targetOpen = 0f
    private var lastX = 0f; private var lastY = 0f; private var downX = 0f; private var downY = 0f
    private var hoveredIdx = -1
    private val labelPts = Array(4) { PointF() }
    private val glView = GLSurfaceView(context)
    private val hudOverlay: View

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            zoom = (zoom * d.scaleFactor).coerceIn(0.65f, 2.6f)
            return true
        }
    })

    init {
        glView.setEGLContextClientVersion(3)
        glView.setRenderer(BrainRenderer())
        addView(glView, LayoutParams(-1, -1))

        hudOverlay = object : View(context) {
            private val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
            private val pillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
            private val enNames = arrayOf("Chief of Staff", "Time & Safety", "Cyber Guardian", "Real-Time Research")
            private val swNames = arrayOf("Mkuu wa Kazi", "Muda & Usalama", "Mlinzi wa Mtandao", "Utafiti wa Moja kwa Moja")

            override fun onDraw(c: Canvas) {
                super.onDraw(c)
                openFactor += (targetOpen - openFactor) * 0.14f
                val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2f; val cy = h * 0.50f
                val spread = minOf(w, h) * 0.34f * openFactor * zoom.coerceAtMost(1.35f)
                val angles = doubleArrayOf(-135.0, -45.0, 135.0, 45.0)
                val names = if (isSwahili) swNames else enNames

                if (openFactor > 0.08f) {
                    for (i in 0..3) {
                        val rad = Math.toRadians(angles[i] + rotY * 18.0)
                        val px = cx + (spread * cos(rad)).toFloat()
                        val py = cy + (spread * sin(rad)).toFloat()
                        labelPts[i].set(px, py)
                        val hot = hoveredIdx == i
                        pillP.color = if (hot) Color.argb(230, 14, 165, 233) else Color.argb(175, 10, 18, 34)
                        strokeP.color = if (hot) Color.parseColor("#FBBF24") else Color.parseColor("#38BDF8")
                        val boxW = 195f * openFactor; val boxH = 44f * openFactor
                        c.drawRoundRect(px - boxW, py - boxH, px + boxW, py + boxH, 22f, 22f, pillP)
                        c.drawRoundRect(px - boxW, py - boxH, px + boxW, py + boxH, 22f, 22f, strokeP)
                        textP.color = Color.WHITE; textP.textSize = 28f * openFactor.coerceIn(0.5f, 1f)
                        c.drawText(names[i], px, py + 10f * openFactor, textP)
                    }
                }
                textP.color = Color.parseColor("#94A3B8"); textP.textSize = 29f
                val cue = if (openFactor < 0.3f) (if (isSwahili) "Gusa ubongo kufungua • Vuta vidole viwili kukuza" else "Tap brain to reveal core & 4 pathways • Pinch to zoom") else (if (isSwahili) "Chagua njia ya 3D kuingia" else "Tap any 3D pathway to open page")
                c.drawText(cue, cx, h * 0.88f, textP)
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
                if (openFactor > 0.4f) {
                    for (i in 0..3) if (hypot(e.x - labelPts[i].x, e.y - labelPts[i].y) < 160f) { hoveredIdx = i; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) {
                    rotY += (e.x - lastX) * 0.008f
                    rotX = (rotX + (e.y - lastY) * 0.006f).coerceIn(-1.1f, 1.1f)
                }
                lastX = e.x; lastY = e.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val moved = hypot(e.x - downX, e.y - downY)
                if (moved < 28f) {
                    if (openFactor > 0.45f) {
                        for (i in 0..3) {
                            if (hypot(e.x - labelPts[i].x, e.y - labelPts[i].y) < 180f) {
                                hoveredIdx = -1; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onPathwaySelected?.invoke(i); return true
                            }
                        }
                    }
                    targetOpen = if (targetOpen < 0.5f) 1f else 0f
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                }
                hoveredIdx = -1; return true
            }
        }
        return super.onTouchEvent(e)
    }

    private inner class BrainRenderer : GLSurfaceView.Renderer {
        private var prog = 0; private var mvpLoc = 0; private var colLoc = 0
        private lateinit var brainBuf: FloatBuffer; private var brainCount = 0
        private lateinit var coreBuf: FloatBuffer; private var coreCount = 0
        private lateinit var rayBuf: FloatBuffer
        private val projM = FloatArray(16); private val viewM = FloatArray(16); private val modelM = FloatArray(16); private val mvpM = FloatArray(16)
        private var pulse = 0f

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES30.glClearColor(0.015f, 0.024f, 0.055f, 1f)
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

            val vs = "uniform mat4 uMVP; attribute vec4 aPos; void main(){ gl_Position = uMVP * aPos; gl_PointSize = 3.0; }"
            val fs = "precision mediump float; uniform vec4 uCol; void main(){ gl_FragColor = uCol; }"
            val vSh = GLES30.glCreateShader(GLES30.GL_VERTEX_SHADER).also { GLES30.glShaderSource(it, vs); GLES30.glCompileShader(it) }
            val fSh = GLES30.glCreateShader(GLES30.GL_FRAGMENT_SHADER).also { GLES30.glShaderSource(it, fs); GLES30.glCompileShader(it) }
            prog = GLES30.glCreateProgram().also { GLES30.glAttachShader(it, vSh); GLES30.glAttachShader(it, fSh); GLES30.glLinkProgram(it) }
            mvpLoc = GLES30.glGetUniformLocation(prog, "uMVP"); colLoc = GLES30.glGetUniformLocation(prog, "uCol")

            // Build 3D Translucent Two-Hemisphere Brain Wireframe Lattice (See-Through Front & Back)
            val pts = ArrayList<Float>()
            for (hemi in intArrayOf(-1, 1)) {
                for (uStep in 0..24) {
                    val u = (uStep / 24.0) * Math.PI
                    for (vStep in 0..32) {
                        val v = (vStep / 32.0) * Math.PI * 2.0
                        val fold = 1.0 + 0.065 * sin(u * 9.0) * cos(v * 7.0)
                        val x = (hemi * (0.14 + 0.58 * sin(u) * abs(cos(v))) * fold).toFloat()
                        val y = (0.76 * cos(u) * fold).toFloat()
                        val z = (0.94 * sin(u) * sin(v) * fold).toFloat()
                        pts.add(x); pts.add(y); pts.add(z)
                    }
                }
            }
            brainCount = pts.size / 3
            brainBuf = ByteBuffer.allocateDirect(pts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(pts.toFloatArray()); position(0) }

            // Inner Central Energy Ball (Revealed on Brain Touch)
            val cPts = ArrayList<Float>()
            for (i in 0..14) {
                val u = (i / 14.0) * Math.PI
                for (j in 0..20) {
                    val v = (j / 20.0) * Math.PI * 2.0
                    cPts.add((0.26 * sin(u) * cos(v)).toFloat()); cPts.add((0.26 * cos(u)).toFloat()); cPts.add((0.26 * sin(u) * sin(v)).toFloat())
                }
            }
            coreCount = cPts.size / 3
            coreBuf = ByteBuffer.allocateDirect(cPts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(cPts.toFloatArray()); position(0) }

            // 4 Radiant 3D Pathway Lines Extending From Central Ball
            val rays = floatArrayOf(
                0f,0f,0f, -1.35f, 1.05f, 0.25f,
                0f,0f,0f,  1.35f, 1.05f,-0.25f,
                0f,0f,0f, -1.35f,-1.05f,-0.25f,
                0f,0f,0f,  1.35f,-1.05f, 0.25f
            )
            rayBuf = ByteBuffer.allocateDirect(rays.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(rays); position(0) }
        }

        override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
            GLES30.glViewport(0, 0, w, h)
            val ratio = w.toFloat() / h.coerceAtLeast(1)
            Matrix.frustumM(projM, 0, -ratio, ratio, -1f, 1f, 1.5f, 12f)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUseProgram(prog)
            pulse += if (isSpeaking) 0.12f else 0.035f
            rotY += 0.005f

            Matrix.setLookAtM(viewM, 0, 0f, 0f, 3.4f / zoom, 0f, 0f, 0f, 0f, 1f, 0f)
            Matrix.setIdentityM(modelM, 0)
            Matrix.rotateM(modelM, 0, Math.toDegrees(rotX.toDouble()).toFloat(), 1f, 0f, 0f)
            Matrix.rotateM(modelM, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
            val breath = 1f + 0.03f * sin(pulse)
            Matrix.scaleM(modelM, 0, breath, breath, breath)

            val tmp = FloatArray(16)
            Matrix.multiplyMM(tmp, 0, viewM, 0, modelM, 0)
            Matrix.multiplyMM(mvpM, 0, projM, 0, tmp, 0)
            GLES30.glUniformMatrix4fv(mvpLoc, 1, false, mvpM, 0)

            // 1. Translucent Glowing Holographic Brain (See-Through Front & Back)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, brainBuf)
            val alphaBrain = (0.34f - 0.16f * openFactor).coerceAtLeast(0.12f)
            if (alertMode) GLES30.glUniform4f(colLoc, 0.98f, 0.35f, 0.35f, alphaBrain)
            else GLES30.glUniform4f(colLoc, 0.45f, 0.85f, 1.0f, alphaBrain)
            GLES30.glDrawArrays(GLES30.GL_LINE_STRIP, 0, brainCount)

            // 2. Central Energy Ball + 4 Radiant 3D Lines (When Brain is Touched)
            if (openFactor > 0.05f) {
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, coreBuf)
                GLES30.glUniform4f(colLoc, 0.98f, 0.80f, 0.25f, 0.78f * openFactor)
                GLES30.glDrawArrays(GLES30.GL_LINE_LOOP, 0, coreCount)

                GLES30.glLineWidth(4.5f)
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 0, rayBuf)
                GLES30.glUniform4f(colLoc, 0.22f, 0.78f, 0.98f, 0.88f * openFactor)
                GLES30.glDrawArrays(GLES30.GL_LINES, 0, 8)
                GLES30.glLineWidth(1.5f)
            }
            GLES30.glDisableVertexAttribArray(0)
        }
    }
}
