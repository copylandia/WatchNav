package com.watchnav.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.watchnav.app.bluetooth.WatchBleClient

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val nav by WatchNotificationBridge.navigation.collectAsState()
            val ble by WatchBleClient.state.collectAsState()
            val bluetoothPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
                if (grants.values.all { it }) WatchBleClient.scan(this)
            }
            val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) NavigationAlerts.update(this, WatchNotificationBridge.navigation.value)
            }
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("WatchNav", style = MaterialTheme.typography.headlineLarge)
                        Text("Navigation", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                            Text("Enable notification access")
                        }
                        Text(nav?.instruction ?: "Waiting for Google Maps navigation", style = MaterialTheme.typography.headlineSmall)
                        nav?.let { Text(it.detail) }
                        HorizontalDivider()
                        Text("Notification mirroring", style = MaterialTheme.typography.titleLarge)
                        Text("Enable WatchNav notifications in your watch companion app to mirror navigation alerts.")
                        if (Build.VERSION.SDK_INT >= 33) {
                            OutlinedButton(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Allow alerts")
                            }
                        }
                        HorizontalDivider()
                        Text("Direct Bluetooth", style = MaterialTheme.typography.titleLarge)
                        Text("Requires a watch with the WatchNav BLE service.")
                        Text(ble.status)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { bluetoothPermission.launch(WatchBleClient.permissions()) }, enabled = !ble.scanning) {
                                Text("Scan")
                            }
                            OutlinedButton(onClick = { WatchBleClient.stopScan(); WatchBleClient.disconnect() }) {
                                Text("Disconnect")
                            }
                        }
                        ble.devices.forEach { device ->
                            OutlinedButton(onClick = { WatchBleClient.connect(this@MainActivity, device.address) }) {
                                Text("${device.name} · ${device.address}")
                            }
                        }
                    }
                }
            }
        }
    }
}
