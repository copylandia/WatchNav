package com.watchnav.wear

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class NavigationDataService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val item = event.dataItem
            val path = item.uri.path
            if (path != "/watchnav/navigation" && path != "/watchnav/preview") continue
            val data = DataMapItem.fromDataItem(item).dataMap
            val preview = path == "/watchnav/preview"
            val prefs = getSharedPreferences("guidance", MODE_PRIVATE)
            val prefix = if (preview) "preview_" else "nav_"
            val oldInstruction = prefs.getString(prefix + "instruction", "")
            val active = preview || data.getBoolean("active", false)
            prefs.edit()
                .putBoolean(prefix + "active", active)
                .putString(prefix + "instruction", data.getString("instruction", ""))
                .putString(prefix + "detail", data.getString("detail", ""))
                .putString(prefix + "maneuver", data.getString("maneuver", "unknown"))
                .putString(prefix + "distance", data.getString("distance", ""))
                .putString(prefix + "eta", data.getString("eta", ""))
                .putLong(prefix + "updated", data.getLong("updated"))
                .apply()
            if (active && oldInstruction != data.getString("instruction", "")) {
                showAlert(data.getString("instruction", "Navigation"), data.getString("distance", ""), preview)
            } else if (!active && !preview) {
                getSystemService(NotificationManager::class.java).cancel(4101)
            }
        }
    }

    private fun showAlert(instruction: String, distance: String, preview: Boolean) {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val channel = NotificationChannel("guidance", "WatchNav guidance", NotificationManager.IMPORTANCE_DEFAULT)
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)
        val intent = PendingIntent.getActivity(this, 0, Intent(this, WatchActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, "guidance")
            .setSmallIcon(R.drawable.watchnav_notification)
            .setContentTitle(instruction)
            .setContentText(distance.ifBlank { "Open WatchNav for guidance" })
            .setContentIntent(intent)
            .setTimeoutAfter(if (preview) 60000L else 0L)
            .build()
        try { manager.notify(if (preview) 4102 else 4101, notification) } catch (_: SecurityException) { }
    }
}
