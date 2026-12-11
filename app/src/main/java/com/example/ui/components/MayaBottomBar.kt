package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MayaRoutes
import com.example.ui.MicVoiceUiState
import com.example.ui.theme.LocalMayaColors

/**
 * Permanent 5-position floating bottom navigation dock:
 * 1. Home | 2. Scan | 3. Central Microphone Action | 4. Yaadein | 5. Chat
 */
@Composable
fun MayaBottomBar(
    currentRoute: String?,
    micVoiceState: MicVoiceUiState,
    listeningEnergy: Float = 0f,
    speechEnergy: Float = 0f,
    onNavigate: (String) -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Floating Pearl White / Midnight Blue glass pill dock
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (mayaColors.isLight) 16.dp else 16.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = mayaColors.shadowAmbient,
                    spotColor = mayaColors.shadowSpot
                )
                .clip(RoundedCornerShape(30.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            mayaColors.dockFillTop,
                            mayaColors.dockFillBottom
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (mayaColors.isLight) Color.White else mayaColors.glassBorder,
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomNavItem(
                label = "Home",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                selected = currentRoute == MayaRoutes.HOME,
                testTag = "nav_home",
                onClick = { onNavigate(MayaRoutes.HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Scan",
                selectedIcon = Icons.Filled.QrCodeScanner,
                unselectedIcon = Icons.Outlined.QrCodeScanner,
                selected = currentRoute == MayaRoutes.SCAN,
                testTag = "nav_scan",
                onClick = { onNavigate(MayaRoutes.SCAN) },
                modifier = Modifier.weight(1f)
            )

            // Reserved center slot for the elevated circular microphone action
            Spacer(modifier = Modifier.weight(1f))

            BottomNavItem(
                label = "Yaadein",
                selectedIcon = Icons.Filled.Psychology,
                unselectedIcon = Icons.Outlined.Psychology,
                selected = currentRoute == MayaRoutes.YAADEIN,
                testTag = "nav_yaadein",
                onClick = { onNavigate(MayaRoutes.YAADEIN) },
                modifier = Modifier.weight(1f)
            )
            BottomNavItem(
                label = "Chat",
                selectedIcon = Icons.AutoMirrored.Filled.Chat,
                unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
                selected = currentRoute == MayaRoutes.CHAT,
                testTag = "nav_chat",
                onClick = { onNavigate(MayaRoutes.CHAT) },
                modifier = Modifier.weight(1f)
            )
        }

        // Elevated Central Microphone Action Button (position 3)
        CentralMicrophoneButton(
            micVoiceState = micVoiceState,
            energy = maxOf(listeningEnergy, speechEnergy),
            onClick = onVoiceClick,
            modifier = Modifier.offset(y = (-8).dp)
        )
    }
}

@Composable
private fun CentralMicrophoneButton(
    micVoiceState: MicVoiceUiState,
    energy: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseFactor by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_pulse_factor"
    )

    val targetScale = when (micVoiceState) {
        MicVoiceUiState.IDLE -> 1.0f
        MicVoiceUiState.LISTENING -> 1.06f + energy * 0.08f
        MicVoiceUiState.PROCESSING -> 1.03f
        MicVoiceUiState.SPEAKING -> 1.05f + energy * 0.07f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mic_scale"
    )

    val stateDesc = when (micVoiceState) {
        MicVoiceUiState.IDLE -> "Voice input idle"
        MicVoiceUiState.LISTENING -> "Listening to voice input"
        MicVoiceUiState.PROCESSING -> "Processing voice request"
        MicVoiceUiState.SPEAKING -> "Maya is speaking"
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Animated outer cyan glow ring when Listening or Speaking
        if (micVoiceState == MicVoiceUiState.LISTENING || micVoiceState == MicVoiceUiState.SPEAKING) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(pulseFactor)
                    .clip(CircleShape)
                    .background(mayaColors.cyanGlow.copy(alpha = 0.24f))
                    .border(1.5.dp, mayaColors.cyanGlow.copy(alpha = 0.72f), CircleShape)
            )
        }

        Box(
            modifier = Modifier
                .scale(animatedScale)
                .size(68.dp)
                .minimumInteractiveComponentSize()
                .testTag("nav_voice_mic")
                .semantics { contentDescription = stateDesc }
                .shadow(
                    elevation = if (micVoiceState == MicVoiceUiState.IDLE) 18.dp else 24.dp,
                    shape = CircleShape,
                    ambientColor = mayaColors.cyanGlow.copy(alpha = 0.55f),
                    spotColor = mayaColors.cobaltAccent.copy(alpha = 0.55f)
                )
                .clip(CircleShape)
                .background(
                    brush = when (micVoiceState) {
                        MicVoiceUiState.IDLE -> if (mayaColors.isLight) {
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFFFFF), Color(0xFFD9F5FF), mayaColors.cyanGlow)
                            )
                        } else {
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFFFFF), Color(0xFFD6F9FF), mayaColors.cyanGlow)
                            )
                        }
                        MicVoiceUiState.LISTENING -> Brush.radialGradient(
                            colors = listOf(Color(0xFF9DFBFF), mayaColors.cyanGlow, mayaColors.electricBlue)
                        )
                        MicVoiceUiState.PROCESSING -> if (mayaColors.isLight) {
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFF3F8FF), Color(0xFFDBEAFE), mayaColors.electricBlue)
                            )
                        } else {
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF15377A), Color(0xFF0A1D4D))
                            )
                        }
                        MicVoiceUiState.SPEAKING -> Brush.radialGradient(
                            colors = listOf(Color(0xFFD9FCFF), mayaColors.cyanGlow, mayaColors.cobaltAccent)
                        )
                    }
                )
                .border(
                    width = 3.dp,
                    brush = if (mayaColors.isLight) {
                        Brush.linearGradient(colors = listOf(Color.White, mayaColors.cyanGlow))
                    } else {
                        Brush.linearGradient(colors = listOf(mayaColors.cyanGlow, mayaColors.cobaltAccent))
                    },
                    shape = CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            when (micVoiceState) {
                MicVoiceUiState.IDLE -> {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = mayaColors.cobaltAccent,
                        modifier = Modifier.size(30.dp)
                    )
                }
                MicVoiceUiState.LISTENING -> {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = if (mayaColors.isLight) Color.White else Color(0xFF02112B),
                        modifier = Modifier.size(32.dp)
                    )
                }
                MicVoiceUiState.PROCESSING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = if (mayaColors.isLight) mayaColors.cobaltAccent else mayaColors.cyanGlow,
                        strokeWidth = 3.dp
                    )
                }
                MicVoiceUiState.SPEAKING -> {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = if (mayaColors.isLight) Color.White else Color(0xFF02112B),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_item_scale"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) {
            if (mayaColors.isLight) Color.White else Color(0xFF041333)
        } else {
            if (mayaColors.isLight) mayaColors.textPrimary.copy(alpha = 0.72f) else mayaColors.textSecondary
        },
        label = "nav_item_tint"
    )

    Box(
        modifier = modifier
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .scale(scale)
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (selected) {
                    Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = mayaColors.cyanGlow.copy(alpha = 0.35f),
                            spotColor = mayaColors.electricBlue.copy(alpha = 0.45f)
                        )
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(mayaColors.cyanGlow, mayaColors.electricBlue)
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentTint,
                maxLines = 1
            )
        }
    }
}
