package com.watchnav.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun UpdateCard(context: Context, state: AppUpdater.State) {
    Card(shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("App updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
            when (state.phase) {
                AppUpdater.Phase.CHECKING -> LinearProgressIndicator(Modifier.fillMaxWidth())
                AppUpdater.Phase.DOWNLOADING -> {
                    LinearProgressIndicator(progress = { state.progress / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("${state.progress}%", style = MaterialTheme.typography.labelSmall)
                }
                AppUpdater.Phase.AVAILABLE -> Button(onClick = { AppUpdater.download(context) }) { Text("Download update") }
                AppUpdater.Phase.READY -> {
                    Text("The APK signature and checksum have been verified. Android will ask you to approve installation.",
                        style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { AppUpdater.install(context) }) { Text("Install update") }
                }
                else -> OutlinedButton(onClick = { AppUpdater.check(context) }) { Text("Check for updates") }
            }
        }
    }
}
