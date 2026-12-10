package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.character.CharacterAnimationState
import com.example.character.MayaCharacterViewport
import com.example.data.local.MayaSettingsState
import com.example.data.weather.WeatherState
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.PinkHeart
import com.example.ui.theme.WarmAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: MayaSettingsState,
    characterState: CharacterAnimationState,
    speechEnergy: Float,
    listeningEnergy: Float,
    weatherState: WeatherState,
    unreadNotificationCount: Int,
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRefreshWeather: () -> Unit,
    onCycleMood: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachImage: (Bitmap, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val context = LocalContext.current
    var chatInputText by remember { mutableStateOf("") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRefreshWeather()
        }
    }

    val photoAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeScaledHomeBitmap(context, uri)
            if (bmp != null) {
                onAttachImage(bmp, uri.lastPathSegment ?: "Photo")
            }
        }
    }

    val now = remember { Date() }
    val dayNumber = remember { SimpleDateFormat("dd", Locale.getDefault()).format(now) }
    val dayMonth = remember { SimpleDateFormat("EEE, MMM", Locale.getDefault()).format(now) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header: Menu Button | Maya Title | Notification Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MayaCircleIconButton(
                        icon = Icons.Filled.Menu,
                        contentDescription = "Open navigation drawer",
                        onClick = onOpenMenu,
                        testTag = "home_menu_button"
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Maya",
                        style = MaterialTheme.typography.headlineLarge,
                        color = mayaColors.textPrimary,
                        modifier = Modifier.testTag("home_title")
                    )
                }

                MayaCircleIconButton(
                    icon = Icons.Filled.Notifications,
                    contentDescription = "Open notifications",
                    onClick = onOpenNotifications,
                    badgeCount = unreadNotificationCount,
                    testTag = "home_notifications_button"
                )
            }

            // 2. Large Central 3D Female Character (uncluttered, dominant visual focus)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                MayaCharacterViewport(
                    characterId = settings.activeCharacterId,
                    state = characterState,
                    speechEnergy = speechEnergy,
                    listeningEnergy = listeningEnergy,
                    renderConfig = settings.renderConfig,
                    interactiveTilt = true,
                    compactMode = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_3d_character")
                )
            }

            // 3. Weather, Date, and Mood Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Weather Card
                MayaGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .testTag("home_weather_card"),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp),
                    onClick = {
                        if (weatherState is WeatherState.Unavailable && weatherState.requiresLocationPermission) {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            onRefreshWeather()
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (weatherState is WeatherState.Available) {
                                    Icons.Filled.WbSunny
                                } else {
                                    Icons.Filled.CloudOff
                                },
                                contentDescription = "Weather",
                                tint = if (weatherState is WeatherState.Available) WarmAmber else mayaColors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Weather",
                                style = MaterialTheme.typography.labelMedium,
                                color = mayaColors.textSecondary,
                                maxLines = 1
                            )
                        }

                        when (weatherState) {
                            is WeatherState.Loading -> {
                                Text(
                                    text = "--°C",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = mayaColors.textPrimary
                                )
                                Text(
                                    text = "Syncing...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.cyanGlow
                                )
                            }
                            is WeatherState.Available -> {
                                Text(
                                    text = "${weatherState.temperatureC}°C",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = mayaColors.textPrimary
                                )
                                Text(
                                    text = weatherState.condition,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.cyanGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is WeatherState.Unavailable -> {
                                Text(
                                    text = "Unavailable",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mayaColors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (weatherState.requiresLocationPermission) "Grant location" else "Tap to retry",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.cyanGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Date Card
                MayaGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .testTag("home_date_card"),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "Date",
                                tint = mayaColors.cyanGlow,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = mayaColors.textSecondary
                            )
                        }
                        Text(
                            text = dayNumber,
                            style = MaterialTheme.typography.headlineMedium,
                            color = mayaColors.textPrimary
                        )
                        Text(
                            text = dayMonth,
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaColors.cyanGlow,
                            maxLines = 1
                        )
                    }
                }

                // Mood Card
                MayaGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .testTag("home_mood_card"),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(12.dp),
                    onClick = onCycleMood
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Mood",
                                tint = PinkHeart,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Mood",
                                style = MaterialTheme.typography.labelMedium,
                                color = mayaColors.textSecondary
                            )
                        }
                        Text(
                            text = settings.currentMood.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = mayaColors.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = settings.currentMood.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaColors.cyanGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 4. Restored Glass Chat Input Box directly above bottom navigation
            HomeChatInputBar(
                value = chatInputText,
                onValueChange = { chatInputText = it },
                onAttachClick = {
                    photoAttachmentLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onSendClick = {
                    val trimmed = chatInputText.trim()
                    if (trimmed.isNotEmpty()) {
                        onSendMessage(trimmed)
                        chatInputText = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun HomeChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onAttachClick: () -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current

    Row(
        modifier = modifier
            .height(54.dp)
            .testTag("home_chat_input_bar")
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(27.dp),
                ambientColor = mayaColors.cyanGlow.copy(alpha = 0.22f),
                spotColor = mayaColors.cobaltAccent.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(27.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD90E2352),
                        Color(0xE6081538)
                    )
                )
            )
            .border(1.dp, mayaColors.glassBorder, RoundedCornerShape(27.dp))
            .padding(start = 6.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onAttachClick,
            modifier = Modifier
                .size(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("home_attach_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AttachFile,
                contentDescription = "Attach photo",
                tint = mayaColors.textSecondary,
                modifier = Modifier
                    .size(21.dp)
                    .rotate(35f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Maya se kuch bhi poochho...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = mayaColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = mayaColors.textPrimary),
                cursorBrush = SolidColor(mayaColors.cyanGlow),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_chat_input")
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .minimumInteractiveComponentSize()
                .testTag("home_send_button")
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = mayaColors.cyanGlow,
                    spotColor = mayaColors.cyanGlow
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(mayaColors.cyanGlow, mayaColors.cobaltAccent)
                    )
                )
                .clickable(onClick = onSendClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send message to Maya",
                tint = Color(0xFF03102B),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

private fun decodeScaledHomeBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val ratio = minOf(1280f / raw.width, 1280f / raw.height, 1f)
        Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt(), (raw.height * ratio).toInt(), true)
    } catch (_: Exception) {
        null
    }
}
