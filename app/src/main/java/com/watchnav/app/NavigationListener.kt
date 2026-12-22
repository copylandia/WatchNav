package com.watchnav.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification

class NavigationListener : NotificationListenerService() {
    private var activeKey: String? = null
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n = sbn.notification
        if (n.category != Notification.CATEGORY_NAVIGATION) return
        val data = NavigationParser.parse(sbn.packageName,
            n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
        if (data != null) {
            activeKey = sbn.key
            WatchNotificationBridge.update(data)
        }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.key == activeKey) {
            activeKey = null
            WatchNotificationBridge.update(null)
        }
    }
    override fun onListenerDisconnected() {
        activeKey = null
        WatchNotificationBridge.update(null)
    }
}
