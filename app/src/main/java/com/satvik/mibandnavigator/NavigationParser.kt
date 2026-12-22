package com.satvik.mibandnavigator

import kotlin.math.roundToInt

enum class NavDirection {
    TURN_LEFT,
    SHARP_LEFT,
    TURN_RIGHT,
    SHARP_RIGHT,
    SLIGHT_LEFT,
    SLIGHT_RIGHT,
    STRAIGHT,
    U_TURN,
    U_TURN_LEFT,
    U_TURN_RIGHT,
    ROUNDABOUT,
    MERGE,
    KEEP_LEFT,
    KEEP_RIGHT,
    RAMP_LEFT,
    RAMP_RIGHT,
    FLYOVER,
    ARRIVE,
    UNKNOWN
}

data class NavData(
    val distance: String,
    val roadName: String,
    val direction: NavDirection,
    val eta: String = "",
    val totalDistance: String = "",
    val distanceMeters: Int? = null,
    val exitNumber: Int? = null
)

class NavigationParser {

    fun parseMapsData(title: String, text: String, subText: String, textLines: Array<String>?): NavData {
        val primaryText = "$title $text".lowercase()
        val supplementalText = textLines.orEmpty().joinToString(" ").lowercase()
        val combinedText = "$primaryText $supplementalText"

        val primaryDirection = detectDirection(primaryText)
        val dir = if (primaryDirection != NavDirection.UNKNOWN) {
            primaryDirection
        } else {
            detectDirection(supplementalText)
        }

        val exitNumber = if (dir == NavDirection.ROUNDABOUT) {
            parseExitNumber(combinedText)
        } else {
            null
        }

        val cleanRoad = cleanRoadName(text)
        val distanceMeters = parseDistanceMeters(title)
            ?: textLines.orEmpty().firstNotNullOfOrNull { parseDistanceMeters(it) }
            ?: if (dir == NavDirection.ARRIVE) 0 else null

        var parsedEta = ""
        var parsedTotalDist = ""

        if (subText.isNotEmpty()) {
            val parts = subText.split("·", "•", "|", "-").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                parsedEta = parts[0]
                parsedTotalDist = parts[1]
            } else if (parts.size == 1) {
                parsedEta = parts[0]
            }
        }

        return NavData(
            distance = title.trim(),
            roadName = cleanRoad,
            direction = dir,
            eta = parsedEta,
            totalDistance = parsedTotalDist,
            distanceMeters = distanceMeters,
            exitNumber = exitNumber
        )
    }

    fun cleanRoadName(raw: String): String {
        var cleaned = raw.trim()
        val prefixes = listOf(
            Regex("(?i)^at\\s+(?:the\\s+)?roundabout,?\\s*(?:take\\s+(?:the\\s+)?(?:\\d+(?:st|nd|rd|th)|first|second|third|fourth|fifth|sixth)\\s+exit\\s*(?:onto|on|toward|towards)?\\s*)?"),
            Regex("(?i)^take\\s+(?:the\\s+)?(?:\\d+(?:st|nd|rd|th)|first|second|third|fourth|fifth|sixth)\\s+exit\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^head\\s+(?:(?:north|south|east|west|northeast|northwest|southeast|southwest)\\s+)?(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^continue\\s+(?:straight\\s+)?(?:onto|on|to|toward|towards)?\\s*"),
            Regex("(?i)^turn\\s+(?:(?:sharp|slight)\\s+)?(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^sharp\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^slight\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^bear\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^keep\\s+(?:left|right)\\s*(?:to\\s+stay\\s+on|onto|on|toward|towards)?\\s*"),
            Regex("(?i)^make\\s+a\\s+(?:(?:left|right)\\s+)?u-?turn\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^u-?turn\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^merge\\s*(?:onto|on|with)?\\s*"),
            Regex("(?i)^take\\s+(?:the\\s+)?(?:exit|ramp|flyover)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^towards?\\s+"),
            Regex("(?i)^onto\\s+"),
            Regex("(?i)^arrive\\s+at\\s+"),
            Regex("(?i)^your\\s+destination\\s+is\\s+(?:on\\s+the\\s+(?:left|right)\\s*:?\\s*)?")
        )

        var changed = true
        while (changed) {
            changed = false
            for (prefix in prefixes) {
                val next = cleaned.replace(prefix, "").trim()
                if (next != cleaned) {
                    cleaned = next
                    changed = true
                }
            }
        }
        return cleaned.replace(Regex("\\s+"), " ").trim()
    }

    fun parseDistanceMeters(raw: String): Int? {
        val normalized = raw.trim().lowercase()
        if (normalized.isEmpty()) return null
        if (normalized == "now" || normalized.startsWith("arriving")) return 0

        val match = Regex("(\\d+(?:\\.\\d+)?)\\s*(km|m|mi|ft)\\b").find(normalized) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        return when (match.groupValues[2]) {
            "km" -> (value * 1000.0).roundToInt()
            "m" -> value.roundToInt()
            "mi" -> (value * 1609.34).roundToInt()
            "ft" -> (value * 0.3048).roundToInt()
            else -> null
        }
    }

    fun parseExitNumber(raw: String): Int? {
        val normalized = raw.lowercase()
        Regex("(\\d+)(?:st|nd|rd|th)?\\s*exit").find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it
        }
        Regex("exit\\s*#?(\\d+)").find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it
        }
        val wordToNumber = mapOf(
            "first" to 1,
            "second" to 2,
            "third" to 3,
            "fourth" to 4,
            "fifth" to 5,
            "sixth" to 6
        )
        return wordToNumber.entries.firstOrNull { (word, _) ->
            Regex("\\b$word\\s+exit\\b").containsMatchIn(normalized)
        }?.value
    }

    private fun detectDirection(value: String): NavDirection = when {
        value.contains("roundabout") || Regex("\\bexit\\s+\\d+\\b").containsMatchIn(value) -> NavDirection.ROUNDABOUT
        value.contains("arrive") || value.contains("arriving") || value.contains("destination") -> NavDirection.ARRIVE
        value.contains("u-turn left") || value.contains("u turn left") || value.contains("left u-turn") -> NavDirection.U_TURN_LEFT
        value.contains("u-turn right") || value.contains("u turn right") || value.contains("right u-turn") -> NavDirection.U_TURN_RIGHT
        value.contains("u-turn") || value.contains("u turn") -> NavDirection.U_TURN
        value.contains("sharp left") -> NavDirection.SHARP_LEFT
        value.contains("sharp right") -> NavDirection.SHARP_RIGHT
        value.contains("keep left") -> NavDirection.KEEP_LEFT
        value.contains("keep right") -> NavDirection.KEEP_RIGHT
        value.contains("slight left") || value.contains("bear left") -> NavDirection.SLIGHT_LEFT
        value.contains("slight right") || value.contains("bear right") -> NavDirection.SLIGHT_RIGHT
        value.contains("merge") -> NavDirection.MERGE
        value.contains("flyover") || value.contains("overpass") -> NavDirection.FLYOVER
        (value.contains("ramp") || value.contains("exit")) && value.contains("left") -> NavDirection.RAMP_LEFT
        (value.contains("ramp") || value.contains("exit")) && value.contains("right") -> NavDirection.RAMP_RIGHT
        value.contains("left") -> NavDirection.TURN_LEFT
        value.contains("right") -> NavDirection.TURN_RIGHT
        value.contains("straight") || value.contains("toward") || value.contains("continue") ||
            value.contains("head ") -> NavDirection.STRAIGHT
        else -> NavDirection.UNKNOWN
    }
}
