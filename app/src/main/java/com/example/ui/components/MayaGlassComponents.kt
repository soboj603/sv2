package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMayaColors

@Composable
fun MayaGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        mayaColors.backgroundTop,
                        mayaColors.backgroundMid,
                        mayaColors.backgroundBottom
                    )
                )
            )
            .drawBehind {
                // Soft ambient radial sheen behind Maya's upper canvas
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mayaColors.cyanGlow.copy(alpha = if (mayaColors.isLight) 0.12f else 0.16f),
                            mayaColors.electricBlue.copy(alpha = if (mayaColors.isLight) 0.06f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.28f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.5f, size.height * 0.28f)
                )
            },
        content = content
    )
}

@Composable
fun MayaGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderColor: Color = LocalMayaColors.current.glassBorder,
    backgroundColor: Color = LocalMayaColors.current.glassFill,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.978f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_press_scale"
    )

    val clickableMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    } else {
        Modifier.clip(shape)
    }

    val borderBrush = if (mayaColors.isLight && borderColor == mayaColors.glassBorder) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White,
                mayaColors.glassBorder
            )
        )
    } else {
        Brush.verticalGradient(colors = listOf(borderColor, borderColor))
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .shadow(
                elevation = if (mayaColors.isLight) 10.dp else 10.dp,
                shape = shape,
                ambientColor = mayaColors.shadowAmbient,
                spotColor = mayaColors.shadowSpot
            )
            .then(clickableMod)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (mayaColors.isLight) {
                        listOf(
                            backgroundColor,
                            mayaColors.glassSoft
                        )
                    } else {
                        listOf(
                            backgroundColor.copy(alpha = 0.88f),
                            mayaColors.glassSoft.copy(alpha = 0.78f)
                        )
                    }
                ),
                shape = shape
            )
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun MayaSoftAccentBadge(
    icon: ImageVector,
    accentColor: Color,
    contentDescription: String? = null,
    size: Dp = 28.dp,
    iconSize: Dp = 15.dp
) {
    val mayaColors = LocalMayaColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (mayaColors.isLight) 0.16f else 0.22f),
                        accentColor.copy(alpha = if (mayaColors.isLight) 0.08f else 0.12f)
                    )
                )
            )
            .border(
                width = 0.8.dp,
                color = accentColor.copy(alpha = if (mayaColors.isLight) 0.28f else 0.4f),
                shape = RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MayaCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    badgeCount: Int = 0,
    tint: Color = LocalMayaColors.current.textPrimary,
    testTag: String? = null
) {
    val mayaColors = LocalMayaColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "circle_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (mayaColors.isLight) 8.dp else 8.dp,
                shape = CircleShape,
                ambientColor = mayaColors.shadowAmbient,
                spotColor = mayaColors.shadowSpot
            )
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        mayaColors.glassFill,
                        mayaColors.glassSoft
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (mayaColors.isLight) Color.White else mayaColors.glassBorder,
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(mayaColors.cyanGlow)
                    .border(1.dp, mayaColors.glassFill, CircleShape)
            )
        }
    }
}

@Composable
fun MayaNeonPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val mayaColors = LocalMayaColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (mayaColors.isLight) mayaColors.cobaltAccent else mayaColors.cyanGlow,
            contentColor = mayaColors.onAccent,
            disabledContainerColor = mayaColors.glassSoft,
            disabledContentColor = mayaColors.textMuted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = RoundedCornerShape(50),
                ambientColor = mayaColors.cyanGlow.copy(alpha = 0.45f),
                spotColor = mayaColors.cobaltAccent.copy(alpha = 0.45f)
            )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MayaSubscreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val mayaColors = LocalMayaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            MayaCircleIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Navigate back",
                onClick = onBack,
                testTag = "back_button"
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = mayaColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = mayaColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailingAction != null) {
            Spacer(Modifier.width(8.dp))
            trailingAction()
        }
    }
}
