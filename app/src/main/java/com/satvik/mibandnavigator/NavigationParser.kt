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
    ARRIVE_LEFT,
    ARRIVE_RIGHT,
    UNKNOWN
}

data class NavData(
    val distance: String,
    val roadName: String,
    val direction: NavDirection,
    val eta: String = "",
    val totalDistance: String = "",
    val distanceMeters: Int? = null,
    val exitNumber: Int? = null,
    val nextInstruction: String = "",
    val roundaboutDirection: NavDirection? = null
)

class NavigationParser {

    fun parseMapsData(
        title: String,
        text: String,
        subText: String,
        textLines: Array<String>?,
        rightHandTraffic: Boolean = false
    ): NavData {
        val lines = textLines.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val primaryText = "$title $text".lowercase()
        val supplementalText = lines.joinToString(" ").lowercase()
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
        val roundaboutDirection = if (dir == NavDirection.ROUNDABOUT) {
            detectRoundaboutExitDirection(combinedText, exitNumber, rightHandTraffic)
        } else {
            null
        }

        // Extract explicit distance token (don't treat "Head toward C Block Rd" as distance)
        val extractedDistance = extractDistanceToken(title)
            ?: lines.firstNotNullOfOrNull { extractDistanceToken(it) }
            ?: extractDistanceToken(text)
            ?: ""

        val distanceMeters = parseDistanceMeters(extractedDistance)
            ?: if (dir == NavDirection.ARRIVE || dir == NavDirection.ARRIVE_LEFT || dir == NavDirection.ARRIVE_RIGHT) 0 else null

        // Clean road name: prefer `text`, fall back to `title` or `textLines` when `text` has no road
        val roadFromText = cleanRoadName(text)
        val roadFromTitle = if (extractDistanceToken(title) == null) cleanRoadName(title) else ""
        val roadFromLines = lines
            .firstOrNull { line -> extractDistanceToken(line) == null && !isEtaLine(line) }
            ?.let { cleanRoadName(it) }
            .orEmpty()

        val cleanRoad = when {
            roadFromText.isNotEmpty() -> roadFromText
            roadFromTitle.isNotEmpty() -> roadFromTitle
            else -> roadFromLines
        }

        var parsedEta = ""
        var parsedTotalDist = ""

        val metaSource = subText.ifBlank {
            lines.firstOrNull { isEtaLine(it) }.orEmpty()
        }
        if (metaSource.isNotEmpty()) {
            val parts = metaSource.split("·", "•", "|", "-").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                parsedEta = parts[0]
                parsedTotalDist = parts[1]
            } else if (parts.size == 1) {
                parsedEta = parts[0]
            }
        }

        val nextInstruction = extractNextInstruction(text, lines)

        return NavData(
            distance = extractedDistance,
            roadName = cleanRoad,
            direction = dir,
            eta = parsedEta,
            totalDistance = parsedTotalDist,
            distanceMeters = distanceMeters,
            exitNumber = exitNumber,
            nextInstruction = nextInstruction,
            roundaboutDirection = roundaboutDirection
        )
    }

    private fun detectRoundaboutExitDirection(
        text: String,
        exitNumber: Int?,
        rightHandTraffic: Boolean = false
    ): NavDirection? {
        return when {
            text.contains("u-turn") || text.contains("u turn") -> NavDirection.U_TURN_LEFT
            text.contains("sharp left") -> NavDirection.SHARP_LEFT
            text.contains("sharp right") -> NavDirection.SHARP_RIGHT
            text.contains("slight left") || text.contains("bear left") -> NavDirection.SLIGHT_LEFT
            text.contains("slight right") || text.contains("bear right") -> NavDirection.SLIGHT_RIGHT
            text.contains("left") -> NavDirection.TURN_LEFT
            text.contains("right") -> NavDirection.TURN_RIGHT
            text.contains("straight") || text.contains("continue") -> NavDirection.STRAIGHT
            exitNumber == 1 -> if (rightHandTraffic) NavDirection.TURN_RIGHT else NavDirection.TURN_LEFT
            exitNumber == 2 -> NavDirection.STRAIGHT
            exitNumber == 3 -> if (rightHandTraffic) NavDirection.TURN_LEFT else NavDirection.TURN_RIGHT
            exitNumber != null && exitNumber >= 4 -> NavDirection.U_TURN_LEFT
            else -> null
        }
    }

    private fun extractNextInstruction(text: String, lines: List<String>): String {
        val candidate = lines.firstOrNull { Regex("(?i)\\bthen\\b").containsMatchIn(it) }
            ?: Regex("(?i)\\bthen\\s+(.+)$").find(text)?.value
            ?: return ""

        val afterThen = Regex("(?i).*?\\bthen\\s+").replace(candidate, "").trim()
        if (afterThen.isEmpty()) return ""
        val nextDir = detectDirection(afterThen.lowercase())
        val nextExit = if (nextDir == NavDirection.ROUNDABOUT) parseExitNumber(afterThen) else null
        return when (nextDir) {
            NavDirection.TURN_LEFT -> "THEN LEFT"
            NavDirection.SHARP_LEFT -> "THEN SHP L"
            NavDirection.SLIGHT_LEFT -> "THEN SLT L"
            NavDirection.KEEP_LEFT -> "THEN KP L"
            NavDirection.RAMP_LEFT -> "THEN RMP L"
            NavDirection.TURN_RIGHT -> "THEN RIGHT"
            NavDirection.SHARP_RIGHT -> "THEN SHP R"
            NavDirection.SLIGHT_RIGHT -> "THEN SLT R"
            NavDirection.KEEP_RIGHT -> "THEN KP R"
            NavDirection.RAMP_RIGHT -> "THEN RMP R"
            NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "THEN UTURN"
            NavDirection.ROUNDABOUT -> if (nextExit != null) "THEN EX $nextExit" else "THEN ROUND"
            NavDirection.STRAIGHT -> "THEN STRT"
            NavDirection.FLYOVER -> "THEN FLYVR"
            NavDirection.MERGE -> "THEN MERGE"
            NavDirection.ARRIVE, NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT -> "THEN END"
            NavDirection.UNKNOWN -> ""
        }
    }

    private fun extractDistanceToken(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.equals("now", ignoreCase = true) ||
            trimmed.equals("arriving", ignoreCase = true)
        ) {
            return "Now"
        }
        val match = Regex("(?i)\\b(?:in\\s+)?([0-9,]+(?:\\.\\d+)?\\s*(?:km|m|mi|ft))\\b").find(trimmed)
        return match?.groupValues?.get(1)?.replace(",", "")?.trim()
    }

    private fun isEtaLine(raw: String): Boolean {
        val lower = raw.lowercase()
        return lower.contains("min") || lower.contains("hr") ||
            Regex("\\b\\d{1,2}:\\d{2}\\b").containsMatchIn(lower)
    }

    fun cleanRoadName(raw: String): String {
        var cleaned = raw.trim()
        val compass = "(?:north[-\\s]?east|north[-\\s]?west|south[-\\s]?east|south[-\\s]?west|north|south|east|west)"
        val prefixes = listOf(
            Regex("(?i)^use\\s+(?:the\\s+)?.*?\\blanes?\\s+to\\s+"),
            Regex("(?i)^at\\s+(?:the\\s+)?(?:roundabout|rotary|traffic\\s+circle|fork),?\\s*(?:take\\s+(?:the\\s+)?(?:\\d+(?:st|nd|rd|th)|first|second|third|fourth|fifth|sixth)\\s+exit\\s*(?:onto|on|toward|towards)?\\s*)?"),
            Regex("(?i)^take\\s+(?:the\\s+)?(?:\\d+(?:st|nd|rd|th)|first|second|third|fourth|fifth|sixth)\\s+exit\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^(?:head|go|drive|walk|proceed|stay|follow)\\s+(?:$compass\\s+)?(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^$compass\\s+(?:onto|on|toward|towards)\\s*"),
            Regex("(?i)^continue\\s+(?:straight\\s+)?(?:$compass\\s+)?(?:onto|on|to|toward|towards)?\\s*"),
            Regex("(?i)^turn\\s+(?:(?:sharp|slight)\\s+)?(?:left|right)\\s*(?:to\\s+stay\\s+on|onto|on|toward|towards)?\\s*"),
            Regex("(?i)^sharp\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^slight\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^bear\\s+(?:left|right)\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^keep\\s+(?:left|right)\\s*(?:to\\s+stay\\s+on|onto|on|toward|towards)?\\s*"),
            Regex("(?i)^make\\s+a\\s+(?:(?:left|right)\\s+)?u-?turn\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^u-?turn\\s*(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^merge\\s*(?:onto|on|with)?\\s*"),
            Regex("(?i)^take\\s+(?:the\\s+)?(?:exit|ramp|flyover|slip\\s+road|service\\s+road|underpass|overpass)\\s*(?:[a-z0-9-]+\\s+)?(?:onto|on|toward|towards)?\\s*"),
            Regex("(?i)^towards?\\s+"),
            Regex("(?i)^to\\s+stay\\s+on\\s+"),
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
        val normalized = raw.trim().lowercase().replace(",", "").removePrefix("<").trim()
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
        value.contains("rerouting") || value.contains("searching for gps") || value.contains("calculating") -> NavDirection.UNKNOWN
        value.contains("roundabout") || value.contains("rotary") || value.contains("traffic circle") -> NavDirection.ROUNDABOUT
        (value.contains("arrive") || value.contains("arriving") || value.contains("destination")) && value.contains("left") -> NavDirection.ARRIVE_LEFT
        (value.contains("arrive") || value.contains("arriving") || value.contains("destination")) && value.contains("right") -> NavDirection.ARRIVE_RIGHT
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
        (value.contains("ramp") || value.contains("exit") || value.contains("slip road")) && value.contains("left") -> NavDirection.RAMP_LEFT
        (value.contains("ramp") || value.contains("exit") || value.contains("slip road")) && value.contains("right") -> NavDirection.RAMP_RIGHT
        value.contains("left") -> NavDirection.TURN_LEFT
        value.contains("right") -> NavDirection.TURN_RIGHT
        value.contains("straight") || value.contains("toward") || value.contains("continue") ||
            value.contains("head ") || value.contains("stay on") || value.contains("follow ") ||
            value.contains("underpass") || value.contains("tunnel") ||
            Regex("\\b(?:north[-\\s]?east|north[-\\s]?west|south[-\\s]?east|south[-\\s]?west|north|south|east|west)\\b").containsMatchIn(value) -> NavDirection.STRAIGHT
        else -> NavDirection.UNKNOWN
    }
}
