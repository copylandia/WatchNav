package com.watchnav.app

data class NavigationData(
    val instruction: String,
    val detail: String,
    val source: String,
    val maneuver: String = "unknown",
    val distance: String? = null,
    val eta: String? = null
)
