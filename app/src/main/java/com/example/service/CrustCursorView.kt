package com.example.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.PathInterpolator
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared exact geometry builder for the CRUST signature:
 * 1) Fluffy 8-lobe white scalloped cloud badge (matching the user's reference image)
 * 2) Smoothly rounded solid black boomerang arrowhead cursor pointer
 */
internal object CrustCloudGeometry {

    fun buildCloudPath(cx: Float, cy: Float, outerRadius: Float, lobes: Int = 8): Path {
        val result = Path()
        val orbitDist = outerRadius * 0.56f
        val lobeRadius = outerRadius * 0.39f
        val temp = Path()

        // Inner body ensures zero center hole
        result.addCircle(cx, cy, outerRadius * 0.66f, Path.Direction.CW)
        for (i in 0 until lobes) {
            val angle = Math.toRadians((i * (360.0 / lobes)) - 90.0)
            val lx = cx + (orbitDist * cos(angle)).toFloat()
            val ly = cy + (orbitDist * sin(angle)).toFloat()
            temp.reset()
            temp.addCircle(lx, ly, lobeRadius, Path.Direction.CW)
            result.op(temp, Path.Op.UNION)
        }
        return result
    }

    /**
     * Smoothly rounded 3-corner black cursor pointer matching the attached image:
     * Upper-left rounded tip, right rounded wing, gentle concave notch, bottom rounded tail.
     */
    fun buildRoundedCursorPath(cx: Float, cy: Float, scale: Float): Path {
        val p = Path()
        // Normalized around (0,0) then scaled & translated
        fun x(v: Float) = cx + v * scale
        fun y(v: Float) = cy + v * scale

        p.moveTo(x(-0.22f), y(-0.62f))
        // Upper edge toward right wing tip
        p.lineTo(x(0.58f), y(-0.26f))
        // Right rounded nose
        p.quadTo(x(0.84f), y(-0.14f), x(0.60f), y(0.08f))
        // Inner concave curve curving down toward bottom tip
        p.cubicTo(
            x(0.32f), y(0.24f),
            x(0.22f), y(0.34f),
            x(0.14f), y(0.64f)
        )
        // Bottom rounded tail
        p.quadTo(x(0.04f), y(0.90f), x(-0.16f), y(0.62f))
        // Left spine sweeping back up to upper-left rounded corner
        p.lineTo(x(-0.56f), y(-0.30f))
        // Upper-left rounded corner back to start
        p.quadTo(x(-0.66f), y(-0.68f), x(-0.22f), y(-0.62f))
        p.close()
        return p
    }
}

/**
 * Floating CRUST overlay cursor rendering the exact user-specified:
 * - Fluffy WHITE 8-lobe scalloped cloud badge with soft frosted halo & crisp white rim
 * - Solid BLACK smoothly rounded pointer nested in the center
 * - Smooth curved SkyDive Bezier swoop flight, fading white trail, and shockwave tap ripple
 */
class CrustCursorView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private var pointerX = 360f
    private var pointerY = 640f
    private var headingDeg = 0f
    private var lastTargetX = 360f
    private var lastTargetY = 640f

    private var currentCloudRadius = dp(34f)
    private var targetCloudRadius = dp(34f)
    private var lockedOn = false
    private var activeAction = false
    private var actionLabel = ""
    private var lastTapPulseId = 0L

    private var rippleProgress = 0f
    private var rippleAlpha = 0f
    private var flightAnimator: ValueAnimator? = null
    private var rippleAnimator: ValueAnimator? = null

    private val trailPoints = ArrayDeque<PointF>(16)

    private val softShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 0, 0, 0)
        style = Paint.Style.FILL
    }

    private val cloudFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val cloudRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(2.0f)
        strokeJoin = Paint.Join.ROUND
    }

    private val cloudOuterStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 0, 0, 0)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.0f)
    }

    private val cursorBlackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val cursorEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(45, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(0.9f)
    }

    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(2.2f)
    }

    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        style = Paint.Style.FILL
    }

    private val labelBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(40, 0, 0, 0)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.0f)
    }

    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(10, 10, 12)
        textSize = dp(11f)
        isFakeBoldText = true
    }

    fun moveTo(
        targetX: Float,
        targetY: Float,
        boxW: Float,
        boxH: Float,
        isActive: Boolean,
        isLockedOn: Boolean,
        label: String,
        tapPulseId: Long
    ) {
        activeAction = isActive
        lockedOn = isLockedOn
        actionLabel = label

        val safeW = if (width > 0) width else resources.displayMetrics.widthPixels.coerceAtLeast(1)
        val safeH = if (height > 0) height else resources.displayMetrics.heightPixels.coerceAtLeast(1)
        val minR = dp(28f)
        val maxR = max(minR, min(safeW, safeH) * 0.14f)
        val desiredR = (max(boxW, boxH) * 0.36f).coerceIn(minR, maxR)
        targetCloudRadius = if (isLockedOn) max(dp(34f), desiredR) else dp(31f)

        val dist = hypot((targetX - pointerX).toDouble(), (targetY - pointerY).toDouble()).toFloat()
        val movedMeaningfully = hypot((targetX - lastTargetX).toDouble(), (targetY - lastTargetY).toDouble()) > dp(4f)
        lastTargetX = targetX
        lastTargetY = targetY

        if (movedMeaningfully && dist > dp(6f)) {
            val startX = pointerX
            val startY = pointerY
            val startR = currentCloudRadius

            val midX = (startX + targetX) * 0.5f
            val midY = (startY + targetY) * 0.5f
            val dx = targetX - startX
            val dy = targetY - startY
            val invLen = if (dist > 1f) 1f / dist else 0f
            val curveOffset = min(dist * 0.22f, dp(90f)) * (if (dx >= 0f) -1f else 1f)
            val ctrlX = midX - dy * invLen * curveOffset
            val ctrlY = midY + dx * invLen * curveOffset

            val durationMs = (240L + (dist / dp(4.5f)).toLong()).coerceIn(260L, 480L)
            flightAnimator?.cancel()
            flightAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = durationMs
                interpolator = PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f)
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    val omt = 1f - t
                    val nx = omt * omt * startX + 2f * omt * t * ctrlX + t * t * targetX
                    val ny = omt * omt * startY + 2f * omt * t * ctrlY + t * t * targetY

                    val tx = 2f * omt * (ctrlX - startX) + 2f * t * (targetX - ctrlX)
                    val ty = 2f * omt * (ctrlY - startY) + 2f * t * (targetY - ctrlY)
                    val bank = if (hypot(tx.toDouble(), ty.toDouble()) > 0.5) {
                        val raw = Math.toDegrees(atan2(ty.toDouble(), tx.toDouble())).toFloat()
                        ((raw * 0.14f).coerceIn(-18f, 18f)) * (1f - t)
                    } else 0f
                    headingDeg = bank

                    pointerX = nx
                    pointerY = ny
                    currentCloudRadius = lerp(startR, targetCloudRadius, t)

                    trailPoints.addLast(PointF(nx, ny))
                    if (trailPoints.size > 14) trailPoints.removeFirst()
                    invalidate()
                }
                start()
            }
        } else {
            currentCloudRadius = targetCloudRadius
            headingDeg = 0f
            invalidate()
        }

        if (tapPulseId > 0L && tapPulseId != lastTapPulseId) {
            lastTapPulseId = tapPulseId
            playTapShockwave()
        }
    }

    private fun playTapShockwave() {
        rippleAnimator?.cancel()
        rippleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                rippleProgress = it.animatedValue as Float
                rippleAlpha = (1f - rippleProgress).coerceIn(0f, 1f)
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = pointerX
        val cy = pointerY
        val cloudR = currentCloudRadius * if (rippleAlpha > 0.02f) (1f - 0.10f * rippleAlpha) else 1f

        // 1. Soft white curved flight trail
        if (trailPoints.size >= 2) {
            val pts = trailPoints.toList()
            for (i in 1 until pts.size) {
                val frac = i.toFloat() / pts.size.toFloat()
                trailPaint.alpha = (frac * frac * 175).toInt()
                trailPaint.strokeWidth = dp(1.5f + frac * 7f)
                canvas.drawLine(pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y, trailPaint)
            }
        }

        // 2. Tap shockwave ripple expanding outward from the white cloud
        if (rippleAlpha > 0.02f) {
            val r1 = cloudR * 0.9f + rippleProgress * dp(38f)
            ripplePaint.alpha = (rippleAlpha * 230).toInt()
            ripplePaint.strokeWidth = dp(2.4f)
            canvas.drawCircle(cx, cy, r1, ripplePaint)
        }

        // 3. Soft drop shadow beneath white cloud badge for desktop separation
        val shadowPath = CrustCloudGeometry.buildCloudPath(cx, cy + dp(3.5f), cloudR * 1.02f)
        softShadowPaint.alpha = if (activeAction) 85 else 55
        canvas.drawPath(shadowPath, softShadowPaint)

        // 4. Pillowy WHITE 8-lobe scalloped cloud shape (exact match to user's reference image)
        val cloudPath = CrustCloudGeometry.buildCloudPath(cx, cy, cloudR)
        cloudFillPaint.shader = RadialGradient(
            cx - cloudR * 0.12f,
            cy - cloudR * 0.16f,
            cloudR * 1.15f,
            intArrayOf(
                Color.WHITE,
                Color.rgb(246, 246, 250),
                Color.rgb(228, 228, 234),
                Color.WHITE
            ),
            floatArrayOf(0f, 0.56f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(cloudPath, cloudFillPaint)
        canvas.drawPath(cloudPath, cloudRimPaint)
        canvas.drawPath(cloudPath, cloudOuterStrokePaint)

        // 5. Smoothly rounded solid BLACK cursor pointer centered inside the white cloud
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(headingDeg)
        val cursorScale = cloudR * 0.56f
        val cursorPath = CrustCloudGeometry.buildRoundedCursorPath(0f, 0f, cursorScale)
        cursorBlackPaint.shader = LinearGradient(
            -cursorScale * 0.6f, -cursorScale * 0.7f,
            cursorScale * 0.6f, cursorScale * 0.7f,
            Color.rgb(34, 34, 38),
            Color.rgb(4, 4, 6),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(cursorPath, cursorBlackPaint)
        canvas.drawPath(cursorPath, cursorEdgePaint)
        canvas.restore()

        // 6. Clean white pill label beside the floating cloud cursor
        if (actionLabel.isNotBlank()) {
            val safeW = if (width > 0) width.toFloat() else resources.displayMetrics.widthPixels.toFloat()
            val safeH = if (height > 0) height.toFloat() else resources.displayMetrics.heightPixels.toFloat()
            val padH = dp(10f)
            val textW = labelTextPaint.measureText(actionLabel)
            val pillW = textW + padH * 2f
            val pillH = dp(24f)
            var left = cx + cloudR + dp(10f)
            if (left + pillW > safeW - dp(10f)) {
                left = cx - cloudR - pillW - dp(10f)
            }
            left = left.coerceIn(dp(10f), max(dp(10f), safeW - pillW - dp(10f)))
            val top = (cy - pillH * 0.5f).coerceIn(dp(48f), max(dp(48f), safeH - pillH - dp(24f)))

            canvas.drawRoundRect(left, top, left + pillW, top + pillH, pillH * 0.5f, pillH * 0.5f, labelBgPaint)
            canvas.drawRoundRect(left, top, left + pillW, top + pillH, pillH * 0.5f, pillH * 0.5f, labelBorderPaint)
            val baseline = top + pillH * 0.5f - (labelTextPaint.descent() + labelTextPaint.ascent()) * 0.5f
            canvas.drawText(actionLabel, left + padH, baseline, labelTextPaint)
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
