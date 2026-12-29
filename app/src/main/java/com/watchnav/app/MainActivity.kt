package com.watchnav.app

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.watchnav.app.bluetooth.WatchBleClient

class MainActivity : ComponentActivity() {
    private lateinit var compass: CompassSensor
    private var listenerEnabled by mutableStateOf(false)
    private var alertsEnabled by mutableStateOf(false)
    private var appearance by mutableStateOf(Appearance.SYSTEM)
    private var wearSharing by mutableStateOf(false)
    private var watchProfile by mutableStateOf(WatchProfile.GENERIC)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        compass = CompassSensor(this)
        wearSharing = WearBridge.enabled(this)
        watchProfile = WatchProfile.read(this)
        AppUpdater.check(this, automatic = true)
        val prefs = getSharedPreferences("appearance", MODE_PRIVATE)
        appearance = Appearance.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: Appearance.SYSTEM
        setContent {
            val nav by WatchNotificationBridge.navigation.collectAsState()
            val mapsListenerConnected by WatchNotificationBridge.connected.collectAsState()
            val mapsDiagnostic by WatchNotificationBridge.diagnostic.collectAsState()
            val heading by compass.heading.collectAsState()
            val ble by WatchBleClient.state.collectAsState()
            val wearStatus by WearBridge.status.collectAsState()
            val updateState by AppUpdater.state.collectAsState()
            var showSettings by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = showSettings) { showSettings = false }
            val dashboardScroll = rememberScrollState()
            val settingsScroll = rememberScrollState()
            var showNotificationGuide by remember { mutableStateOf(false) }
            if (showNotificationGuide) WatchNotificationGuide(watchProfile) { showNotificationGuide = false }
            val bluetoothPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
                if (grants.values.all { it }) WatchBleClient.scan(this)
            }
            val connectedPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                WatchBleClient.findConnected(this)
            }
            val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                refreshPermissions()
                if (granted) NavigationAlerts.update(this, WatchNotificationBridge.navigation.value)
            }
            WatchNavTheme(appearance) {
                val dark = when (appearance) {
                    Appearance.SYSTEM -> isSystemInDarkTheme()
                    Appearance.LIGHT -> false
                    Appearance.DARK -> true
                }
                val barColor = MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
                    window.statusBarColor = barColor
                    window.navigationBarColor = barColor
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(if (showSettings) settingsScroll else dashboardScroll)
                            .windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (!showSettings) Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.watchnav_mark), "WatchNav logo",
                                Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("WatchNav", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("Navigation for your watch", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BadgedBox(badge = {
                                if (updateState.phase == AppUpdater.Phase.AVAILABLE) Badge()
                            }) {
                                FilledTonalIconButton(onClick = { showSettings = true }) { WatchGlyph("settings", "Settings") }
                            }
                        }
                        if (showSettings) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(onClick = { showSettings = false }) { Text("← Back") }
                                Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            SettingsSection("Appearance", "System, light or dark theme", "appearance") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Appearance.entries.forEach { mode ->
                                            FilterChip(selected = appearance == mode, onClick = {
                                                appearance = mode
                                                prefs.edit().putString("mode", mode.name).apply()
                                            }, label = { Text(mode.label) })
                                        }
                                    }
                            }
                        } else {
                            NavigationPreview(nav)
                            if (nav == null) {
                                Button(onClick = { openMaps() }, modifier = Modifier.fillMaxWidth()) { Text("Open Google Maps") }
                            }
                            Instruments(heading, compass.available, nav)
                            if (!listenerEnabled || !mapsListenerConnected) {
                                OutlinedButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Set up Google Maps connection")
                                }
                            }
                        }
                        if (showSettings) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Watch setup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            SettingsSection("Google Maps", "Connection and diagnostics", "maps") {
                            Card(shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Google Maps connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(when {
                                        !listenerEnabled -> "Notification access is required"
                                        !mapsListenerConnected -> "Listener disconnected"
                                        nav != null -> "Receiving navigation guidance"
                                        else -> "Connected · Waiting for navigation"
                                    }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                    Text(mapsDiagnostic, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(onClick = {
                                            openMaps()
                                        }) { Text("Open Maps") }
                                        if (listenerEnabled && !mapsListenerConnected) {
                                            OutlinedButton(onClick = {
                                                requestMapsReconnect()
                                                Toast.makeText(this@MainActivity, "Reconnect requested. Check notification access if it stays disconnected.", Toast.LENGTH_LONG).show()
                                            }) { Text("Reconnect") }
                                        }
                                    }
                                    if (!mapsListenerConnected) {
                                        Text("In Android notification access, turn WatchNav on. If it is already on, turn it off and on again.",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        OutlinedButton(onClick = {
                                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                        }) { Text("Notification access") }
                                        if (Build.VERSION.SDK_INT >= 33) {
                                            Text("For sideloaded apps, Android may require Allow restricted settings in App info → More.",
                                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            TextButton(onClick = {
                                                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                                            }) { Text("Open app info") }
                                        }
                                    }
                                }
                            }
                            }
                            SettingsSection("Wear OS", "Companion and sharing", "watch") {
                            SetupCard("Wear OS companion", "Install the WatchNav companion APK on your paired Wear OS watch.",
                                "appearance", "Check", wearStatus) { WearBridge.check(this@MainActivity) }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Share navigation with Wear OS", Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = wearSharing, onCheckedChange = {
                                    wearSharing = it
                                    WearBridge.setEnabled(this@MainActivity, it, WatchNotificationBridge.navigation.value)
                                })
                            }
                            OutlinedButton(onClick = { WearBridge.preview(this@MainActivity) },
                                enabled = wearStatus == "Wear OS companion reachable") { Text("Send watch preview") }
                            }
                            SettingsSection("Watch profile", watchProfile.label, "bell") {
                                Text("Choose a watch to format navigation alerts for its companion app.",
                                    style = MaterialTheme.typography.bodyMedium)
                                WatchProfile.entries.forEach { profile ->
                                    FilterChip(selected = watchProfile == profile, onClick = {
                                        watchProfile = profile
                                        WatchProfile.save(this@MainActivity, profile)
                                        NavigationAlerts.update(this@MainActivity, WatchNotificationBridge.navigation.value, force = true)
                                    }, label = { Text(profile.label) })
                                }
                                if (watchProfile != WatchProfile.GENERIC) {
                                    Text("Use ${watchProfile.companion} to mirror WatchNav notifications. This profile does not install a watch app or pair over Bluetooth.",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { showNotificationGuide = true }) { Text("Open watch setup guide") }
                            }
                            SettingsSection("Notifications", "Permissions, mirroring and tests", "bell") {
                            SetupCard("Notifications", "Mirror navigation through your watch companion app.",
                                "bell", if (alertsEnabled && listenerEnabled) "Ready" else "Set up",
                                if (alertsEnabled && listenerEnabled) "Enabled" else "Permission required") {
                                if (!listenerEnabled) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                else if (Build.VERSION.SDK_INT >= 33 && !alertsEnabled)
                                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                            if (listenerEnabled && !alertsEnabled && Build.VERSION.SDK_INT < 33) {
                                Text("Enable WatchNav notifications in Android app settings.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Enable WatchNav in your watch companion app to receive mirrored alerts.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { showNotificationGuide = true }) {
                                Text("Hide Google Maps on watch")
                            }
                            OutlinedButton(onClick = {
                                val sent = NavigationAlerts.test(this@MainActivity)
                                Toast.makeText(this@MainActivity,
                                    if (sent) "Test alert sent. Check your watch." else "Enable notifications first.",
                                    Toast.LENGTH_LONG).show()
                            }, enabled = alertsEnabled) { Text("Send test alert") }
                            }
                            SettingsSection("Bluetooth", "Scan or pick a connected device", "bluetooth") {
                            SetupCard("Direct Bluetooth", "Connect to a device with the WatchNav BLE service.",
                                "bluetooth", if (ble.status.startsWith("Connected to")) "Connected" else "Scan",
                                ble.status) { bluetoothPermission.launch(WatchBleClient.permissions()) }
                            if (ble.status.startsWith("Connected to") || ble.status == "Connecting" || ble.status == "Discovering services") {
                                OutlinedButton(onClick = { WatchBleClient.disconnect() }) { Text("Disconnect") }
                            }
                            OutlinedButton(onClick = { connectedPermission.launch(WatchBleClient.permissions()) }) {
                                Text("Show connected devices")
                            }
                            ble.connected?.let { connected ->
                                if (connected.isEmpty()) Text("No connected BLE devices found. Connect your watch in its companion app, then try again.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                BluetoothResults(connected, scanning = false, title = "Connected devices") { device ->
                                    WatchBleClient.connect(this@MainActivity, device.address)
                                }
                            }
                            BluetoothResults(ble.devices, ble.scanning) { device ->
                                WatchBleClient.connect(this@MainActivity, device.address)
                            }
                            }
                        }
                        SettingsSection("App updates", updateState.message, "updates") {
                            UpdateCard(this@MainActivity, updateState)
                        }
                        Text("WATCHNAV  /  0.5.8", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        if (listenerEnabled && !WatchNotificationBridge.connected.value) {
            Handler(Looper.getMainLooper()).postDelayed({
                if (!isFinishing && listenerEnabled && !WatchNotificationBridge.connected.value) requestMapsReconnect()
            }, 750)
        }
        WearBridge.check(this)
        @Suppress("DEPRECATION")
        run { compass.displayRotation = windowManager.defaultDisplay.rotation }
        compass.start()
    }

    override fun onPause() {
        compass.stop()
        super.onPause()
    }

    private fun refreshPermissions() {
        val component = ComponentName(this, NavigationListener::class.java)
        listenerEnabled = if (Build.VERSION.SDK_INT >= 27) {
            getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(component)
        } else {
            val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
            enabled.split(':').any { ComponentName.unflattenFromString(it) == component }
        }
        alertsEnabled = getSystemService(NotificationManager::class.java).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }

    private fun requestMapsReconnect() {
        try {
            NotificationListenerService.requestRebind(ComponentName(this, NavigationListener::class.java))
        } catch (_: SecurityException) {
            WatchNotificationBridge.setDiagnostic("Android denied notification listener access")
        }
    }

    private fun openMaps() {
        val launch = packageManager.getLaunchIntentForPackage(NavigationParser.MAPS_PACKAGE)
        if (launch != null) startActivity(launch)
        else Toast.makeText(this, "Google Maps is not installed", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun SettingsSection(title: String, summary: String, icon: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Card(shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column {
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center) {
                    WatchGlyph(icon, null, MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (expanded) "▴" else "▾", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge)
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content)
            }
        }
    }
}

@Composable
private fun SetupCard(title: String, description: String, icon: String, action: String, status: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    WatchGlyph(icon, null, MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(status, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(action)
                }
            }
        }
    }
}
