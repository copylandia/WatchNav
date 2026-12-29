package com.watchnav.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.watchnav.app.bluetooth.WatchBleClient

internal const val BLUETOOTH_PAGE_SIZE = 5

internal fun bluetoothPageCount(total: Int): Int =
    if (total <= 0) 0 else (total - 1) / BLUETOOTH_PAGE_SIZE + 1

@Composable
fun BluetoothResults(
    devices: List<WatchBleClient.Device>,
    scanning: Boolean,
    title: String = "Nearby devices",
    onConnect: (WatchBleClient.Device) -> Unit
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val count = bluetoothPageCount(devices.size)
    val current = page.coerceIn(0, (count - 1).coerceAtLeast(0))
    LaunchedEffect(scanning) { if (scanning) page = 0 }
    LaunchedEffect(current) { if (page != current) page = current }
    if (devices.isEmpty()) {
        if (scanning) Text("Looking for nearby devices…", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$title · ${devices.size} found", style = MaterialTheme.typography.labelLarge)
        val start = current * BLUETOOTH_PAGE_SIZE
        devices.subList(start, minOf(start + BLUETOOTH_PAGE_SIZE, devices.size)).forEach { device ->
            OutlinedButton(onClick = { onConnect(device) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth()) {
                    Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(device.address, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (count > 1) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { page = current - 1 }, enabled = current > 0) { Text("Previous") }
                Text("Page ${current + 1} of $count", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { page = current + 1 }, enabled = current + 1 < count) { Text("Next") }
            }
        }
    }
}
