package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.OperatorState
import com.example.ui.theme.CrustBorder
import com.example.ui.theme.CrustTextSecondary
import com.example.ui.theme.CrustWhite
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ListeningWaveformBar(
    state: OperatorState,
    isMicActive: Boolean,
    amplitude: Float,
    liveTranscript: String,
    partialHint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isMicActive) 950 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val title = when {
        isMicActive -> "Listening..."
        state == OperatorState.READY -> "Listening..."
        else -> state.label
    }
    val subtitle = when {
        liveTranscript.isNotBlank() -> liveTranscript
        partialHint.isNotBlank() -> partialHint
        isMicActive -> "You can speak now"
        state == OperatorState.READY -> "Tap to speak now"
        else -> state.detail
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(99.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF141418), Color(0xFF0A0A0D), Color(0xFF16161B))
                )
            )
            .border(1.dp, CrustBorder, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("listening_waveform_bar"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left compact waveform emblem
        Canvas(modifier = Modifier.size(width = 26.dp, height = 22.dp)) {
            val weights = listOf(0.32f, 0.62f, 0.96f, 0.56f, 0.34f)
            val barW = 2.6.dp.toPx()
            val gap = (size.width - barW * weights.size) / (weights.size - 1)
            weights.forEachIndexed { idx, w ->
                val dynamic = if (isMicActive) (0.7f + 0.35f * abs(sin(phase + idx))).coerceAtMost(1f) else 1f
                val h = size.height * w * dynamic
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(idx * (barW + gap), (size.height - h) / 2f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CrustWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CrustTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right symmetric vertical equalizer bars
        Canvas(modifier = Modifier.width(96.dp).height(28.dp)) {
            val count = 15
            val barW = 2.4.dp.toPx()
            val gap = (size.width - barW * count) / (count - 1)
            val center = (count - 1) / 2f
            val boost = if (isMicActive) (0.45f + amplitude * 0.75f).coerceIn(0.45f, 1.15f) else 0.72f
            for (i in 0 until count) {
                val dist = abs(i - center) / center
                val envelope = (1f - dist * 0.72f).coerceIn(0.18f, 1f)
                val wave = 0.55f + 0.45f * abs(sin(phase + i * 0.62f))
                val h = (size.height * envelope * wave * boost).coerceIn(4.dp.toPx(), size.height)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.45f + 0.55f * envelope),
                    topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}
