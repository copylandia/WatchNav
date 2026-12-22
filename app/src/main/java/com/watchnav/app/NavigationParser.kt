package com.watchnav.app

object NavigationParser {
    const val MAPS_PACKAGE = "com.google.android.apps.maps"
    private val distancePattern = Regex("""\b\d+(?:[.,]\d+)?\s*(?:km|mi|yd|ft|m)\b""", RegexOption.IGNORE_CASE)
    private val etaPattern = Regex("""\b\d{1,2}:\d{2}\s*(?:AM|PM)?\b""", RegexOption.IGNORE_CASE)
    private val instructionPattern = Regex(
        """\b(?:turn|keep|bear|continue|straight|merge|take|exit|roundabout|head|slight(?:ly)?|arrive|destination)\b""",
        RegexOption.IGNORE_CASE
    )
    private val navigationPhrase = Regex(
        """\b(?:turn (?:left|right|around)|u[ -]?turn|(?:keep|bear|slight(?:ly)?) (?:left|right)|continue (?:straight|on|onto)|go straight|take (?:the |an? )?(?:exit|ramp)|roundabout|merge (?:onto|into|to)|head (?:north|south|east|west|toward))\b""",
        RegexOption.IGNORE_CASE
    )
    private val leftPattern = Regex("""\bleft\b""", RegexOption.IGNORE_CASE)
    private val rightPattern = Regex("""\bright\b""", RegexOption.IGNORE_CASE)

    fun parse(
        packageName: String, title: String?, text: String?,
        bigTitle: String? = null, bigText: String? = null, lines: List<String> = emptyList(),
        subText: String? = null, navigationCategory: Boolean = true, ongoing: Boolean = false
    ): NavigationData? {
        if (packageName != MAPS_PACKAGE) return null
        fun clean(value: String?) = value?.trim()?.takeIf { it.isNotEmpty() }
        val candidates = (listOf(title, bigTitle, text, bigText) + lines)
            .mapNotNull { clean(it) }.flatMap { it.lines() }.mapNotNull { clean(it) }
            .map { it.take(300) }.distinct().take(8)
        if (candidates.isEmpty()) return null
        // Maps also posts search, review and timeline notifications.
        val instruction = candidates.firstOrNull { instructionPattern.containsMatchIn(it) }
        if (!navigationCategory && !(ongoing && candidates.any { navigationPhrase.containsMatchIn(it) })) return null
        val heading = instruction ?: candidates.first()
        val details = (candidates.filter { it != heading } + listOfNotNull(clean(subText)))
            .distinct().joinToString(" · ").take(600)
        val combined = "$heading $details"
        val maneuver = when {
            Regex("""\bu[ -]?turn\b""", RegexOption.IGNORE_CASE).containsMatchIn(heading) -> "uturn"
            leftPattern.containsMatchIn(heading) -> "left"
            rightPattern.containsMatchIn(heading) -> "right"
            Regex("""\b(?:straight|continue)\b""", RegexOption.IGNORE_CASE).containsMatchIn(heading) -> "straight"
            else -> "unknown"
        }
        return NavigationData(heading, details, packageName, maneuver,
            distancePattern.find(combined)?.value, etaPattern.find(combined)?.value?.trim())
    }
}
