package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.OperatorState
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustSurfaceGlass
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite
import kotlin.math.cos
import kotlin.math.sin

private fun buildScallopedCloudPath(cx: Float, cy: Float, outerRadius: Float, lobes: Int = 8): Path {
    var result = Path().apply {
        addOval(Rect(center = Offset(cx, cy), radius = outerRadius * 0.66f))
    }
    val orbitDist = outerRadius * 0.56f
    val lobeRadius = outerRadius * 0.39f
    for (i in 0 until lobes) {
        val angle = Math.toRadians((i * (360.0 / lobes)) - 90.0)
        val lx = cx + (orbitDist * cos(angle)).toFloat()
        val ly = cy + (orbitDist * sin(angle)).toFloat()
        val lobe = Path().apply {
            addOval(Rect(center = Offset(lx, ly), radius = lobeRadius))
        }
        result = Path.combine(PathOperation.Union, result, lobe)
    }
    return result
}

private fun buildRoundedBlackCursorPath(cx: Float, cy: Float, scale: Float): Path {
    fun x(v: Float) = cx + v * scale
    fun y(v: Float) = cy + v * scale
    return Path().apply {
        moveTo(x(-0.22f), y(-0.62f))
        lineTo(x(0.58f), y(-0.26f))
        quadraticTo(x(0.84f), y(-0.14f), x(0.60f), y(0.08f))
        cubicTo(
            x(0.32f), y(0.24f),
            x(0.22f), y(0.34f),
            x(0.14f), y(0.64f)
        )
        quadraticTo(x(0.04f), y(0.90f), x(-0.16f), y(0.62f))
        lineTo(x(-0.56f), y(-0.30f))
        quadraticTo(x(-0.66f), y(-0.68f), x(-0.22f), y(-0.62f))
        close()
    }
}

/**
 * Top-left CRUST brand badge: Exact white 8-lobe scalloped cloud shape with
 * smoothly rounded solid black pointer centered inside.
 */
@Composable
fun CrustLogoReticle(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val outerR = this.size.minDimension * 0.46f

        val cloudPath = buildScallopedCloudPath(cx, cy, outerR)
        drawPath(
            path = cloudPath,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFF2F2F6), Color(0xFFE0E0E8), Color.White),
                center = Offset(cx - outerR * 0.12f, cy - outerR * 0.16f),
                radius = outerR * 1.15f
            )
        )
        drawPath(
            path = cloudPath,
            color = Color.White,
            style = Stroke(width = 1.dp.toPx())
        )

        val cursorPath = buildRoundedBlackCursorPath(cx, cy, outerR * 0.55f)
        drawPath(path = cursorPath, color = Color(0xFF0A0A0D))
    }
}

/**
 * Center Hero: Large pillowy white 8-lobe scalloped cloud shape with the
 * bold rounded solid black cursor pointer floating cleanly inside it, matching
 * the attached reference shape & the live floating desktop overlay cursor 1:1.
 */
@Composable
fun CrustHeroOrb(
    state: OperatorState,
    lowPowerMode: Boolean,
    onCoreClick: () -> Unit,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "crust_cloud")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (state == OperatorState.LISTENING || state == OperatorState.EXECUTING) 1.07f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lowPowerMode) 2800 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lowPowerMode) 18000 else 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    Box(
        modifier = modifier
            .height(216.dp)
            .clickable(onClick = onOrbClick)
            .testTag("hero_orb_area"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.48f
            val cy = size.height * 0.52f

            // Tilted orbital ellipse with glowing nodes
            val orbitRx = size.minDimension * 0.64f
            val orbitRy = size.minDimension * 0.22f
            rotate(degrees = -14f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(cx - orbitRx, cy - orbitRy),
                    size = Size(orbitRx * 2, orbitRy * 2),
                    style = Stroke(width = 1.dp.toPx())
                )
                val rad1 = Math.toRadians(orbitAngle.toDouble())
                val ox1 = cx + (orbitRx * cos(rad1)).toFloat()
                val oy1 = cy + (orbitRy * sin(rad1)).toFloat()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                        center = Offset(ox1, oy1),
                        radius = 12.dp.toPx()
                    ),
                    radius = 12.dp.toPx(),
                    center = Offset(ox1, oy1)
                )
                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(ox1, oy1))

                val rad2 = Math.toRadians((orbitAngle + 185f).toDouble())
                val ox2 = cx + (orbitRx * cos(rad2)).toFloat()
                val oy2 = cy + (orbitRy * sin(rad2)).toFloat()
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 3.dp.toPx(), center = Offset(ox2, oy2))
            }

            // Soft luminous halo radiating behind the white scalloped cloud
            val cloudRadius = 74.dp.toPx() * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = cloudRadius * 1.48f
                ),
                radius = cloudRadius * 1.48f,
                center = Offset(cx, cy)
            )

            // Main WHITE 8-lobe scalloped cloud shape
            val cloudPath = buildScallopedCloudPath(cx, cy, cloudRadius)
            drawPath(
                path = cloudPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        Color(0xFFF6F6FA),
                        Color(0xFFE4E4EC),
                        Color.White
                    ),
                    center = Offset(cx - cloudRadius * 0.14f, cy - cloudRadius * 0.18f),
                    radius = cloudRadius * 1.18f
                )
            )
            drawPath(
                path = cloudPath,
                color = Color.White.copy(alpha = 0.96f),
                style = Stroke(width = 2.dp.toPx())
            )

            // Bold smoothly rounded solid BLACK cursor pointer centered inside the white cloud
            val cursorScale = cloudRadius * 0.56f
            val cursorPath = buildRoundedBlackCursorPath(cx, cy, cursorScale)
            drawPath(
                path = cursorPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF26262C), Color(0xFF050507)),
                    start = Offset(cx - cursorScale * 0.5f, cy - cursorScale * 0.6f),
                    end = Offset(cx + cursorScale * 0.5f, cy + cursorScale * 0.6f)
                )
            )
            drawPath(
                path = cursorPath,
                color = Color.White.copy(alpha = 0.16f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Floating pill badge: ✦ CRUST Core / Active & Watching >
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 0.dp, y = (-6).dp)
                .clip(RoundedCornerShape(99.dp))
                .background(CrustSurfaceGlass)
                .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
                .clickable(onClick = onCoreClick)
                .padding(start = 8.dp, end = 10.dp, top = 7.dp, bottom = 7.dp)
                .testTag("crust_core_pill"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "CRUST Core",
                    tint = CrustWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "CRUST Core",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    color = CrustWhite
                )
                Text(
                    text = if (state == OperatorState.READY) "Active & Watching" else state.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = CrustTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open CRUST Core",
                tint = CrustTextSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
