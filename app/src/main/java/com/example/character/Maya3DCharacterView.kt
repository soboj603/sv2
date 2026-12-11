package com.example.character

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalMayaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modular 3D Character Viewport.
 * Currently renders Maya ("maya_v1") and is architected to dispatch future characters
 * registered in CharacterRegistry without changing screen layouts.
 */
@Composable
fun MayaCharacterViewport(
    characterId: String = CharacterRegistry.MAYA_CHARACTER_ID,
    state: CharacterAnimationState = CharacterAnimationState.IDLE,
    speechEnergy: Float = 0f,
    listeningEnergy: Float = 0f,
    renderConfig: CharacterRenderConfig = CharacterRenderConfig(),
    interactiveTilt: Boolean = true,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (characterId) {
        CharacterRegistry.MAYA_CHARACTER_ID -> Maya3DCanvas(
            state = state,
            speechEnergy = speechEnergy,
            listeningEnergy = listeningEnergy,
            renderConfig = renderConfig,
            interactiveTilt = interactiveTilt,
            compactMode = compactMode,
            modifier = modifier
        )
        else -> Maya3DCanvas(
            state = state,
            speechEnergy = speechEnergy,
            listeningEnergy = listeningEnergy,
            renderConfig = renderConfig,
            interactiveTilt = interactiveTilt,
            compactMode = compactMode,
            modifier = modifier
        )
    }
}

@Composable
private fun Maya3DCanvas(
    state: CharacterAnimationState,
    speechEnergy: Float,
    listeningEnergy: Float,
    renderConfig: CharacterRenderConfig,
    interactiveTilt: Boolean,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "maya_3d_loop")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "maya_3d_time"
    )

    val smoothYaw by animateFloatAsState(
        targetValue = dragYaw,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "maya_yaw"
    )
    val smoothPitch by animateFloatAsState(
        targetValue = dragPitch,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "maya_pitch"
    )
    val smoothSpeech by animateFloatAsState(
        targetValue = (speechEnergy * renderConfig.lipSyncSensitivity).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "maya_speech"
    )
    val smoothListen by animateFloatAsState(
        targetValue = listeningEnergy.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "maya_listen"
    )

    val swayAmp = renderConfig.headSwayIntensity
    val stateTilt = when (state) {
        CharacterAnimationState.LISTENING -> 4.5f
        CharacterAnimationState.THINKING -> -4.0f
        CharacterAnimationState.HAPPY -> 2.5f
        else -> 0f
    }

    val energy = maxOf(smoothSpeech, smoothListen)

    val dragModifier = if (interactiveTilt) {
        Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    dragYaw = 0f
                    dragPitch = 0f
                },
                onDragCancel = {
                    dragYaw = 0f
                    dragPitch = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragYaw = (dragYaw + dragAmount.x * 0.14f).coerceIn(-16f, 16f)
                    dragPitch = (dragPitch - dragAmount.y * 0.1f).coerceIn(-10f, 10f)
                }
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(dragModifier)
            .semantics {
                contentDescription = "Maya 3D AI Character, currently ${state.label}"
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = animTime
                    val idleYaw = sin(t * 0.85f) * 3.2f * swayAmp
                    val idlePitch = cos(t * 0.65f) * 2.0f * swayAmp
                    rotationY = (smoothYaw + idleYaw) * 0.55f
                    rotationX = (smoothPitch + idlePitch + stateTilt * 0.35f) * 0.55f
                    cameraDistance = 15f * density
                }
        ) {
            val t = animTime
            val idleYaw = sin(t * 0.85f) * 3.2f * swayAmp
            val idlePitch = cos(t * 0.65f) * 2.0f * swayAmp

            // Natural irregular blinking cycle (blinks ~every 3.8s, scaled by config)
            val blinkCycleSec = (3.8f / renderConfig.blinkRateMultiplier.coerceAtLeast(0.4f))
            val cyclePos = (t % blinkCycleSec) / blinkCycleSec
            val eyeOpenness = when {
                cyclePos in 0.93f..0.96f -> 1f - ((cyclePos - 0.93f) / 0.03f)
                cyclePos > 0.96f -> (cyclePos - 0.96f) / 0.04f
                else -> 1f
            }.coerceIn(0.06f, 1f)

            val w = size.width
            val h = size.height
            val unit = minOf(w, h)
            val breathY = sin(t * 1.55f) * unit * 0.008f * swayAmp

            // 1. Background volumetric aura & holographic rings
            drawCharacterBackdrop(
                phase = t,
                state = state,
                energy = energy,
                config = renderConfig,
                accentCyan = mayaColors.cyanGlow,
                accentBlue = mayaColors.electricBlue,
                isLight = mayaColors.isLight
            )

            val headCenter = Offset(
                x = if (compactMode) w * 0.5f else w * 0.44f,
                y = (if (compactMode) h * 0.45f else h * 0.41f) + breathY * 0.6f
            )
            val headR = if (compactMode) unit * 0.28f else unit * 0.21f

            // 2. Back flowing midnight hair with cyan rim glow
            drawMayaBackHair(
                headCenter = headCenter,
                headR = headR,
                phase = t,
                swayAmp = swayAmp,
                accentCyan = mayaColors.cyanGlow
            )

            // 3. Futuristic cyber-suit torso, shoulders, M emblem, and raised hand (full mode)
            drawMayaCyberTorso(
                headCenter = headCenter,
                headR = headR,
                breathY = breathY,
                compactMode = compactMode,
                energy = energy,
                accentCyan = mayaColors.cyanGlow,
                accentBlue = mayaColors.cobaltAccent,
                isLight = mayaColors.isLight
            )

            // 4. Neck + 3D shaded head + facial features
            drawMayaHeadAndFace(
                headCenter = headCenter,
                headR = headR,
                state = state,
                eyeOpenness = eyeOpenness,
                speechOpenness = smoothSpeech,
                gazeX = ((smoothYaw + idleYaw) / 16f).coerceIn(-0.45f, 0.45f),
                gazeY = ((smoothPitch + idlePitch) / 14f).coerceIn(-0.35f, 0.35f),
                phase = t,
                accentCyan = mayaColors.cyanGlow
            )

            // 5. Front swept bangs & glowing neon cyan headphones
            drawMayaFrontHairAndHeadphones(
                headCenter = headCenter,
                headR = headR,
                energy = energy,
                state = state,
                accentCyan = mayaColors.cyanGlow,
                accentBlue = mayaColors.electricBlue,
                isLight = mayaColors.isLight
            )

            // 6. Holographic companion orb above her raised palm (full mode)
            if (!compactMode && renderConfig.showCompanionOrb) {
                val orbCenter = Offset(
                    x = headCenter.x + headR * 1.62f,
                    y = headCenter.y + headR * 0.16f
                )
                drawHolographicCompanionOrb(
                    center = orbCenter,
                    radius = headR * 0.46f,
                    phase = t,
                    state = state,
                    energy = energy,
                    accentCyan = mayaColors.cyanGlow,
                    accentBlue = mayaColors.electricBlue,
                    isLight = mayaColors.isLight
                )
            }
        }
    }
}

private fun DrawScope.drawMayaBackHair(
    headCenter: Offset,
    headR: Float,
    phase: Float,
    swayAmp: Float,
    accentCyan: Color
) {
    val sway = sin(phase * 1.25f) * headR * 0.08f * swayAmp
    val backHair = Path().apply {
        moveTo(headCenter.x - headR * 1.1f, headCenter.y - headR * 0.45f)
        cubicTo(
            headCenter.x - headR * 1.65f, headCenter.y + headR * 0.55f,
            headCenter.x - headR * 1.85f + sway, headCenter.y + headR * 1.65f,
            headCenter.x - headR * 1.15f + sway, headCenter.y + headR * 2.2f
        )
        lineTo(headCenter.x + headR * 1.05f + sway * 0.6f, headCenter.y + headR * 2.1f)
        cubicTo(
            headCenter.x + headR * 1.45f, headCenter.y + headR * 1.3f,
            headCenter.x + headR * 1.4f, headCenter.y + headR * 0.35f,
            headCenter.x + headR * 1.05f, headCenter.y - headR * 0.5f
        )
        cubicTo(
            headCenter.x + headR * 0.5f, headCenter.y - headR * 1.35f,
            headCenter.x - headR * 0.6f, headCenter.y - headR * 1.35f,
            headCenter.x - headR * 1.1f, headCenter.y - headR * 0.45f
        )
        close()
    }
    drawPath(
        path = backHair,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A1636), Color(0xFF050B20), Color(0xFF071A4A)),
            startY = headCenter.y - headR * 1.3f,
            endY = headCenter.y + headR * 2.2f
        )
    )
    // Cyan rim-light along outer left hair wave
    val rimWave = Path().apply {
        moveTo(headCenter.x - headR * 1.15f, headCenter.y + headR * 0.15f)
        cubicTo(
            headCenter.x - headR * 1.58f, headCenter.y + headR * 0.85f,
            headCenter.x - headR * 1.65f + sway, headCenter.y + headR * 1.5f,
            headCenter.x - headR * 1.15f + sway, headCenter.y + headR * 2.0f
        )
    }
    drawPath(
        path = rimWave,
        color = accentCyan.copy(alpha = 0.65f),
        style = Stroke(width = headR * 0.045f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawMayaCyberTorso(
    headCenter: Offset,
    headR: Float,
    breathY: Float,
    compactMode: Boolean,
    energy: Float,
    accentCyan: Color,
    accentBlue: Color,
    isLight: Boolean
) {
    val shoulderY = headCenter.y + headR * 1.38f + breathY
    val torsoBottomY = size.height * 1.05f

    // Neck with soft jaw shadow
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFC9938C), Color(0xFFF3C6B8)),
            startY = headCenter.y + headR * 0.72f,
            endY = shoulderY + headR * 0.2f
        ),
        topLeft = Offset(headCenter.x - headR * 0.25f, headCenter.y + headR * 0.72f),
        size = Size(headR * 0.5f, headR * 0.75f),
        cornerRadius = CornerRadius(headR * 0.18f, headR * 0.18f)
    )

    // Cyber suit torso silhouette (Pearl-Silver cyber armor in Pearl White, Dark Navy in Midnight Blue)
    val suitPath = Path().apply {
        moveTo(headCenter.x - headR * 0.4f, shoulderY - headR * 0.16f)
        lineTo(headCenter.x - headR * 1.25f, shoulderY + headR * 0.28f)
        cubicTo(
            headCenter.x - headR * 1.48f, shoulderY + headR * 0.8f,
            headCenter.x - headR * 1.35f, torsoBottomY,
            headCenter.x - headR * 1.05f, torsoBottomY
        )
        lineTo(headCenter.x + headR * 1.05f, torsoBottomY)
        cubicTo(
            headCenter.x + headR * 1.35f, torsoBottomY,
            headCenter.x + headR * 1.35f, shoulderY + headR * 0.75f,
            headCenter.x + headR * 1.2f, shoulderY + headR * 0.26f
        )
        lineTo(headCenter.x + headR * 0.4f, shoulderY - headR * 0.16f)
        close()
    }
    drawPath(
        path = suitPath,
        brush = Brush.linearGradient(
            colors = if (isLight) {
                listOf(Color(0xFFFFFFFF), Color(0xFFE6EEF9), Color(0xFFCEDCF2))
            } else {
                listOf(Color(0xFF0A1B47), Color(0xFF060E27), Color(0xFF102A66))
            },
            start = Offset(headCenter.x - headR, shoulderY),
            end = Offset(headCenter.x + headR, shoulderY + headR * 2.1f)
        )
    )
    if (isLight) {
        drawPath(
            path = suitPath,
            color = Color(0xFFB7C9E6),
            style = Stroke(width = headR * 0.025f)
        )
    }

    // High tech collar & cyan piping lines
    val collarPath = Path().apply {
        moveTo(headCenter.x - headR * 0.38f, shoulderY - headR * 0.18f)
        lineTo(headCenter.x - headR * 0.28f, shoulderY + headR * 0.22f)
        lineTo(headCenter.x, shoulderY + headR * 0.42f)
        lineTo(headCenter.x + headR * 0.28f, shoulderY + headR * 0.22f)
        lineTo(headCenter.x + headR * 0.38f, shoulderY - headR * 0.18f)
    }
    drawPath(
        path = collarPath,
        color = accentCyan.copy(alpha = 0.88f),
        style = Stroke(width = headR * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Glowing cyan chest trim lines
    drawLine(
        color = accentCyan.copy(alpha = 0.78f),
        start = Offset(headCenter.x - headR * 0.95f, shoulderY + headR * 0.32f),
        end = Offset(headCenter.x - headR * 0.42f, shoulderY + headR * 0.95f),
        strokeWidth = headR * 0.036f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accentCyan.copy(alpha = 0.78f),
        start = Offset(headCenter.x + headR * 0.95f, shoulderY + headR * 0.32f),
        end = Offset(headCenter.x + headR * 0.42f, shoulderY + headR * 0.95f),
        strokeWidth = headR * 0.036f,
        cap = StrokeCap.Round
    )

    // Glowing 'M' chest emblem (Maya signature)
    val mTopY = shoulderY + headR * 0.62f
    val mBotY = shoulderY + headR * 0.96f
    val mHalfW = headR * 0.24f
    val mPath = Path().apply {
        moveTo(headCenter.x - mHalfW, mBotY)
        lineTo(headCenter.x - mHalfW * 0.68f, mTopY)
        lineTo(headCenter.x, mTopY + (mBotY - mTopY) * 0.56f)
        lineTo(headCenter.x + mHalfW * 0.68f, mTopY)
        lineTo(headCenter.x + mHalfW, mBotY)
    }
    drawPath(
        path = mPath,
        color = accentCyan.copy(alpha = 0.38f + energy * 0.35f),
        style = Stroke(width = headR * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = mPath,
        color = if (isLight) accentBlue else Color(0xFFBDFBFF),
        style = Stroke(width = headR * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Raised graceful forearm & palm supporting the holographic companion orb
    if (!compactMode) {
        val elbow = Offset(headCenter.x + headR * 1.18f, shoulderY + headR * 0.85f)
        val wrist = Offset(headCenter.x + headR * 1.54f, headCenter.y + headR * 0.84f)
        val armPath = Path().apply {
            moveTo(headCenter.x + headR * 0.98f, shoulderY + headR * 0.35f)
            quadraticTo(elbow.x, elbow.y, wrist.x, wrist.y)
        }
        drawPath(
            path = armPath,
            brush = Brush.linearGradient(
                colors = if (isLight) {
                    listOf(Color(0xFFE7EFFA), accentBlue.copy(alpha = 0.72f))
                } else {
                    listOf(Color(0xFF0B1F52), accentBlue.copy(alpha = 0.8f))
                },
                start = Offset(headCenter.x + headR * 0.95f, shoulderY),
                end = wrist
            ),
            style = Stroke(width = headR * 0.34f, cap = StrokeCap.Round)
        )
        // Palm & fingers silhouette under the orb
        val palmPath = Path().apply {
            moveTo(wrist.x - headR * 0.12f, wrist.y)
            quadraticTo(wrist.x + headR * 0.1f, wrist.y + headR * 0.05f, wrist.x + headR * 0.38f, wrist.y - headR * 0.08f)
            lineTo(wrist.x + headR * 0.24f, wrist.y - headR * 0.15f)
            lineTo(wrist.x - headR * 0.06f, wrist.y - headR * 0.1f)
            close()
        }
        drawPath(path = palmPath, color = Color(0xFFF6CFC2))
    }
}

private fun DrawScope.drawMayaHeadAndFace(
    headCenter: Offset,
    headR: Float,
    state: CharacterAnimationState,
    eyeOpenness: Float,
    speechOpenness: Float,
    gazeX: Float,
    gazeY: Float,
    phase: Float,
    accentCyan: Color
) {
    // 3D-shaded oval-heart face silhouette
    val facePath = Path().apply {
        moveTo(headCenter.x, headCenter.y - headR * 0.96f)
        cubicTo(
            headCenter.x + headR * 0.88f, headCenter.y - headR * 0.96f,
            headCenter.x + headR * 0.94f, headCenter.y - headR * 0.05f,
            headCenter.x + headR * 0.76f, headCenter.y + headR * 0.44f
        )
        cubicTo(
            headCenter.x + headR * 0.56f, headCenter.y + headR * 0.88f,
            headCenter.x + headR * 0.22f, headCenter.y + headR * 1.02f,
            headCenter.x, headCenter.y + headR * 1.02f
        )
        cubicTo(
            headCenter.x - headR * 0.22f, headCenter.y + headR * 1.02f,
            headCenter.x - headR * 0.56f, headCenter.y + headR * 0.88f,
            headCenter.x - headR * 0.76f, headCenter.y + headR * 0.44f
        )
        cubicTo(
            headCenter.x - headR * 0.94f, headCenter.y - headR * 0.05f,
            headCenter.x - headR * 0.88f, headCenter.y - headR * 0.96f,
            headCenter.x, headCenter.y - headR * 0.96f
        )
        close()
    }
    drawPath(
        path = facePath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE3D8),
                Color(0xFFF7C9BA),
                Color(0xFFE0A59B)
            ),
            center = Offset(headCenter.x - headR * 0.14f, headCenter.y - headR * 0.18f),
            radius = headR * 1.35f
        )
    )

    // Subsurface cheek blush glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x45FF869E), Color.Transparent),
            center = Offset(headCenter.x - headR * 0.46f, headCenter.y + headR * 0.26f),
            radius = headR * 0.28f
        ),
        radius = headR * 0.28f,
        center = Offset(headCenter.x - headR * 0.46f, headCenter.y + headR * 0.26f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x45FF869E), Color.Transparent),
            center = Offset(headCenter.x + headR * 0.46f, headCenter.y + headR * 0.26f),
            radius = headR * 0.28f
        ),
        radius = headR * 0.28f,
        center = Offset(headCenter.x + headR * 0.46f, headCenter.y + headR * 0.26f)
    )

    // Eyebrows with subtle expression lift
    val browLift = when (state) {
        CharacterAnimationState.HAPPY -> -headR * 0.045f
        CharacterAnimationState.LISTENING -> -headR * 0.03f
        CharacterAnimationState.THINKING -> headR * 0.025f
        else -> 0f
    }
    for (side in listOf(-1f, 1f)) {
        val bx = headCenter.x + side * headR * 0.36f
        val by = headCenter.y - headR * 0.21f + browLift
        val browPath = Path().apply {
            moveTo(bx - side * headR * 0.18f, by + headR * 0.02f)
            quadraticTo(bx, by - headR * 0.06f, bx + side * headR * 0.18f, by + headR * 0.04f)
        }
        drawPath(
            path = browPath,
            color = Color(0xFF1A2347),
            style = Stroke(width = headR * 0.048f, cap = StrokeCap.Round)
        )
    }

    // Expressive Eyes (Sclera, Sapphire Iris, Pupil, Dual Specular Highlights, Eyelid Blink)
    for (side in listOf(-1f, 1f)) {
        val eyeCenter = Offset(headCenter.x + side * headR * 0.35f, headCenter.y + headR * 0.01f)
        val eyeW = headR * 0.27f
        val eyeH = headR * 0.21f * eyeOpenness

        if (eyeOpenness > 0.16f) {
            // Sclera
            drawOval(
                color = Color(0xFFFBFCFF),
                topLeft = Offset(eyeCenter.x - eyeW * 0.5f, eyeCenter.y - eyeH * 0.5f),
                size = Size(eyeW, eyeH)
            )
            // Iris tracking gaze
            val irisCenter = Offset(
                eyeCenter.x + gazeX * headR * 0.055f,
                eyeCenter.y + gazeY * headR * 0.04f
            )
            val irisR = minOf(eyeW * 0.34f, eyeH * 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2ED8FF), Color(0xFF0A4FD6), Color(0xFF071B54)),
                    center = irisCenter,
                    radius = irisR
                ),
                radius = irisR,
                center = irisCenter
            )
            // Pupil
            drawCircle(
                color = Color(0xFF040A1E),
                radius = irisR * 0.48f,
                center = irisCenter
            )
            // Specular catchlights
            drawCircle(
                color = Color.White,
                radius = irisR * 0.26f,
                center = Offset(irisCenter.x - irisR * 0.32f, irisCenter.y - irisR * 0.32f)
            )
            drawCircle(
                color = accentCyan.copy(alpha = 0.85f),
                radius = irisR * 0.14f,
                center = Offset(irisCenter.x + irisR * 0.3f, irisCenter.y + irisR * 0.3f)
            )
        }

        // Upper eyelash arc (curves down smoothly during blink)
        val lashPath = Path().apply {
            moveTo(eyeCenter.x - eyeW * 0.54f, eyeCenter.y + headR * 0.02f * (1f - eyeOpenness))
            quadraticTo(
                eyeCenter.x,
                eyeCenter.y - eyeH * 0.68f,
                eyeCenter.x + eyeW * 0.54f,
                eyeCenter.y + headR * 0.02f * (1f - eyeOpenness)
            )
        }
        drawPath(
            path = lashPath,
            color = Color(0xFF0D1433),
            style = Stroke(width = headR * 0.048f, cap = StrokeCap.Round)
        )
    }

    // Delicate 3D nose bridge highlight & subtle nostril shadow
    drawLine(
        color = Color(0x88FFF5F0),
        start = Offset(headCenter.x, headCenter.y + headR * 0.06f),
        end = Offset(headCenter.x, headCenter.y + headR * 0.30f),
        strokeWidth = headR * 0.028f,
        cap = StrokeCap.Round
    )
    drawArc(
        color = Color(0x55B8746E),
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 0.065f, headCenter.y + headR * 0.29f),
        size = Size(headR * 0.13f, headR * 0.07f),
        style = Stroke(width = headR * 0.024f, cap = StrokeCap.Round)
    )

    // Lip-Synced Mouth Rig
    val mouthCenter = Offset(headCenter.x, headCenter.y + headR * 0.58f)
    val mouthWidth = headR * (0.34f - speechOpenness * 0.04f)
    val openAmount = speechOpenness * headR * 0.16f
    val smileCurve = when (state) {
        CharacterAnimationState.HAPPY -> headR * 0.09f
        CharacterAnimationState.SPEAKING -> headR * 0.03f
        else -> headR * 0.055f + sin(phase * 0.7f) * headR * 0.01f
    }

    if (openAmount > headR * 0.018f) {
        // Open mouth cavity for real-time lip-sync
        val cavityPath = Path().apply {
            moveTo(mouthCenter.x - mouthWidth * 0.5f, mouthCenter.y)
            quadraticTo(
                mouthCenter.x,
                mouthCenter.y - openAmount * 0.35f,
                mouthCenter.x + mouthWidth * 0.5f,
                mouthCenter.y
            )
            quadraticTo(
                mouthCenter.x,
                mouthCenter.y + openAmount * 1.15f + smileCurve,
                mouthCenter.x - mouthWidth * 0.5f,
                mouthCenter.y
            )
            close()
        }
        drawPath(path = cavityPath, color = Color(0xFF4A1826))

        // Subtle upper teeth highlight when mouth opens wide
        if (openAmount > headR * 0.055f) {
            drawRoundRect(
                color = Color(0xFFFDF7F7),
                topLeft = Offset(mouthCenter.x - mouthWidth * 0.28f, mouthCenter.y - openAmount * 0.1f),
                size = Size(mouthWidth * 0.56f, openAmount * 0.32f),
                cornerRadius = CornerRadius(headR * 0.03f, headR * 0.03f)
            )
        }
    }

    // Upper & lower lips
    val upperLip = Path().apply {
        moveTo(mouthCenter.x - mouthWidth * 0.52f, mouthCenter.y)
        quadraticTo(
            mouthCenter.x - mouthWidth * 0.18f,
            mouthCenter.y - headR * 0.035f - openAmount * 0.25f,
            mouthCenter.x,
            mouthCenter.y - headR * 0.015f - openAmount * 0.15f
        )
        quadraticTo(
            mouthCenter.x + mouthWidth * 0.18f,
            mouthCenter.y - headR * 0.035f - openAmount * 0.25f,
            mouthCenter.x + mouthWidth * 0.52f,
            mouthCenter.y
        )
    }
    drawPath(
        path = upperLip,
        color = Color(0xFFD66A78),
        style = Stroke(width = headR * 0.042f, cap = StrokeCap.Round)
    )

    val lowerLip = Path().apply {
        moveTo(mouthCenter.x - mouthWidth * 0.46f, mouthCenter.y + openAmount * 0.1f)
        quadraticTo(
            mouthCenter.x,
            mouthCenter.y + smileCurve + openAmount * 1.05f,
            mouthCenter.x + mouthWidth * 0.46f,
            mouthCenter.y + openAmount * 0.1f
        )
    }
    drawPath(
        path = lowerLip,
        color = Color(0xFFE67F8D),
        style = Stroke(width = headR * 0.048f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawMayaFrontHairAndHeadphones(
    headCenter: Offset,
    headR: Float,
    energy: Float,
    state: CharacterAnimationState,
    accentCyan: Color,
    accentBlue: Color,
    isLight: Boolean
) {
    // Swept parted front bangs framing her face
    val leftBang = Path().apply {
        moveTo(headCenter.x + headR * 0.06f, headCenter.y - headR * 1.02f)
        cubicTo(
            headCenter.x - headR * 0.45f, headCenter.y - headR * 0.95f,
            headCenter.x - headR * 0.95f, headCenter.y - headR * 0.42f,
            headCenter.x - headR * 0.94f, headCenter.y + headR * 0.35f
        )
        cubicTo(
            headCenter.x - headR * 0.72f, headCenter.y - headR * 0.2f,
            headCenter.x - headR * 0.45f, headCenter.y - headR * 0.58f,
            headCenter.x + headR * 0.06f, headCenter.y - headR * 0.78f
        )
        close()
    }
    val rightBang = Path().apply {
        moveTo(headCenter.x + headR * 0.04f, headCenter.y - headR * 1.02f)
        cubicTo(
            headCenter.x + headR * 0.56f, headCenter.y - headR * 0.95f,
            headCenter.x + headR * 0.96f, headCenter.y - headR * 0.38f,
            headCenter.x + headR * 0.92f, headCenter.y + headR * 0.28f
        )
        cubicTo(
            headCenter.x + headR * 0.72f, headCenter.y - headR * 0.25f,
            headCenter.x + headR * 0.44f, headCenter.y - headR * 0.56f,
            headCenter.x + headR * 0.04f, headCenter.y - headR * 0.78f
        )
        close()
    }
    val hairBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF102559), Color(0xFF081230)),
        startY = headCenter.y - headR * 1.05f,
        endY = headCenter.y + headR * 0.4f
    )
    drawPath(path = leftBang, brush = hairBrush)
    drawPath(path = rightBang, brush = hairBrush)

    // Cyan hair highlight strand
    val highlight = Path().apply {
        moveTo(headCenter.x - headR * 0.12f, headCenter.y - headR * 0.92f)
        quadraticTo(
            headCenter.x - headR * 0.62f,
            headCenter.y - headR * 0.75f,
            headCenter.x - headR * 0.85f,
            headCenter.y - headR * 0.18f
        )
    }
    drawPath(
        path = highlight,
        color = accentCyan.copy(alpha = 0.55f),
        style = Stroke(width = headR * 0.032f, cap = StrokeCap.Round)
    )

    // Glowing Futuristic Headphones Headband
    drawArc(
        brush = Brush.horizontalGradient(
            colors = listOf(accentBlue, accentCyan, accentBlue)
        ),
        startAngle = 192f,
        sweepAngle = 156f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 1.12f, headCenter.y - headR * 1.18f),
        size = Size(headR * 2.24f, headR * 2.0f),
        style = Stroke(width = headR * 0.15f, cap = StrokeCap.Round)
    )
    // Inner luminous strip on headband
    drawArc(
        color = if (isLight) Color.White else Color(0xFFD6FCFF),
        startAngle = 212f,
        sweepAngle = 116f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 1.12f, headCenter.y - headR * 1.18f),
        size = Size(headR * 2.24f, headR * 2.0f),
        style = Stroke(width = headR * 0.038f, cap = StrokeCap.Round)
    )

    // Glowing Circular Earcups (pulse softly with voice/listening energy)
    val glowAlpha = 0.65f + energy * 0.35f
    val earPositions = listOf(
        Offset(headCenter.x - headR * 0.96f, headCenter.y + headR * 0.04f),
        Offset(headCenter.x + headR * 0.96f, headCenter.y + headR * 0.04f)
    )
    earPositions.forEachIndexed { idx, earCenter ->
        val earRx = headR * 0.24f
        val earRy = headR * 0.38f
        // Outer earcup body
        drawOval(
            brush = Brush.radialGradient(
                colors = if (isLight) {
                    listOf(Color(0xFFFFFFFF), Color(0xFFDBE7F8))
                } else {
                    listOf(Color(0xFF183D8A), Color(0xFF071336))
                },
                center = earCenter,
                radius = earRy
            ),
            topLeft = Offset(earCenter.x - earRx, earCenter.y - earRy),
            size = Size(earRx * 2f, earRy * 2f)
        )
        // Neon cyan LED ring
        drawOval(
            color = accentCyan.copy(alpha = glowAlpha),
            topLeft = Offset(earCenter.x - earRx * 0.82f, earCenter.y - earRy * 0.82f),
            size = Size(earRx * 1.64f, earRy * 1.64f),
            style = Stroke(width = headR * (0.055f + energy * 0.025f))
        )
        // Center luminous node
        drawOval(
            color = if (state == CharacterAnimationState.LISTENING || state == CharacterAnimationState.SPEAKING) {
                Color.White.copy(alpha = 0.7f + energy * 0.3f)
            } else {
                accentCyan.copy(alpha = 0.75f)
            },
            topLeft = Offset(earCenter.x - earRx * 0.28f, earCenter.y - earRy * 0.28f),
            size = Size(earRx * 0.56f, earRy * 0.56f)
        )
        // Sleek boom mic stem on left earcup
        if (idx == 0) {
            val micPath = Path().apply {
                moveTo(earCenter.x, earCenter.y + earRy * 0.72f)
                quadraticTo(
                    headCenter.x - headR * 0.56f,
                    headCenter.y + headR * 0.68f,
                    headCenter.x - headR * 0.26f,
                    headCenter.y + headR * 0.65f
                )
            }
            drawPath(
                path = micPath,
                color = Color(0xFF2858B8),
                style = Stroke(width = headR * 0.036f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = accentCyan.copy(alpha = glowAlpha),
                radius = headR * 0.042f,
                center = Offset(headCenter.x - headR * 0.24f, headCenter.y + headR * 0.65f)
            )
        }
    }
}
