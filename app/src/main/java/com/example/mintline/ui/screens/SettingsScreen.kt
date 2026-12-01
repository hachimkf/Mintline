package com.example.mintline.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mintline.theme.Mint
import com.example.mintline.theme.ThemeMode
import com.example.mintline.ui.components.MintlineLogo
import com.example.mintline.ui.components.SectionHeader
import com.example.mintline.ui.components.bouncyClickable
import com.example.mintline.ui.components.floatingCard

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    refreshIntervalSec: Int,
    onSelectRefreshInterval: (Int) -> Unit,
    reducedMotion: Boolean,
    onToggleReducedMotion: (Boolean) -> Unit,
    lastUpdatedText: String,
    onClearFavorites: () -> Unit,
    modifier: Modifier = Modifier,
    onEditFavorites: () -> Unit = {},
    matchNotificationsEnabled: Boolean = true,
    onToggleMatchNotifications: (Boolean) -> Unit = {},
    timeZoneLabel: String = "",
    isCustomTimeZone: Boolean = false,
    onCycleTimeZone: () -> Unit = {},
    onResetTimeZone: () -> Unit = {},
    appVersion: String = "",
    updateLabel: String? = null,
    onCheckUpdates: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scheme = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = scheme.onSurface,
                modifier = Modifier.padding(bottom = 10.dp))
        }
        item { SettingsLabel("Appearance") }
        item {
            SettingsGroup {
                Text("Theme", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))
                SlidingSegmented(
                    options = listOf(
                        Triple(ThemeMode.SYSTEM, "Auto", Icons.Default.PhoneAndroid),
                        Triple(ThemeMode.LIGHT, "Light", Icons.Default.LightMode),
                        Triple(ThemeMode.DARK, "Dark", Icons.Default.DarkMode)),
                    selected = themeMode, onSelect = onSelectThemeMode)
                Spacer(Modifier.height(8.dp))
                SettingsDivider()
                SettingsRow(Icons.Default.Animation, "Reduce motion", onClick = { onToggleReducedMotion(!reducedMotion) }) {
                    Switch(checked = reducedMotion, onCheckedChange = onToggleReducedMotion)
                }
            }
        }
        item { SettingsLabel("Matchday") }
        item {
            SettingsGroup {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Score refresh", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                    Text(lastUpdatedText, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
                SlidingSegmented(options = listOf(Triple(15, "15s", null), Triple(30, "30s", null), Triple(60, "60s", null), Triple(0, "Manual", null)),
                    selected = refreshIntervalSec, onSelect = onSelectRefreshInterval)
                Spacer(Modifier.height(8.dp))
                SettingsDivider()
                SettingsRow(Icons.Default.Notifications, "Kickoff alerts", "15 minutes before", { onToggleMatchNotifications(!matchNotificationsEnabled) }) {
                    Switch(checked = matchNotificationsEnabled, onCheckedChange = onToggleMatchNotifications)
                }
                if (matchNotificationsEnabled && android.os.Build.VERSION.SDK_INT >= 31) {
                    SettingsDivider()
                    SettingsRow(Icons.Default.Schedule, "Alert timing", onClick = {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            android.net.Uri.parse("package:${context.packageName}")))
                    }) {
                        val precise = context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
                        Text(if (precise) "Precise" else "Allow", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                    }
                }
                SettingsDivider()
                SettingsRow(Icons.Default.Schedule, "Time zone", timeZoneLabel.ifBlank { "Device time" }, onCycleTimeZone) {
                    if (isCustomTimeZone) Text("Reset", color = scheme.primary, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.bouncyClickable(onClick = onResetTimeZone).padding(8.dp))
                    else SettingsChevron()
                }
            }
        }
        item { SettingsLabel("Favourites") }
        item {
            SettingsGroup {
                SettingsRow(Icons.Default.Favorite, "Teams & competitions", onClick = onEditFavorites) { SettingsChevron() }
                SettingsDivider()
                SettingsRow(Icons.Default.Delete, "Clear saved items", onClick = onClearFavorites) { SettingsChevron() }
            }
        }
        item { SettingsLabel("App") }
        item {
            SettingsGroup {
                SettingsRow(Icons.Default.SystemUpdate, "Mintline $appVersion", updateLabel ?: "Check for updates", onCheckUpdates) {
                    SettingsChevron()
                }
            }
        }
        item { Text("Powered by EasySoccerData", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp)) }
    }
}

@Composable
private fun SettingsLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp))
}

@Composable
private fun SettingsGroup(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().floatingCard(shape = RoundedCornerShape(24.dp)).padding(horizontal = 14.dp), content = content)
}

@Composable
private fun SettingsDivider() {
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
}

@Composable
private fun SettingsChevron() {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, detail: String? = null, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).bouncyClickable(pressedScale = 0.99f, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(scheme.primaryContainer.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
            detail?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant) }
        }
        trailing()
    }
}

/** Pill segmented control with a springy sliding selection. */
/** Spaced pill choices; the selected one fills in with a springy pop. */
@Composable
private fun <T> SlidingSegmented(
    options: List<Triple<T, String, ImageVector?>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        options.forEach { (value, label, icon) ->
            val sel = value == selected
            val bg by animateColorAsState(if (sel) scheme.primary else scheme.surfaceContainerHigh, label = "segBg")
            val fg by animateColorAsState(if (sel) scheme.onPrimary else scheme.onSurfaceVariant, label = "segFg")
            val pop by animateFloatAsState(
                if (sel) 1f else 0.97f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "segPop"
            )
            Row(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .graphicsLayer { scaleX = pop; scaleY = pop }
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .bouncyClickable(pressedScale = 0.92f) { onSelect(value) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
            }
        }
    }
}
