package com.watchnav.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject

object NavigationAlerts {
    private const val CHANNEL = "navigation_alerts"
    private const val ID = 4101
    private var last: NavigationData? = null

    fun update(context: Context, data: NavigationData?) {
        if (data == last) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (data == null) {
            last = null
            manager.cancel(ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        last = data
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Navigation alerts", NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = "Navigation instructions for compatible watch companion apps"
            channel.enableVibration(true)
            manager.createNotificationChannel(channel)
        }
        val intent = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(data.instruction)
            .setContentText(data.detail)
            .setCategory(Notification.CATEGORY_NAVIGATION)
            .setContentIntent(intent)
            .setOnlyAlertOnce(false)
        try { manager.notify(ID, builder.build()) } catch (_: SecurityException) { }
    }

    fun encode(data: NavigationData?): String = JSONObject().apply {
        put("active", data != null)
        if (data != null) {
            put("instruction", data.instruction)
            put("detail", data.detail)
            put("maneuver", data.maneuver)
            put("distance", data.distance ?: JSONObject.NULL)
            put("eta", data.eta ?: JSONObject.NULL)
        }
    }.toString()
}
