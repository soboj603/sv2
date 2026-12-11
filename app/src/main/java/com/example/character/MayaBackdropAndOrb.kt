package com.example.character

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawCharacterBackdrop(
    phase: Float,
    state: CharacterAnimationState,
    energy: Float,
    config: CharacterRenderConfig,
    accentCyan: Color,
    accentBlue: Color,
    isLight: Boolean
) {
    if (!config.showBackgroundAura) return

    val center = Offset(size.width * 0.5f, size.height * 0.46f)
    val baseRadius = size.minDimension * 0.43f
    val stateBoost = when (state) {
        CharacterAnimationState.LISTENING -> 0.25f + energy * 0.35f
        CharacterAnimationState.SPEAKING -> 0.2f + energy * 0.3f
        CharacterAnimationState.THINKING -> 0.22f
        CharacterAnimationState.HAPPY -> 0.18f
        CharacterAnimationState.IDLE -> 0.08f
    }

    // Core radial atmospheric halo behind Maya (studio pearl glow in light mode, cyber halo in dark mode)
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isLight) {
                listOf(
                    Color.White.copy(alpha = 0.85f),
                    accentCyan.copy(alpha = 0.18f + stateBoost * 0.18f),
                    accentBlue.copy(alpha = 0.08f + stateBoost * 0.10f),
                    Color.Transparent
                )
            } else {
                listOf(
                    accentCyan.copy(alpha = 0.26f + stateBoost * 0.2f),
                    accentBlue.copy(alpha = 0.16f + stateBoost * 0.15f),
                    Color.Transparent
                )
            },
            center = center,
            radius = baseRadius * 1.48f
        ),
        radius = baseRadius * 1.48f,
        center = center
    )

    // Soft glass platform disc behind Maya in Pearl White mode
    if (isLight) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFDFF4FF).copy(alpha = 0.55f),
                    Color(0xFFE8F1FC).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius * 0.96f
            ),
            radius = baseRadius * 0.96f,
            center = center
        )
    }

    // Sweeping outer neon/pearl arc
    rotate(degrees = sin(phase * 0.5f) * 8f, pivot = center) {
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.Transparent,
                    accentCyan.copy(alpha = if (isLight) 0.55f else 0.72f),
                    accentBlue.copy(alpha = if (isLight) 0.42f else 0.5f),
                    Color.Transparent
                ),
                center = center
            ),
            startAngle = 115f,
            sweepAngle = 155f,
            useCenter = false,
            topLeft = Offset(center.x - baseRadius * 1.05f, center.y - baseRadius * 0.92f),
            size = Size(baseRadius * 2.1f, baseRadius * 1.84f),
            style = Stroke(width = size.minDimension * 0.022f, cap = StrokeCap.Round)
        )
    }

    // Secondary rotating holographic arc
    rotate(degrees = (phase * 18f) % 360f, pivot = center) {
        drawArc(
            color = accentCyan.copy(alpha = if (isLight) 0.34f + stateBoost * 0.16f else 0.28f + stateBoost * 0.2f),
            startAngle = 210f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - baseRadius * 0.88f, center.y - baseRadius * 0.88f),
            size = Size(baseRadius * 1.76f, baseRadius * 1.76f),
            style = Stroke(width = size.minDimension * 0.008f, cap = StrokeCap.Round)
        )
    }

    // Voice-reactive soundwave rings when listening or speaking
    if (state == CharacterAnimationState.LISTENING || state == CharacterAnimationState.SPEAKING) {
        for (ring in 1..2) {
            val waveScale = 0.92f + ring * 0.14f + energy * 0.12f
            drawCircle(
                color = accentCyan.copy(alpha = (0.32f / ring) * (0.4f + energy)),
                radius = baseRadius * waveScale,
                center = center,
                style = Stroke(width = size.minDimension * 0.006f)
            )
        }
    }

    // Floating holographic particles scaled by RenderConfig.particleDensity
    val particleCount = (18 * config.particleDensity).toInt().coerceIn(0, 24)
    for (i in 0 until particleCount) {
        val angle = (i * 2.39996f) + phase * (0.35f + (i % 3) * 0.12f)
        val dist = baseRadius * (0.55f + ((i * 19) % 45) / 80f)
        val px = center.x + cos(angle) * dist
        val py = center.y + sin(angle * 0.9f) * dist * 0.78f - sin(phase + i) * 6f
        val pRadius = size.minDimension * (0.004f + (i % 3) * 0.0022f)
        drawCircle(
            color = if (i % 2 == 0) {
                accentCyan.copy(alpha = if (isLight) 0.55f else 0.65f)
            } else {
                if (isLight) accentBlue.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.45f)
            },
            radius = pRadius,
            center = Offset(px, py)
        )
    }
}

internal fun DrawScope.drawHolographicCompanionOrb(
    center: Offset,
    radius: Float,
    phase: Float,
    state: CharacterAnimationState,
    energy: Float,
    accentCyan: Color,
    accentBlue: Color,
    isLight: Boolean
) {
    val bobOffset = sin(phase * 2.2f) * radius * 0.16f
    val orbCenter = Offset(center.x, center.y + bobOffset)

    // Outer volumetric bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentCyan.copy(alpha = if (isLight) 0.36f + energy * 0.2f else 0.55f + energy * 0.25f),
                accentBlue.copy(alpha = if (isLight) 0.15f else 0.22f),
                Color.Transparent
            ),
            center = orbCenter,
            radius = radius * 2.3f
        ),
        radius = radius * 2.3f,
        center = orbCenter
    )

    // Two tilted 3D holographic orbital rings around the bot
    rotate(degrees = -16f + sin(phase) * 5f, pivot = orbCenter) {
        drawOval(
            color = accentCyan.copy(alpha = 0.78f),
            topLeft = Offset(orbCenter.x - radius * 1.65f, orbCenter.y - radius * 0.46f),
            size = Size(radius * 3.3f, radius * 0.92f),
            style = Stroke(width = radius * 0.09f)
        )
    }
    rotate(degrees = 20f - cos(phase * 0.8f) * 6f, pivot = orbCenter) {
        drawOval(
            color = accentBlue.copy(alpha = 0.52f),
            topLeft = Offset(orbCenter.x - radius * 1.45f, orbCenter.y - radius * 0.36f),
            size = Size(radius * 2.9f, radius * 0.72f),
            style = Stroke(width = radius * 0.06f)
        )
    }

    // Mini bot antenna
    drawLine(
        color = accentCyan,
        start = Offset(orbCenter.x, orbCenter.y - radius * 0.78f),
        end = Offset(orbCenter.x, orbCenter.y - radius * 1.15f),
        strokeWidth = radius * 0.1f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = if (isLight) accentCyan else Color.White,
        radius = radius * 0.13f,
        center = Offset(orbCenter.x, orbCenter.y - radius * 1.18f)
    )

    // Glowing bot head capsule
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = if (isLight) {
                listOf(Color(0xFFFFFFFF), Color(0xFFD6F2FF), Color(0xFF3997F5))
            } else {
                listOf(Color(0xFF42F5FF), Color(0xFF0A85FF), Color(0xFF06378A))
            },
            startY = orbCenter.y - radius * 0.8f,
            endY = orbCenter.y + radius * 0.8f
        ),
        topLeft = Offset(orbCenter.x - radius * 0.86f, orbCenter.y - radius * 0.74f),
        size = Size(radius * 1.72f, radius * 1.48f),
        cornerRadius = CornerRadius(radius * 0.68f, radius * 0.68f)
    )

    // Side ear pods on mini bot
    drawRoundRect(
        color = accentCyan,
        topLeft = Offset(orbCenter.x - radius * 1.02f, orbCenter.y - radius * 0.25f),
        size = Size(radius * 0.24f, radius * 0.5f),
        cornerRadius = CornerRadius(radius * 0.12f, radius * 0.12f)
    )
    drawRoundRect(
        color = accentCyan,
        topLeft = Offset(orbCenter.x + radius * 0.78f, orbCenter.y - radius * 0.25f),
        size = Size(radius * 0.24f, radius * 0.5f),
        cornerRadius = CornerRadius(radius * 0.12f, radius * 0.12f)
    )

    // Dark visor screen
    drawRoundRect(
        color = Color(0xFF0C1E42),
        topLeft = Offset(orbCenter.x - radius * 0.62f, orbCenter.y - radius * 0.42f),
        size = Size(radius * 1.24f, radius * 0.84f),
        cornerRadius = CornerRadius(radius * 0.4f, radius * 0.4f)
    )

    // Expressive glowing bot eyes
    val eyeRadius = if (state == CharacterAnimationState.THINKING) {
        radius * (0.12f + 0.04f * sin(phase * 6f))
    } else {
        radius * 0.14f
    }
    drawCircle(
        color = Color(0xFF9DFBFF),
        radius = eyeRadius,
        center = Offset(orbCenter.x - radius * 0.26f, orbCenter.y - radius * 0.05f)
    )
    drawCircle(
        color = Color(0xFF9DFBFF),
        radius = eyeRadius,
        center = Offset(orbCenter.x + radius * 0.26f, orbCenter.y - radius * 0.05f)
    )

    // Cute smile arc inside visor
    val smilePath = Path().apply {
        moveTo(orbCenter.x - radius * 0.16f, orbCenter.y + radius * 0.16f)
        quadraticTo(
            orbCenter.x,
            orbCenter.y + radius * (0.28f + energy * 0.08f),
            orbCenter.x + radius * 0.16f,
            orbCenter.y + radius * 0.16f
        )
    }
    drawPath(
        path = smilePath,
        color = Color(0xFF9DFBFF),
        style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round)
    )
}
