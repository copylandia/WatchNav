package com.watchnav.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WatchNotificationGuide(profile: WatchProfile = WatchProfile.GENERIC, onDismiss: () -> Unit) {
    var platform by remember { mutableStateOf(if (profile == WatchProfile.GENERIC) "Mi Fitness" else profile.companion) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watch notification setup") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Keep Google Maps notifications enabled on your phone so WatchNav can read directions.")
                listOf("Mi Fitness", "GloryFit", "Wear OS", "Other watches").forEach { option ->
                    FilterChip(selected = platform == option, onClick = { platform = option }, label = { Text(option) })
                }
                val steps = when (platform) {
                    "Mi Fitness" -> listOf(
                        "Open Mi Fitness → Device → Notifications and calls → App notifications.",
                        "Choose Custom notifications or select individual apps.",
                        "Turn Google Maps off and WatchNav on."
                    )
                    "GloryFit" -> listOf(
                        "Pair the Huafit Q5 in GloryFit first.",
                        "Open the device's app reminders or notification settings. Menu names can vary.",
                        "Enable WatchNav and disable Google Maps mirroring if individual app controls are available."
                    )
                    "Wear OS" -> listOf(
                        "Open your watch's companion app or notification settings.",
                        "Block Google Maps notifications on the watch.",
                        "Install the WatchNav Wear OS APK and enable Share navigation with Wear OS in WatchNav."
                    )
                    else -> listOf(
                        "Open your watch's companion app.",
                        "Find app notification or mirroring settings.",
                        "Disable Google Maps and enable WatchNav if individual app controls are available."
                    )
                }
                steps.forEachIndexed { index, step ->
                    Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Use Send test alert to check notification mirroring. Wear OS users can also use Send watch preview.",
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text("WatchNav cannot change another app's watch settings automatically.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
