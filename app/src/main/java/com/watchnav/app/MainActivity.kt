package com.watchnav.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val nav by WatchNotificationBridge.navigation.collectAsState()
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("WatchNav", style = MaterialTheme.typography.headlineLarge)
                        Text("Navigation notification monitor")
                        Button(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                            Text("Enable notification access")
                        }
                        Text("Start navigation in Google Maps after granting access.")
                        Text(nav?.instruction ?: "Waiting for navigation", style = MaterialTheme.typography.headlineSmall)
                        nav?.let { Text(it.detail) }
                        Text("Watch mirroring requires a compatible companion app with notification access.")
                    }
                }
            }
        }
    }
}
