package com.watchnav.wear

import android.Manifest
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class WatchActivity : ComponentActivity() {
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private var tick by mutableLongStateOf(0L)
    private var revision by mutableIntStateOf(0)
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
    private val clock = object : Runnable {
        override fun run() { tick = System.currentTimeMillis(); handler.postDelayed(this, 5000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("guidance", MODE_PRIVATE)
        setContent {
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            val state = remember(revision, tick) { readGuidance() }
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF65F0CE), background = Color(0xFF102B3A))) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF102B3A)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                        Text("WATCHNAV", color = Color(0xFF65F0CE), style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold)
                        if (state == null) {
                            Text("Waiting for route", color = Color.White, textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium)
                            Text("Start navigation on your phone.", color = Color(0xFFBBD5D5),
                                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Box(Modifier.size(58.dp).clip(CircleShape).background(Color(0xFF65F0CE)),
                                contentAlignment = Alignment.Center) {
                                Text(when (state.maneuver) {
                                    "left" -> "←"
                                    "right" -> "→"
                                    "uturn" -> "↶"
                                    "straight" -> "↑"
                                    else -> "➤"
                                }, color = Color(0xFF102B3A), style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold)
                            }
                            Text(state.instruction, color = Color.White, textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (state.distance.isNotBlank()) Text(state.distance, color = Color(0xFF65F0CE),
                                style = MaterialTheme.typography.titleMedium)
                            if (state.eta.isNotBlank()) Text("Arrival ${state.eta}", color = Color(0xFFBBD5D5),
                                style = MaterialTheme.typography.bodySmall)
                            if (state.preview) Text("Preview", color = Color(0xFFBBD5D5), style = MaterialTheme.typography.labelSmall)
                        }
                        if (Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            TextButton(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text("Enable alerts")
                            }
                        }
                    }
                }
            }
        }
    }

    private data class Guidance(val instruction: String, val maneuver: String, val distance: String, val eta: String, val preview: Boolean)
    private fun readGuidance(): Guidance? {
        val previewTime = prefs.getLong("preview_updated", 0)
        val navTime = prefs.getLong("nav_updated", 0)
        val now = System.currentTimeMillis()
        val preview = previewTime > navTime && now - previewTime in 0..60000
        val prefix = if (preview) "preview_" else "nav_"
        if (!prefs.getBoolean(prefix + "active", false)) return null
        // Avoid presenting an old route as current after a disconnected phone.
        if (!preview && now - navTime !in 0..600000) return null
        return Guidance(prefs.getString(prefix + "instruction", "").orEmpty(),
            prefs.getString(prefix + "maneuver", "unknown").orEmpty(),
            prefs.getString(prefix + "distance", "").orEmpty(),
            prefs.getString(prefix + "eta", "").orEmpty(), preview)
    }
    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(listener)
        revision++
        handler.post(clock)
    }
    override fun onStop() {
        handler.removeCallbacks(clock)
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        super.onStop()
    }
}
