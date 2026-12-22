package com.watchnav.app

object NavigationParser {
    private val distancePattern = Regex("""\b\d+(?:[.,]\d+)?\s*(?:km|mi|yd|ft|m)\b""", RegexOption.IGNORE_CASE)
    private val etaPattern = Regex("""\b\d{1,2}:\d{2}\s*(?:AM|PM)?\b""", RegexOption.IGNORE_CASE)

    fun parse(packageName: String, title: String?, text: String?): NavigationData? {
        if (packageName != "com.google.android.apps.maps") return null
        val instruction = title?.trim().orEmpty()
        if (instruction.isEmpty()) return null
        val detail = text?.trim().orEmpty()
        val combined = "$instruction $detail"
        val maneuver = when {
            combined.contains("u-turn", true) || combined.contains("u turn", true) -> "uturn"
            combined.contains("left", true) -> "left"
            combined.contains("right", true) -> "right"
            combined.contains("straight", true) || combined.contains("continue", true) -> "straight"
            else -> "unknown"
        }
        return NavigationData(instruction, detail, packageName, maneuver,
            distancePattern.find(combined)?.value, etaPattern.find(combined)?.value?.trim())
    }
}
