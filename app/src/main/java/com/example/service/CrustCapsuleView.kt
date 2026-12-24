package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.example.core.InputMode
import com.example.core.OperatorSessionSnapshot
import com.example.core.OperatorState
import kotlin.math.abs

/**
 * Custom chamfered octagonal "CRUST Shell" drawable background giving the floating
 * capsule and expanded panel an unmistakable precision-machined silhouette.
 */
private class CrustShellDrawable(
    private val cornerCutPx: Float,
    private val fillTopColor: Int,
    private val fillBottomColor: Int,
    private val borderColor: Int,
    private val borderWidthPx: Float
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidthPx
        color = borderColor
    }
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val inset = borderWidthPx * 0.5f
        val l = b.left + inset
        val t = b.top + inset
        val r = b.right - inset
        val bt = b.bottom - inset
        val c = cornerCutPx.coerceAtMost((bt - t) * 0.42f)

        path.reset()
        path.moveTo(l + c, t)
        path.lineTo(r - c, t)
        path.lineTo(r, t + c)
        path.lineTo(r, bt - c)
        path.lineTo(r - c, bt)
        path.lineTo(l + c, bt)
        path.lineTo(l, bt - c)
        path.lineTo(l, t + c)
        path.close()

        fillPaint.shader = LinearGradient(
            0f, t, 0f, bt,
            fillTopColor, fillBottomColor,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Miniature bespoke CRUST Shell emblem badge (faceted octagon + pulsing white inner core).
 */
private class CrustMiniShellEmblem(context: Context) : View(context) {
    private var dotColor: Int = Color.rgb(50, 215, 75)
    private val density = context.resources.displayMetrics.density
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(8, 8, 10)
        style = Paint.Style.FILL
    }
    private val statusDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dotColor
        style = Paint.Style.FILL
    }

    fun setAccentColor(color: Int) {
        dotColor = color
        statusDotPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.46f

        val cloudPath = CrustCloudGeometry.buildCloudPath(cx, cy, r)
        canvas.drawPath(cloudPath, cloudPaint)

        val cursorPath = CrustCloudGeometry.buildRoundedCursorPath(cx, cy, r * 0.56f)
        canvas.drawPath(cursorPath, cursorPaint)

        // Tiny status indicator dot tucked cleanly on bottom-right lobe
        canvas.drawCircle(cx + r * 0.72f, cy + r * 0.68f, 2.7f * density, statusDotPaint)
    }
}

/**
 * Signature chamfered floating CRUST Shell capsule + real-time desktop progress ticker
 * + expanded operator control deck.
 */
class CrustCapsuleView(
    context: Context,
    private val onToggleExpand: () -> Unit,
    private val onDragBy: (dx: Int, dy: Int) -> Unit,
    private val onToggleVoice: () -> Unit,
    private val onPauseToggle: () -> Unit,
    private val onStopNow: () -> Unit,
    private val onExpandConversation: () -> Unit,
    private val onSwitchInputMode: () -> Unit,
    private val onApprovePending: (String) -> Unit,
    private val onRejectPending: (String) -> Unit
) : LinearLayout(context) {

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()
    private fun dpf(v: Float): Float = v * density

    private val collapsedRow: LinearLayout
    private val expandedCard: LinearLayout

    private val shellEmblem: CrustMiniShellEmblem
    private val capsuleTitle: TextView
    private val capsuleSub: TextView
    private val capsuleStepBadge: TextView

    private val panelStateBadge: TextView
    private val panelProgressTrack: View
    private val panelProgressFill: View
    private val panelTranscript: TextView
    private val panelTaskTitle: TextView
    private val panelActionText: TextView
    private val approvalRow: LinearLayout
    private val pauseButton: TextView
    private val modeButton: TextView
    private val micButton: TextView

    private var currentSnapshot: OperatorSessionSnapshot = OperatorSessionSnapshot()
    private var initialRawX = 0f
    private var initialRawY = 0f
    private var isDragging = false

    init {
        orientation = VERTICAL

        // Collapsed signature faceted CRUST Shell capsule
        collapsedRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(7), dp(12), dp(7))
            background = CrustShellDrawable(
                cornerCutPx = dpf(11f),
                fillTopColor = Color.rgb(20, 20, 26),
                fillBottomColor = Color.rgb(5, 5, 7),
                borderColor = Color.argb(115, 255, 255, 255),
                borderWidthPx = dpf(1.1f)
            )
            elevation = dp(14).toFloat()
        }

        shellEmblem = CrustMiniShellEmblem(context).apply {
            layoutParams = LayoutParams(dp(20), dp(20)).apply {
                marginEnd = dp(8)
            }
        }

        capsuleTitle = TextView(context).apply {
            text = "CRUST"
            setTextColor(Color.WHITE)
            textSize = 11.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.12f
        }

        capsuleSub = TextView(context).apply {
            text = "  · Ready"
            setTextColor(Color.argb(215, 255, 255, 255))
            textSize = 10.5f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        capsuleStepBadge = TextView(context).apply {
            visibility = GONE
            setTextColor(Color.BLACK)
            textSize = 9.5f
            typeface = Typeface.create("monospace", Typeface.BOLD)
            setPadding(dp(6), dp(2), dp(6), dp(2))
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(7)
            }
            background = CrustShellDrawable(
                cornerCutPx = dpf(4f),
                fillTopColor = Color.WHITE,
                fillBottomColor = Color.rgb(228, 228, 232),
                borderColor = Color.TRANSPARENT,
                borderWidthPx = 0f
            )
        }

        collapsedRow.addView(shellEmblem)
        collapsedRow.addView(capsuleTitle)
        collapsedRow.addView(capsuleSub)
        collapsedRow.addView(capsuleStepBadge)

        collapsedRow.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialRawX = event.rawX
                    initialRawY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialRawX).toInt()
                    val dy = (event.rawY - initialRawY).toInt()
                    if (abs(dx) > dp(4) || abs(dy) > dp(4)) {
                        isDragging = true
                        onDragBy(dx, dy)
                        initialRawX = event.rawX
                        initialRawY = event.rawY
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        onToggleExpand()
                    }
                    true
                }
                else -> false
            }
        }

        // Expanded chamfered CRUST Control Deck
        expandedCard = LinearLayout(context).apply {
            orientation = VERTICAL
            visibility = GONE
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LayoutParams(dp(302), LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
            background = CrustShellDrawable(
                cornerCutPx = dpf(16f),
                fillTopColor = Color.argb(248, 18, 18, 23),
                fillBottomColor = Color.argb(250, 6, 6, 8),
                borderColor = Color.argb(100, 255, 255, 255),
                borderWidthPx = dpf(1.1f)
            )
            elevation = dp(18).toFloat()
        }

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val headerBrand = TextView(context).apply {
            text = "CRUST SHELL · LIVE"
            setTextColor(Color.WHITE)
            textSize = 10.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.10f
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        panelStateBadge = TextView(context).apply {
            text = "READY"
            setTextColor(Color.rgb(50, 215, 75))
            textSize = 9.5f
            typeface = Typeface.create("monospace", Typeface.BOLD)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(Color.argb(38, 255, 255, 255))
            }
        }

        val collapseBtn = TextView(context).apply {
            text = "  ×"
            setTextColor(Color.argb(220, 255, 255, 255))
            textSize = 16f
            setPadding(dp(8), dp(2), dp(4), dp(2))
            setOnClickListener { onToggleExpand() }
        }

        header.addView(headerBrand)
        header.addView(panelStateBadge)
        header.addView(collapseBtn)

        // Thin precision step progress rail
        val progressContainer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(3)).apply {
                topMargin = dp(8)
            }
            background = GradientDrawable().apply {
                cornerRadius = dp(4).toFloat()
                setColor(Color.argb(40, 255, 255, 255))
            }
        }
        panelProgressFill = View(context).apply {
            layoutParams = LayoutParams(0, dp(3), 0f)
            background = GradientDrawable().apply {
                cornerRadius = dp(4).toFloat()
                setColor(Color.WHITE)
            }
        }
        panelProgressTrack = View(context).apply {
            layoutParams = LayoutParams(0, dp(3), 1f)
        }
        progressContainer.addView(panelProgressFill)
        progressContainer.addView(panelProgressTrack)

        panelTranscript = TextView(context).apply {
            text = "Tap Speak or open CRUST to assign a desktop task."
            setTextColor(Color.WHITE)
            textSize = 12.5f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        }

        panelTaskTitle = TextView(context).apply {
            text = ""
            setTextColor(Color.argb(230, 255, 255, 255))
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }

        panelActionText = TextView(context).apply {
            text = "Standing by"
            setTextColor(Color.argb(170, 255, 255, 255))
            textSize = 11f
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        approvalRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            visibility = GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        }
        val approveBtn = createActionChip("Approve", isPrimary = true) {
            currentSnapshot.pendingApprovalPlan?.id?.let { onApprovePending(it) }
        }
        val rejectBtn = createActionChip("Deny", isPrimary = false) {
            currentSnapshot.pendingApprovalPlan?.id?.let { onRejectPending(it) }
        }
        approvalRow.addView(approveBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        approvalRow.addView(rejectBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val controlsRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10)
            }
        }

        micButton = createActionChip("Speak", isPrimary = true) { onToggleVoice() }
        pauseButton = createActionChip("Pause", isPrimary = false) { onPauseToggle() }
        val stopButton = createActionChip("Stop", isPrimary = false) { onStopNow() }.apply {
            setTextColor(Color.rgb(255, 110, 110))
        }

        controlsRow.addView(micButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        controlsRow.addView(pauseButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        controlsRow.addView(stopButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val secondaryRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
        }

        modeButton = createActionChip("Mode: Voice", isPrimary = false) { onSwitchInputMode() }
        val openAppBtn = createActionChip("Open Chat", isPrimary = false) { onExpandConversation() }

        secondaryRow.addView(modeButton, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        secondaryRow.addView(openAppBtn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        expandedCard.addView(header)
        expandedCard.addView(progressContainer)
        expandedCard.addView(panelTranscript)
        expandedCard.addView(panelTaskTitle)
        expandedCard.addView(panelActionText)
        expandedCard.addView(approvalRow)
        expandedCard.addView(controlsRow)
        expandedCard.addView(secondaryRow)

        addView(collapsedRow, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(expandedCard)
    }

    private fun createActionChip(label: String, isPrimary: Boolean, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(if (isPrimary) Color.BLACK else Color.WHITE)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = CrustShellDrawable(
                cornerCutPx = dpf(7f),
                fillTopColor = if (isPrimary) Color.WHITE else Color.argb(42, 255, 255, 255),
                fillBottomColor = if (isPrimary) Color.rgb(228, 228, 232) else Color.argb(26, 255, 255, 255),
                borderColor = if (isPrimary) Color.TRANSPARENT else Color.argb(55, 255, 255, 255),
                borderWidthPx = if (isPrimary) 0f else dpf(0.9f)
            )
            setOnClickListener { onClick() }
        }
    }

    fun render(snapshot: OperatorSessionSnapshot) {
        currentSnapshot = snapshot
        val dotColor = when (snapshot.state) {
            OperatorState.READY, OperatorState.COMPLETED -> Color.rgb(50, 215, 75)
            OperatorState.NEEDS_APPROVAL -> Color.rgb(255, 214, 10)
            OperatorState.FAILED -> Color.rgb(255, 69, 58)
            OperatorState.PAUSED -> Color.rgb(174, 174, 178)
            else -> Color.WHITE
        }
        shellEmblem.setAccentColor(dotColor)

        val compactAction = snapshot.currentActionLabel
            .takeIf { snapshot.state == OperatorState.EXECUTING || snapshot.state == OperatorState.PREPARING || snapshot.state == OperatorState.VERIFYING }
            ?.take(22)
        capsuleSub.text = if (!compactAction.isNullOrBlank()) "  · $compactAction" else "  · ${snapshot.state.label}"

        if (snapshot.totalSteps > 0 && snapshot.currentStepIndex > 0) {
            capsuleStepBadge.visibility = VISIBLE
            capsuleStepBadge.text = "${snapshot.currentStepIndex}/${snapshot.totalSteps}"
            val frac = (snapshot.currentStepIndex.toFloat() / snapshot.totalSteps.toFloat()).coerceIn(0f, 1f)
            (panelProgressFill.layoutParams as LayoutParams).weight = frac
            (panelProgressTrack.layoutParams as LayoutParams).weight = (1f - frac).coerceAtLeast(0f)
            panelProgressFill.requestLayout()
            panelProgressTrack.requestLayout()
        } else {
            capsuleStepBadge.visibility = GONE
            (panelProgressFill.layoutParams as LayoutParams).weight = 0f
            (panelProgressTrack.layoutParams as LayoutParams).weight = 1f
        }

        panelStateBadge.text = snapshot.state.label.uppercase()
        panelStateBadge.setTextColor(dotColor)

        panelTranscript.text = when {
            snapshot.liveTranscript.isNotBlank() -> "\"${snapshot.liveTranscript}\""
            snapshot.partialIntentHint.isNotBlank() -> snapshot.partialIntentHint
            snapshot.isMicActive -> "Listening... You can speak now."
            else -> "Tap Speak or open CRUST to assign work."
        }
        panelTaskTitle.text = snapshot.currentTaskTitle.ifBlank { snapshot.activeTargetApp.ifBlank { "CRUST Shell Core" } }
        panelActionText.text = snapshot.currentActionLabel.ifBlank { snapshot.state.detail }
        micButton.text = if (snapshot.isMicActive) "Mute" else "Speak"
        pauseButton.text = if (snapshot.state == OperatorState.PAUSED) "Resume" else "Pause"
        modeButton.text = if (snapshot.inputMode == InputMode.VOICE) "Mode: Voice" else "Mode: Text"

        approvalRow.visibility = if (snapshot.pendingApprovalPlan != null) VISIBLE else GONE
        expandedCard.visibility = if (snapshot.isPanelExpanded) VISIBLE else GONE
    }
}
