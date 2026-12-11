package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MayaRoutes
import com.example.ui.theme.LocalMayaColors

data class SidebarMenuItem(
    val title: String,
    val route: String,
    val icon: ImageVector,
    val category: String,
    val badge: String? = null
)

private val SIDEBAR_ITEMS = listOf(
    SidebarMenuItem("Home", MayaRoutes.HOME, Icons.Filled.Home, "Core"),
    SidebarMenuItem("Maya Home", MayaRoutes.HOME, Icons.Filled.AutoAwesome, "Core"),

    SidebarMenuItem("Markets", MayaRoutes.MARKETS, Icons.Filled.ShowChart, "AI Workspaces"),
    SidebarMenuItem("Marketing", MayaRoutes.MARKETING, Icons.Filled.Campaign, "AI Workspaces"),
    SidebarMenuItem("Documents", MayaRoutes.DOCUMENTS, Icons.Filled.Description, "AI Workspaces"),
    SidebarMenuItem("My Photos", MayaRoutes.MY_PHOTOS, Icons.Filled.PhotoLibrary, "AI Workspaces"),
    SidebarMenuItem("Website / Coding", MayaRoutes.CODING, Icons.Filled.Code, "AI Workspaces"),
    SidebarMenuItem("Terminal", MayaRoutes.TERMINAL, Icons.Filled.Terminal, "AI Workspaces"),

    SidebarMenuItem("Maya Rules", MayaRoutes.MAYA_RULES, Icons.AutoMirrored.Filled.Rule, "System & Rules"),
    SidebarMenuItem("PC ↔ Phone", MayaRoutes.PC_PHONE, Icons.Filled.Devices, "System & Rules"),
    SidebarMenuItem("Notifications", MayaRoutes.NOTIFICATIONS, Icons.Filled.Notifications, "System & Rules"),
    SidebarMenuItem("Accessibility", MayaRoutes.ACCESSIBILITY, Icons.Filled.AccessibilityNew, "System & Rules"),
    SidebarMenuItem("Settings", MayaRoutes.SETTINGS, Icons.Filled.Settings, "System & Rules"),
    SidebarMenuItem("Privacy Policy", MayaRoutes.PRIVACY_POLICY, Icons.Filled.PrivacyTip, "Account & Info"),
    SidebarMenuItem("About", MayaRoutes.ABOUT, Icons.Filled.Info, "Account & Info")
)

@Composable
fun MayaSidebarDrawer(
    currentRoute: String?,
    unreadNotifications: Int,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredItems = remember(searchQuery) {
        if (searchQuery.isBlank()) SIDEBAR_ITEMS
        else SIDEBAR_ITEMS.filter {
            it.title.contains(searchQuery.trim(), ignoreCase = true) ||
                it.category.contains(searchQuery.trim(), ignoreCase = true)
        }
    }
    val grouped = remember(filteredItems) { filteredItems.groupBy { it.category } }

    Column(
        modifier = modifier
            .width(308.dp)
            .fillMaxHeight()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        mayaColors.drawerTop,
                        mayaColors.drawerMid,
                        mayaColors.drawerBottom
                    )
                )
            )
            .border(width = 1.dp, color = mayaColors.glassBorder)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Sidebar Header: Maya Logo + Title + Subtitle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(mayaColors.cyanGlow, mayaColors.cobaltAccent)
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "M",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (mayaColors.isLight) Color.White else Color(0xFF030D24)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Maya",
                    style = MaterialTheme.typography.headlineMedium,
                    color = mayaColors.textPrimary
                )
                Text(
                    text = "3D AI Companion",
                    style = MaterialTheme.typography.bodySmall,
                    color = mayaColors.cyanGlow
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Search Settings / Tools bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    "Search Settings & Tools...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mayaColors.textMuted
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "Search settings",
                    tint = mayaColors.cyanGlow
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = mayaColors.cyanGlow,
                unfocusedBorderColor = mayaColors.glassBorder,
                focusedContainerColor = mayaColors.glassFill,
                unfocusedContainerColor = mayaColors.glassSoft,
                focusedTextColor = mayaColors.textPrimary,
                unfocusedTextColor = mayaColors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_search_input")
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = mayaColors.glassBorder.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            grouped.forEach { (category, items) ->
                item(key = "cat_$category") {
                    Text(
                        text = category.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = mayaColors.textMuted,
                        modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 4.dp)
                    )
                }
                items(items, key = { "${it.category}_${it.title}" }) { item ->
                    val isSelected = currentRoute == item.route && item.title != "Maya Home"
                    val dynamicBadge = when {
                        item.route == MayaRoutes.NOTIFICATIONS && unreadNotifications > 0 ->
                            unreadNotifications.toString()
                        else -> item.badge
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("sidebar_item_${item.title.lowercase().replace(" ", "_")}")
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(mayaColors.cyanGlow.copy(alpha = if (mayaColors.isLight) 0.14f else 0.16f))
                                        .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                } else {
                                    Modifier
                                        .background(if (mayaColors.isLight) mayaColors.drawerCardFill else Color.Transparent)
                                }
                            )
                            .clickable { onSelectRoute(item.route) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = if (isSelected) mayaColors.cobaltAccent else mayaColors.electricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) mayaColors.textPrimary else mayaColors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        if (dynamicBadge != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(mayaColors.cyanGlow.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = dynamicBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.cyanGlow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
