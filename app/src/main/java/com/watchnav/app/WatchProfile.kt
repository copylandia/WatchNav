package com.watchnav.app

import android.content.Context

enum class WatchProfile(val label: String, val companion: String) {
    GENERIC("Other watch", "Other watches"),
    MI_BAND_9_ACTIVE("Xiaomi Smart Band 9 Active", "Mi Fitness"),
    HUAFIT_Q5("Huafit Q5", "GloryFit");

    companion object {
        fun read(context: Context): WatchProfile {
            val name = context.getSharedPreferences("watch_profile", Context.MODE_PRIVATE).getString("selected", null)
            return entries.firstOrNull { it.name == name } ?: GENERIC
        }

        fun save(context: Context, profile: WatchProfile) {
            context.getSharedPreferences("watch_profile", Context.MODE_PRIVATE).edit()
                .putString("selected", profile.name).apply()
        }
    }
}

data class AlertText(val title: String, val body: String)

object WatchAlertFormatter {
    fun format(data: NavigationData, profile: WatchProfile): AlertText {
        if (profile == WatchProfile.GENERIC) return AlertText(data.instruction, data.detail)
        val heading = data.instruction.trim()
        val detail = data.detail.trim()
        val distance = data.distance?.trim()?.takeIf { it.isNotEmpty() }
        val maneuver = when (data.maneuver) {
            "left" -> "Turn left"
            "right" -> "Turn right"
            "uturn" -> "Make a U-turn"
            "straight" -> "Continue straight"
            else -> null
        }
        // Keep the original instruction whenever it contains more specific guidance.
        val title = if (heading.isBlank() || heading == distance) maneuver ?: heading.ifBlank { "Navigation" } else heading
        val suffix = distance?.takeUnless { title.contains(it, ignoreCase = true) }
        val compactTitle = listOfNotNull(title, suffix).joinToString(" · ")
        val body = listOf(heading.takeUnless { it == title || it == distance || it.isBlank() }, detail.takeIf { it.isNotBlank() && it != distance && it != title })
            .filterNotNull().distinct().joinToString(" · ")
        return AlertText(compactTitle, body)
    }
}
