package com.example.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import com.example.core.OperatorSessionSnapshot
import com.example.core.OperatorState
import kotlin.math.abs

/**
 * Floating CRUST "SkyDive" Cloud Shape with BUILT-IN MICROPHONE.
 *
 * Stays floating visibly on top of any app or desktop:
 * - Pure white 8-lobe scalloped cloud shape (matching the user's reference image)
 * - Smoothly rounded black cursor pointer centered inside it
 * - Built-in circular microphone button badge nested cleanly on the lower rim
 * - Animated pulsing white acoustic halo rings when listening (driven by live mic amplitude)
 * - Compact floating pill directly underneath showing real-time transcription or live step caption
 * - Single tap: Toggle built-in mic (Start/Stop listening anytime!)
 * - Drag: Move anywhere on desktop
 * - Long-press: Expand full control deck (Pause / Stop / Open Chat)
 */
class CrustFloatingCloudView(
    context: Context,
    private val onTapMic: () -> Unit,
    private val onLongPressExpand: () -> Unit,
    private val onDragBy: (dx: Int, dy: Int) -> Unit
) : LinearLayout(context) {

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density
    private fun dpi(v: Int): Int = (v * density).toInt()

    private val cloudOrb: CloudMicOrbView
    private val transcriptPill: TextView

    private var initialRawX = 0f
    private var initialRawY = 0f
    private var isDragging = false
    private var longPressTriggered = false
    private val longPressRunnable = Runnable {
        if (!isDragging) {
            longPressTriggered = true
            onLongPressExpand()
        }
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL

        cloudOrb = CloudMicOrbView(context).apply {
            layoutParams = LayoutParams(dpi(98), dpi(98))
        }

        transcriptPill = TextView(context).apply {
            visibility = GONE
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dpi(236)
            gravity = Gravity.CENTER
            textSize = 11.5f
            setTextColor(Color.WHITE)
            setPadding(dpi(12), dpi(6), dpi(12), dpi(6))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dpi(4)
            }
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(99f)
                setColor(Color.argb(232, 10, 10, 14))
                setStroke(dpi(1), Color.argb(85, 255, 255, 255))
            }
            elevation = dp(10f)
        }

        cloudOrb.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialRawX = event.rawX
                    initialRawY = event.rawY
                    isDragging = false
                    longPressTriggered = false
                    postDelayed(longPressRunnable, 480L)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialRawX).toInt()
                    val dy = (event.rawY - initialRawY).toInt()
                    if (abs(dx) > dpi(5) || abs(dy) > dpi(5)) {
                        isDragging = true
                        removeCallbacks(longPressRunnable)
                        onDragBy(dx, dy)
                        initialRawX = event.rawX
                        initialRawY = event.rawY
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    removeCallbacks(longPressRunnable)
                    if (!isDragging && !longPressTriggered) {
                        onTapMic()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    removeCallbacks(longPressRunnable)
                    false
                }
                else -> false
            }
        }

        addView(cloudOrb)
        addView(transcriptPill)
    }

    fun render(snapshot: OperatorSessionSnapshot) {
        cloudOrb.updateState(
            isListening = snapshot.isMicActive || snapshot.state == OperatorState.LISTENING,
            amplitude = snapshot.audioAmplitude,
            state = snapshot.state
        )

        val pillText = when {
            snapshot.liveTranscript.isNotBlank() && (snapshot.isMicActive || snapshot.state == OperatorState.LISTENING) ->
                "\"${snapshot.liveTranscript}\""
            snapshot.partialIntentHint.isNotBlank() && snapshot.isMicActive ->
                snapshot.partialIntentHint
            snapshot.state == OperatorState.LISTENING -> "Listening... speak now"
            snapshot.state == OperatorState.UNDERSTANDING -> "Thinking..."
            snapshot.state == OperatorState.EXECUTING || snapshot.state == OperatorState.PREPARING ->
                if (snapshot.totalSteps > 0 && snapshot.currentStepIndex > 0) {
                    "${snapshot.currentStepIndex}/${snapshot.totalSteps} · ${snapshot.currentActionLabel}"
                } else snapshot.currentActionLabel
            snapshot.state == OperatorState.VERIFYING -> "Verifying..."
            snapshot.state == OperatorState.NEEDS_APPROVAL -> "Approval needed — hold cloud"
            snapshot.state == OperatorState.COMPLETED -> "Done ✓"
            snapshot.state == OperatorState.FAILED -> snapshot.currentActionLabel.take(40)
            else -> ""
        }

        if (pillText.isNotBlank()) {
            transcriptPill.visibility = VISIBLE
            transcriptPill.text = pillText
        } else {
            transcriptPill.visibility = GONE
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        cloudOrb.stopAnimation()
        super.onDetachedFromWindow()
    }
}

private class CloudMicOrbView(context: Context) : View(context) {
    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private var listening = false
    private var amplitude = 0f
    private var state = OperatorState.READY
    private var pulsePhase = 0f

    private var pulseAnimator: ValueAnimator? = null

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val cloudRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(1.8f)
    }
    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val micBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val micBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(1.4f)
    }
    private val micIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        strokeCap = Paint.Cap.ROUND
    }
    private val micArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
        strokeCap = Paint.Cap.ROUND
    }

    init {
        startAnimation()
    }

    fun startAnimation() {
        if (pulseAnimator?.isRunning == true) return
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                pulsePhase = it.animatedValue as Float
                if (listening || state == OperatorState.EXECUTING || state == OperatorState.UNDERSTANDING) {
                    invalidate()
                }
            }
            start()
        }
    }

    fun stopAnimation() {
        pulseAnimator?.cancel()
        pulseAnimator = null
    }

    fun updateState(isListening: Boolean, amplitude: Float, state: OperatorState) {
        this.listening = isListening
        this.amplitude = amplitude
        this.state = state
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width * 0.5f
        val cy = height * 0.44f
        val baseR = minOf(width, height) * 0.31f
        val breath = if (listening) 1f + amplitude * 0.12f else 1f
        val cloudR = baseR * breath

        // 1. Acoustic pulsing rings when listening or executing
        if (listening || state == OperatorState.EXECUTING || state == OperatorState.UNDERSTANDING) {
            val r1 = cloudR + pulsePhase * dp(18f)
            haloPaint.alpha = ((1f - pulsePhase) * 200).toInt()
            haloPaint.strokeWidth = dp(2.0f)
            canvas.drawCircle(cx, cy, r1, haloPaint)

            val p2 = (pulsePhase + 0.5f) % 1f
            val r2 = cloudR + p2 * dp(18f)
            haloPaint.alpha = ((1f - p2) * 145).toInt()
            haloPaint.strokeWidth = dp(1.3f)
            canvas.drawCircle(cx, cy, r2, haloPaint)
        }

        // 2. Soft grounding shadow
        canvas.drawPath(
            CrustCloudGeometry.buildCloudPath(cx, cy + dp(3f), cloudR * 1.02f),
            shadowPaint
        )

        // 3. White 8-lobe scalloped cloud shape
        val cloudPath = CrustCloudGeometry.buildCloudPath(cx, cy, cloudR)
        cloudPaint.shader = RadialGradient(
            cx - cloudR * 0.15f,
            cy - cloudR * 0.18f,
            cloudR * 1.15f,
            intArrayOf(
                Color.WHITE,
                Color.rgb(244, 244, 248),
                Color.rgb(226, 226, 232),
                Color.WHITE
            ),
            floatArrayOf(0f, 0.58f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(cloudPath, cloudPaint)
        canvas.drawPath(cloudPath, cloudRimPaint)

        // 4. Rounded solid black cursor pointer centered inside the white cloud
        val cs = cloudR * 0.54f
        val cursorPath = CrustCloudGeometry.buildRoundedCursorPath(cx, cy - dp(1f), cs)
        cursorPaint.shader = LinearGradient(
            cx - cs * 0.5f, cy - cs * 0.6f,
            cx + cs * 0.5f, cy + cs * 0.6f,
            Color.rgb(34, 34, 38),
            Color.rgb(5, 5, 7),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(cursorPath, cursorPaint)

        // 5. Built-in Microphone Badge docked seamlessly at the bottom center of the cloud
        val micCx = cx
        val micCy = cy + cloudR * 0.86f
        val micR = dp(12.5f)
        micBgPaint.color = when {
            listening -> Color.rgb(50, 215, 75)
            state == OperatorState.NEEDS_APPROVAL -> Color.rgb(255, 214, 10)
            state == OperatorState.FAILED -> Color.rgb(255, 69, 58)
            else -> Color.rgb(12, 12, 16)
        }
        canvas.drawCircle(micCx, micCy, micR, micBgPaint)
        canvas.drawCircle(micCx, micCy, micR, micBorderPaint)

        // Crisp drawn microphone glyph inside built-in mic badge
        val iconColor = if (listening || state == OperatorState.NEEDS_APPROVAL) Color.BLACK else Color.WHITE
        micIconPaint.color = iconColor
        micArcPaint.color = iconColor
        val capsuleRect = RectF(micCx - dp(2.4f), micCy - dp(5.5f), micCx + dp(2.4f), micCy + dp(1.2f))
        canvas.drawRoundRect(capsuleRect, dp(2.4f), dp(2.4f), micIconPaint)
        val arcRect = RectF(micCx - dp(4.8f), micCy - dp(3.0f), micCx + dp(4.8f), micCy + dp(3.2f))
        canvas.drawArc(arcRect, 0f, 180f, false, micArcPaint)
        canvas.drawLine(micCx, micCy + dp(3.2f), micCx, micCy + dp(5.8f), micArcPaint)
        canvas.drawLine(micCx - dp(2.8f), micCy + dp(5.8f), micCx + dp(2.8f), micCy + dp(5.8f), micArcPaint)
    }
}
