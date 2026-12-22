package com.watchnav.app

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Synchronizes guidance with the WatchNav Wear OS companion. */
object WearBridge {
    private val mutableStatus = MutableStateFlow("Check your Wear OS watch")
    val status = mutableStatus.asStateFlow()
    private const val CAPABILITY = "watchnav_companion"
    private const val PREFS = "wear_sharing"

    fun enabled(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getBoolean("enabled", false)

    fun setEnabled(context: Context, enabled: Boolean, current: NavigationData?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply()
        if (enabled) publish(context, current) else publishData(context, null)
    }

    fun check(context: Context) {
        val app = context.applicationContext
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app) != ConnectionResult.SUCCESS) {
            mutableStatus.value = "Google Play services unavailable"
            return
        }
        mutableStatus.value = "Checking watch…"
        Wearable.getCapabilityClient(app).getCapability(CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener { info ->
                mutableStatus.value = if (info.nodes.isEmpty()) "Companion not reachable" else "Wear OS companion reachable"
            }.addOnFailureListener { mutableStatus.value = "Could not check Wear OS connection" }
    }

    fun publish(context: Context, data: NavigationData?) {
        if (!enabled(context)) return
        publishData(context, data)
    }

    private fun publishData(context: Context, data: NavigationData?) {
        val app = context.applicationContext
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app) != ConnectionResult.SUCCESS) return
        val request = PutDataMapRequest.create("/watchnav/navigation")
        request.dataMap.apply {
            putBoolean("active", data != null)
            putString("instruction", data?.instruction.orEmpty())
            putString("detail", data?.detail.orEmpty())
            putString("maneuver", data?.maneuver ?: "unknown")
            putString("distance", data?.distance.orEmpty())
            putString("eta", data?.eta.orEmpty())
            putLong("updated", System.currentTimeMillis())
        }
        request.setUrgent()
        Wearable.getDataClient(app).putDataItem(request.asPutDataRequest())
    }

    fun preview(context: Context) {
        val app = context.applicationContext
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app) != ConnectionResult.SUCCESS) {
            mutableStatus.value = "Google Play services unavailable"
            return
        }
        val request = PutDataMapRequest.create("/watchnav/preview")
        request.dataMap.apply {
            putString("instruction", "Turn left")
            putString("detail", "WatchNav preview")
            putString("maneuver", "left")
            putString("distance", "200 m")
            putString("eta", "")
            putLong("updated", System.currentTimeMillis())
        }
        request.setUrgent()
        Wearable.getDataClient(app).putDataItem(request.asPutDataRequest())
            .addOnSuccessListener { mutableStatus.value = "Preview queued for watch" }
            .addOnFailureListener { mutableStatus.value = "Could not send preview" }
    }
}
