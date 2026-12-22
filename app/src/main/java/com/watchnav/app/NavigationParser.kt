package com.watchnav.app

object NavigationParser {
    fun parse(packageName: String, title: String?, text: String?): NavigationData? {
        if (packageName != "com.google.android.apps.maps") return null
        val instruction = title?.trim().orEmpty()
        if (instruction.isEmpty()) return null
        return NavigationData(instruction, text?.trim().orEmpty(), packageName)
    }
}
