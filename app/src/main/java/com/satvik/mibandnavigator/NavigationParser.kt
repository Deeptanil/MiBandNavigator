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
    val roundaboutDirection: NavDirection? = null,
    val laneGuidance: String = "",
    val hazardAlert: String = "",
    val isRerouting: Boolean = false
)

class NavigationParser {

    fun parseMapsData(
        title: String,
        text: String,
        subText: String,
        textLines: Array<String>?,
        rightHandTraffic: Boolean = false,
        includeRerouting: Boolean = false
    ): NavData {
        val lines = textLines.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val primaryText = "$title $text".lowercase()
        val supplementalText = lines.joinToString(" ").lowercase()
        val combinedText = "$primaryText $supplementalText"

        if (includeRerouting && isReroutingText(combinedText)) {
            return NavData(
                distance = "",
                roadName = "",
                direction = NavDirection.STRAIGHT,
                isRerouting = true
            )
        }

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
        val laneGuidance = extractLaneGuidance(text, lines, dir)
        val hazardAlert = extractHazardAlert(combinedText)

        return NavData(
            distance = extractedDistance,
            roadName = cleanRoad,
            direction = dir,
            eta = parsedEta,
            totalDistance = parsedTotalDist,
            distanceMeters = distanceMeters,
            exitNumber = exitNumber,
            nextInstruction = nextInstruction,
            roundaboutDirection = roundaboutDirection,
            laneGuidance = laneGuidance,
            hazardAlert = hazardAlert
        )
    }

    private fun detectRoundaboutExitDirection(
        text: String,
        exitNumber: Int?,
        rightHandTraffic: Boolean = false
    ): NavDirection? {
        return when {
            text.contains("u-turn") || text.contains("u turn") || text.contains("cambio de sentido") ||
                text.contains("demi-tour") || text.contains("разворот") -> NavDirection.U_TURN_LEFT
            text.contains("sharp left") || text.contains("izquierda cerrada") || text.contains("scharf links") ||
                text.contains("fortement à gauche") || text.contains("резко налево") -> NavDirection.SHARP_LEFT
            text.contains("sharp right") || text.contains("derecha cerrada") || text.contains("scharf rechts") ||
                text.contains("fortement à droite") || text.contains("резко направо") -> NavDirection.SHARP_RIGHT
            text.contains("slight left") || text.contains("bear left") || text.contains("ligeramente a la izquierda") ||
                text.contains("leicht links") || text.contains("légèrement à gauche") || text.contains("левее") -> NavDirection.SLIGHT_LEFT
            text.contains("slight right") || text.contains("bear right") || text.contains("ligeramente a la derecha") ||
                text.contains("leicht rechts") || text.contains("légèrement à droite") || text.contains("правее") -> NavDirection.SLIGHT_RIGHT
            text.contains("left") || text.contains("izquierda") || text.contains("links") ||
                text.contains("gauche") || text.contains("esquerda") || text.contains("sinistra") ||
                text.contains("налево") || text.contains("बाएं") || text.contains("बाएँ") -> NavDirection.TURN_LEFT
            text.contains("right") || text.contains("derecha") || text.contains("rechts") ||
                text.contains("droite") || text.contains("direita") || text.contains("destra") ||
                text.contains("направо") || text.contains("दाएं") || text.contains("दाएँ") -> NavDirection.TURN_RIGHT
            text.contains("straight") || text.contains("continue") || text.contains("recto") ||
                text.contains("geradeaus") || text.contains("tout droit") || text.contains("прямо") ||
                text.contains("सीधे") -> NavDirection.STRAIGHT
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

    private fun extractLaneGuidance(text: String, lines: List<String>, dir: NavDirection): String {
        val sources = listOf(text) + lines
        for (src in sources) {
            val lower = src.lowercase()
            Regex("(?:use|keep)\\s+(?:the\\s+)?(left|right|middle|center)\\s+(\\d+)\\s+lanes?").find(lower)?.let { m ->
                val side = when (m.groupValues[1]) {
                    "left" -> "L"
                    "right" -> "R"
                    else -> "M"
                }
                return "LANE:$side:${m.groupValues[2]}"
            }
            Regex("(?:use|keep)\\s+(?:the\\s+)?(\\d+)\\s+(left|right)\\s+lanes?").find(lower)?.let { m ->
                val side = if (m.groupValues[2] == "left") "L" else "R"
                return "LANE:$side:${m.groupValues[1]}"
            }
            Regex("(?:use|keep)\\s+(?:the\\s+)?(left|right|middle|center)\\s+lane\\b").find(lower)?.let { m ->
                val side = when (m.groupValues[1]) {
                    "left" -> "L"
                    "right" -> "R"
                    else -> "M"
                }
                return "LANE:$side:1"
            }
            if (Regex("use\\s+any\\s+lane").containsMatchIn(lower)) {
                return "LANE:ANY:0"
            }
            if (dir != NavDirection.ROUNDABOUT) {
                Regex("(?i)\\bexit\\s+([a-z0-9]{1,5})\\b").find(src)?.let { m ->
                    val id = m.groupValues[1].uppercase()
                    if (id.any { it.isDigit() }) {
                        return "EXIT:$id"
                    }
                }
            }
        }
        return ""
    }

    private fun isReroutingText(value: String): Boolean =
        value.contains("rerouting") || value.contains("searching for gps") || value.contains("calculating") ||
            value.contains("recalculando") || value.contains("neu berechnen") || value.contains("recalcul") ||
            value.contains("перестроение")

    private fun extractHazardAlert(combinedText: String): String = when {
        combinedText.contains("speed camera") || combinedText.contains("radar") -> "! CAMERA"
        combinedText.contains("police") || combinedText.contains("policía") || combinedText.contains("polizei") -> "! POLICE"
        combinedText.contains("accident") || combinedText.contains("crash") || combinedText.contains("accidente") -> "! CRASH"
        combinedText.contains("roadwork") || combinedText.contains("construction") -> "! WORK"
        combinedText.contains("toll") || combinedText.contains("peaje") || combinedText.contains("maut") -> "! TOLL"
        combinedText.contains("hazard") || combinedText.contains("stalled vehicle") || combinedText.contains("object on road") -> "! HAZARD"
        else -> ""
    }

    private fun extractDistanceToken(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.equals("now", ignoreCase = true) ||
            trimmed.equals("arriving", ignoreCase = true) ||
            trimmed.equals("ahora", ignoreCase = true) ||
            trimmed.equals("jetzt", ignoreCase = true) ||
            trimmed.equals("maintenant", ignoreCase = true) ||
            trimmed.equals("agora", ignoreCase = true) ||
            trimmed.equals("ora", ignoreCase = true) ||
            trimmed.equals("сейчас", ignoreCase = true) ||
            trimmed == "अभी"
        ) {
            return "Now"
        }
        val match = Regex("(?i)\\b(?:in\\s+)?([0-9,]+(?:\\.\\d+)?\\s*(?:km|m|mi|ft|yds?))\\b").find(trimmed)
        return match?.groupValues?.get(1)?.replace(",", "")?.replace(Regex("(?i)\\byds\\b"), "yd")?.trim()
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
        if (normalized == "now" || normalized.startsWith("arriving") ||
            normalized == "ahora" || normalized == "jetzt" || normalized == "maintenant" ||
            normalized == "agora" || normalized == "ora" || normalized == "сейчас" || normalized == "अभी"
        ) return 0

        val match = Regex("(\\d+(?:\\.\\d+)?)\\s*(km|m|mi|ft|yds?)\\b").find(normalized) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        return when (match.groupValues[2]) {
            "km" -> (value * 1000.0).roundToInt()
            "m" -> value.roundToInt()
            "mi" -> (value * 1609.34).roundToInt()
            "ft" -> (value * 0.3048).roundToInt()
            "yd", "yds" -> (value * 0.9144).roundToInt()
            else -> null
        }
    }

    fun parseExitNumber(raw: String): Int? {
        val normalized = raw.lowercase()
        Regex("(\\d+)(?:st|nd|rd|th|ª|\\.|-й)?\\s*(?:exit|salida|ausfahrt|sortie|saída|uscita|съезд)").find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it
        }
        Regex("(?:exit|salida|ausfahrt|sortie|saída|uscita)\\s*#?(\\d+)").find(normalized)?.groupValues?.get(1)?.toIntOrNull()?.let {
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
        value.contains("rerouting") || value.contains("searching for gps") || value.contains("calculating") ||
            value.contains("recalculando") || value.contains("neu berechnen") || value.contains("recalcul") ||
            value.contains("перестроение") -> NavDirection.UNKNOWN
        value.contains("roundabout") || value.contains("rotary") || value.contains("traffic circle") ||
            value.contains("rotonda") || value.contains("glorieta") || value.contains("kreisverkehr") ||
            value.contains("rond-point") || value.contains("rotatória") || value.contains("rotatoria") ||
            value.contains("круговое") || value.contains("गोल चक्कर") -> NavDirection.ROUNDABOUT
        (value.contains("arrive") || value.contains("arriving") || value.contains("destination") ||
            value.contains("llegada") || value.contains("destino") || value.contains("ankunft") ||
            value.contains("ziel") || value.contains("arrivée") || value.contains("chegada") ||
            value.contains("arrivo") || value.contains("прибытие") || value.contains("गंतव्य") ||
            value.contains("पहुंच")) && (value.contains("left") || value.contains("izquierda") ||
            value.contains("links") || value.contains("gauche") || value.contains("налево")) -> NavDirection.ARRIVE_LEFT
        (value.contains("arrive") || value.contains("arriving") || value.contains("destination") ||
            value.contains("llegada") || value.contains("destino") || value.contains("ankunft") ||
            value.contains("ziel") || value.contains("arrivée") || value.contains("chegada") ||
            value.contains("arrivo") || value.contains("прибытие") || value.contains("गंतव्य") ||
            value.contains("पहुंच")) && (value.contains("right") || value.contains("derecha") ||
            value.contains("rechts") || value.contains("droite") || value.contains("направо")) -> NavDirection.ARRIVE_RIGHT
        value.contains("arrive") || value.contains("arriving") || value.contains("destination") ||
            value.contains("llegada") || value.contains("destino") || value.contains("ankunft") ||
            value.contains("ziel") || value.contains("arrivée") || value.contains("chegada") ||
            value.contains("arrivo") || value.contains("прибытие") || value.contains("गंतव्य") ||
            value.contains("पहुंच") -> NavDirection.ARRIVE
        value.contains("u-turn left") || value.contains("u turn left") || value.contains("left u-turn") -> NavDirection.U_TURN_LEFT
        value.contains("u-turn right") || value.contains("u turn right") || value.contains("right u-turn") -> NavDirection.U_TURN_RIGHT
        value.contains("u-turn") || value.contains("u turn") || value.contains("cambio de sentido") ||
            value.contains("wenden") || value.contains("demi-tour") || value.contains("retorno") ||
            value.contains("inversione") || value.contains("разворот") || value.contains("यू-टर्न") -> NavDirection.U_TURN
        value.contains("sharp left") || value.contains("izquierda cerrada") || value.contains("scharf links") ||
            value.contains("fortement à gauche") || value.contains("резко налево") -> NavDirection.SHARP_LEFT
        value.contains("sharp right") || value.contains("derecha cerrada") || value.contains("scharf rechts") ||
            value.contains("fortement à droite") || value.contains("резко направо") -> NavDirection.SHARP_RIGHT
        value.contains("keep left") || value.contains("mantente a la izquierda") || value.contains("links halten") ||
            value.contains("serrez à gauche") || value.contains("держитесь левее") -> NavDirection.KEEP_LEFT
        value.contains("keep right") || value.contains("mantente a la derecha") || value.contains("rechts halten") ||
            value.contains("serrez à droite") || value.contains("держитесь правее") -> NavDirection.KEEP_RIGHT
        value.contains("slight left") || value.contains("bear left") || value.contains("ligeramente a la izquierda") ||
            value.contains("leicht links") || value.contains("légèrement à gauche") || value.contains("левее") -> NavDirection.SLIGHT_LEFT
        value.contains("slight right") || value.contains("bear right") || value.contains("ligeramente a la derecha") ||
            value.contains("leicht rechts") || value.contains("légèrement à droite") || value.contains("правее") -> NavDirection.SLIGHT_RIGHT
        value.contains("merge") || value.contains("incorpórate") || value.contains("einfädeln") ||
            value.contains("rejoignez") || value.contains("перестройтесь") -> NavDirection.MERGE
        value.contains("flyover") || value.contains("overpass") -> NavDirection.FLYOVER
        (value.contains("ramp") || value.contains("exit") || value.contains("slip road")) && value.contains("left") -> NavDirection.RAMP_LEFT
        (value.contains("ramp") || value.contains("exit") || value.contains("slip road")) && value.contains("right") -> NavDirection.RAMP_RIGHT
        value.contains("left") || value.contains("izquierda") || value.contains("links") ||
            value.contains("gauche") || value.contains("esquerda") || value.contains("sinistra") ||
            value.contains("налево") || value.contains("बाएं") || value.contains("बाएँ") -> NavDirection.TURN_LEFT
        value.contains("right") || value.contains("derecha") || value.contains("rechts") ||
            value.contains("droite") || value.contains("direita") || value.contains("destra") ||
            value.contains("направо") || value.contains("दाएं") || value.contains("दाएँ") -> NavDirection.TURN_RIGHT
        value.contains("straight") || value.contains("toward") || value.contains("continue") ||
            value.contains("head ") || value.contains("stay on") || value.contains("follow ") ||
            value.contains("underpass") || value.contains("tunnel") ||
            value.contains("recto") || value.contains("sigue") || value.contains("geradeaus") ||
            value.contains("tout droit") || value.contains("em frente") || value.contains("dritto") ||
            value.contains("прямо") || value.contains("सीधे") ||
            Regex("\\b(?:north[-\\s]?east|north[-\\s]?west|south[-\\s]?east|south[-\\s]?west|north|south|east|west)\\b").containsMatchIn(value) -> NavDirection.STRAIGHT
        else -> NavDirection.UNKNOWN
    }
}
