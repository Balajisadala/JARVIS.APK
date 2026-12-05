package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.PendingDeviceAction
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisNavyPanel
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSuccess
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarning
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.PulseBlue
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HolographicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_jarvis_holo_bg_1796388472831),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            JarvisObsidian.copy(alpha = 0.72f),
                            JarvisDeepNavy.copy(alpha = 0.62f),
                            JarvisObsidian.copy(alpha = 0.92f)
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun HoloCard(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(listOf(LuminousCyan.copy(alpha = 0.85f), ElectricBlue.copy(alpha = 0.65f)))
    } else {
        Brush.linearGradient(listOf(ElectricBlue.copy(alpha = 0.35f), JarvisSurfaceBorder.copy(alpha = 0.55f)))
    }
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        color = JarvisNavyPanel.copy(alpha = 0.78f),
        shape = shape,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    status: AssistantStatus,
    modifier: Modifier = Modifier
) {
    val accent = when (status) {
        AssistantStatus.READY -> LuminousCyan
        AssistantStatus.LISTENING -> JarvisSuccess
        AssistantStatus.THINKING -> JarvisWarning
        AssistantStatus.SPEAKING -> ElectricBlue
    }
    val label = when (status) {
        AssistantStatus.READY -> "READY"
        AssistantStatus.LISTENING -> "LISTENING"
        AssistantStatus.THINKING -> "THINKING"
        AssistantStatus.SPEAKING -> "SPEAKING"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "status_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (status == AssistantStatus.READY) 1600 else 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(JarvisNavyElevated.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("assistant_status_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = dotAlpha))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun JarvisCoreVisualizer(
    status: AssistantStatus,
    rmsLevel: Float,
    size: Dp = 220.dp,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_core")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2600
                    AssistantStatus.LISTENING -> 4500
                    AssistantStatus.SPEAKING -> 5000
                    AssistantStatus.READY -> 14000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_angle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 1900
                    AssistantStatus.LISTENING -> 3400
                    AssistantStatus.SPEAKING -> 3800
                    AssistantStatus.READY -> 10000
                },
                easing = LinearEasing
            )
        ),
        label = "inner_angle"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val smoothedRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 300f),
        label = "rms_smooth"
    )

    val ringPrimary = when (status) {
        AssistantStatus.LISTENING -> JarvisSuccess
        AssistantStatus.THINKING -> JarvisWarning
        AssistantStatus.SPEAKING -> LuminousCyan
        AssistantStatus.READY -> ElectricBlue
    }
    val ringSecondary = when (status) {
        AssistantStatus.LISTENING -> LuminousCyan
        AssistantStatus.THINKING -> ElectricBlue
        AssistantStatus.SPEAKING -> PulseBlue
        AssistantStatus.READY -> LuminousCyan
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f
            val pulseBoost = if (status == AssistantStatus.LISTENING) {
                1f + smoothedRms * 0.14f
            } else {
                breathe
            }

            // Outer radial cyan/electric blue halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = 0.34f),
                        ringSecondary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * pulseBoost
                ),
                radius = maxRadius * pulseBoost,
                center = center
            )

            // Outer rotating segmented orbital ring
            rotate(degrees = outerAngle, pivot = center) {
                val r1 = maxRadius * 0.88f
                val arcRect = Size(r1 * 2, r1 * 2)
                val topLeft = Offset(center.x - r1, center.y - r1)
                for (i in 0 until 4) {
                    drawArc(
                        color = ringPrimary.copy(alpha = 0.82f),
                        startAngle = i * 90f + 12f,
                        sweepAngle = 56f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Middle counter-rotating precision telemetry ring
            rotate(degrees = innerAngle, pivot = center) {
                val r2 = maxRadius * 0.74f
                val arcRect = Size(r2 * 2, r2 * 2)
                val topLeft = Offset(center.x - r2, center.y - r2)
                for (i in 0 until 6) {
                    drawArc(
                        color = ringSecondary.copy(alpha = 0.72f),
                        startAngle = i * 60f + 8f,
                        sweepAngle = 32f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Inner glowing hairline ring
            drawCircle(
                color = ringSecondary.copy(alpha = 0.45f),
                radius = maxRadius * 0.60f * (0.98f + smoothedRms * 0.08f),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Interactive circular center microphone core button (minimum >= 48dp touch target)
        val buttonSize = size * 0.48f
        Surface(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .clickable(onClick = onMicClick)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(ringSecondary, ringPrimary)),
                    shape = CircleShape
                )
                .testTag("jarvis_core_mic_button"),
            shape = CircleShape,
            color = JarvisNavyElevated.copy(alpha = 0.92f),
            shadowElevation = 12.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ringPrimary.copy(alpha = 0.35f),
                                JarvisDeepNavy
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                val icon = when (status) {
                    AssistantStatus.LISTENING -> Icons.Filled.Stop
                    AssistantStatus.THINKING -> Icons.Outlined.AutoAwesome
                    AssistantStatus.SPEAKING -> Icons.Outlined.GraphicEq
                    AssistantStatus.READY -> Icons.Filled.Mic
                }
                val description = when (status) {
                    AssistantStatus.LISTENING -> "Stop listening"
                    AssistantStatus.THINKING -> "Jarvis is thinking"
                    AssistantStatus.SPEAKING -> "Stop speaking"
                    AssistantStatus.READY -> "Tap to speak to Jarvis"
                }
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = JarvisTextPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformBars(
    active: Boolean,
    rmsLevel: Float,
    accentColor: Color = LuminousCyan,
    barCount: Int = 19,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    Row(
        modifier = modifier.height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until barCount) {
            val centerFactor = 1f - kotlin.math.abs(index - barCount / 2f) / (barCount / 2f)
            val wave = ((sin(phase + index * 0.55f) + 1f) / 2f)
            val energy = if (active) {
                (0.22f + (0.35f + rmsLevel * 0.65f) * wave * (0.45f + centerFactor * 0.55f))
            } else {
                0.14f
            }
            val barHeight = (40f * energy.coerceIn(0.12f, 1f)).dp
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accentColor, ElectricBlue.copy(alpha = 0.6f))
                        )
                    )
            )
        }
    }
}

@Composable
fun TypingIndicatorDots(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 3) {
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600, delayMillis = i * 160),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$i"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(LuminousCyan.copy(alpha = alpha))
            )
        }
    }
}

@Composable
fun DeviceActionConfirmationDialog(
    action: PendingDeviceAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JarvisNavyPanel,
        titleContentColor = JarvisTextPrimary,
        textContentColor = JarvisTextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = "Action confirmation",
                tint = LuminousCyan,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = action.label,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary
                )
                Text(
                    text = "JARVIS AI always requests your confirmation before launching external apps, settings, or automated tasks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = JarvisObsidian
                ),
                modifier = Modifier.testTag("confirm_device_action_button")
            ) {
                Text("Confirm & Run")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, JarvisSurfaceBorder),
                modifier = Modifier.testTag("cancel_device_action_button")
            ) {
                Text("Cancel", color = JarvisTextPrimary)
            }
        }
    )
}
