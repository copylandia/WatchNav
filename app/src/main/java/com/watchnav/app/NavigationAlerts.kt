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

    fun update(context: Context, data: NavigationData?, force: Boolean = false) {
        if (!force && data == last) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (data == null) {
            last = null
            manager.cancel(ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        last = data
        ensureChannel(manager)
        val intent = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alert = WatchAlertFormatter.format(data, WatchProfile.read(context))
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.watchnav_notification)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setCategory(Notification.CATEGORY_NAVIGATION)
            .setContentIntent(intent)
            .setOnlyAlertOnce(false)
        try { manager.notify(ID, builder.build()) } catch (_: SecurityException) { }
    }

    private fun ensureChannel(manager: NotificationManager) {
        val channel = NotificationChannel(CHANNEL, "Navigation alerts", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "Navigation instructions for compatible watch companion apps"
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)
    }

    fun test(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        ensureChannel(manager)
        val intent = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val profile = WatchProfile.read(context)
        val alert = if (profile == WatchProfile.GENERIC) AlertText("WatchNav test alert", "Your watch can mirror this navigation alert.")
            else WatchAlertFormatter.format(NavigationData("Test: Turn left", "Turn left onto Main Street", "test", "left", "200 m"), profile)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.watchnav_notification)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        return try { manager.notify(4102, notification); true } catch (_: SecurityException) { false }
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
