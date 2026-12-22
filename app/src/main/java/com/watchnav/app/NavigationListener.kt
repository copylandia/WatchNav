package com.watchnav.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.watchnav.app.bluetooth.WatchBleClient

class NavigationListener : NotificationListenerService() {
    private var activeKey: String? = null

    override fun onListenerConnected() {
        WatchNotificationBridge.setConnected(true)
        recover()
    }

    private fun parse(sbn: StatusBarNotification): NavigationData? {
        if (sbn.packageName != NavigationParser.MAPS_PACKAGE) return null
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        return try {
            val extras = n.extras
            fun text(key: String) = extras.getCharSequence(key)?.toString()
            NavigationParser.parse(
                sbn.packageName, text(Notification.EXTRA_TITLE), text(Notification.EXTRA_TEXT),
                text(Notification.EXTRA_TITLE_BIG), text(Notification.EXTRA_BIG_TEXT),
                extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.map { it.toString() }.orEmpty(),
                text(Notification.EXTRA_SUB_TEXT), n.category == Notification.CATEGORY_NAVIGATION,
                n.flags and Notification.FLAG_ONGOING_EVENT != 0
            )
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun recover(excludedKey: String? = null) {
        val notifications = try { activeNotifications.orEmpty() } catch (_: SecurityException) { emptyArray() }
        val match = notifications.asSequence()
            .filter { it.key != excludedKey && it.packageName == NavigationParser.MAPS_PACKAGE }
            .sortedByDescending { it.postTime }
            .mapNotNull { sbn -> parse(sbn)?.let { sbn.key to it } }
            .firstOrNull()
        activeKey = match?.first
        publish(match?.second)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != NavigationParser.MAPS_PACKAGE) return
        val data = parse(sbn)
        if (data != null) {
            activeKey = sbn.key
            publish(data)
        } else if (sbn.key == activeKey) recover(sbn.key)
    }

    private fun publish(data: NavigationData?) {
        if (WatchNotificationBridge.navigation.value == data) return
        WatchNotificationBridge.update(data)
        NavigationAlerts.update(this, data)
        WatchBleClient.send(NavigationAlerts.encode(data))
        WearBridge.publish(this, data)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.key == activeKey) recover(sbn.key)
    }

    override fun onListenerDisconnected() {
        WatchNotificationBridge.setConnected(false)
        activeKey = null
        publish(null)
    }
}
