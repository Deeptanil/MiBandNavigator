package com.satvik.mibandnavigator

import java.util.Calendar

enum class ArrowStyle {
    ASCII_4_LINE,
    COMPACT_1_LINE,
    BOLD_BLOCK
}

data class BandMessage(
    val title: String,
    val body: String
) {
    val fullText: String
        get() = if (title.isBlank()) body else "$title\n$body"
}

object ArrowArt {
    private const val MAX_ASCII_LINE_LENGTH = 10
    private const val MAX_BOLD_LINE_LENGTH = 10
    private const val MAX_ROAD_LENGTH = 12
    private const val MAX_TITLE_SINGLE_LINE = 9
    private const val TARGET_NON_SCROLL_LINES = 7
    private const val FULL_WIDTH_SPACE = '\u3000'

    fun renderArrow(
        direction: NavDirection,
        compactMode: Boolean,
        exitNumber: Int? = null
    ): String = renderArrow(
        direction = direction,
        style = if (compactMode) ArrowStyle.COMPACT_1_LINE else ArrowStyle.ASCII_4_LINE,
        exitNumber = exitNumber
    )

    fun renderArrow(
        direction: NavDirection,
        style: ArrowStyle,
        exitNumber: Int? = null
    ): String {
        val lines = when (style) {
            ArrowStyle.COMPACT_1_LINE -> listOf(renderCompactLine(direction, exitNumber))
            ArrowStyle.ASCII_4_LINE -> renderBigLines(direction, exitNumber)
            ArrowStyle.BOLD_BLOCK -> renderBoldBlockLines(direction, exitNumber)
        }

        val maxLineLen = if (style == ArrowStyle.BOLD_BLOCK) MAX_BOLD_LINE_LENGTH else MAX_ASCII_LINE_LENGTH
        return lines.joinToString("\n") { line ->
            val sanitized = line.replace('\t', ' ').trimEnd()
            if (sanitized.length > maxLineLen) {
                sanitized.take(maxLineLen).trimEnd()
            } else {
                sanitized
            }
        }
    }

    fun formatNotification(
        navData: NavData,
        compactMode: Boolean,
        nowMinutesOfDay: Int? = currentMinutesOfDay()
    ): BandMessage = formatNotification(
        navData = navData,
        style = if (compactMode) ArrowStyle.COMPACT_1_LINE else ArrowStyle.ASCII_4_LINE,
        nowMinutesOfDay = nowMinutesOfDay
    )

    fun formatNotification(
        navData: NavData,
        style: ArrowStyle,
        nowMinutesOfDay: Int? = currentMinutesOfDay()
    ): BandMessage {
        val title = formatTitle(navData)
        val arrowBlock = renderArrow(navData.direction, style, navData.exitNumber)
        val road = truncateRoadName(navData.roadName)
        val timeLeft = formatTimeLeft(navData.eta, nowMinutesOfDay)

        val titleLines = title.split("\n").size
        val arrowLines = arrowBlock.split("\n").size
        val footerLines = listOf(road, timeLeft).filter { it.isNotEmpty() }

        val spacerCount = if (style == ArrowStyle.COMPACT_1_LINE) {
            0
        } else {
            (TARGET_NON_SCROLL_LINES - titleLines - arrowLines - footerLines.size).coerceAtLeast(0)
        }
        val spacerChar = if (style == ArrowStyle.BOLD_BLOCK) FULL_WIDTH_SPACE.toString() else " "

        val bodyParts = buildList {
            add(arrowBlock)
            repeat(spacerCount) { add(spacerChar) }
            addAll(footerLines)
        }

        return BandMessage(
            title = title,
            body = bodyParts.joinToString("\n")
        )
    }

    fun formatTitle(navData: NavData): String {
        val distTag = formatDistanceTag(navData.distance, navData.distanceMeters)
        val fullTag = formatActionTag(navData.direction, navData.exitNumber)
        val oneLineFull = "$distTag $fullTag".trim()
        if (oneLineFull.length <= MAX_TITLE_SINGLE_LINE) return oneLineFull

        val shortTag = formatShortActionTag(navData.direction, navData.exitNumber)
        val oneLineShort = "$distTag $shortTag".trim()
        if (oneLineShort.length <= MAX_TITLE_SINGLE_LINE) return oneLineShort

        // Too wide for 1 line with Gadgetbridge's trailing ':' -> split cleanly into 2 lines
        return "$distTag\n$fullTag"
    }

    fun truncateRoadName(roadName: String, maxLength: Int = MAX_ROAD_LENGTH): String {
        val normalized = roadName
            .replace('\t', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty() || normalized.length <= maxLength) return normalized

        val abbreviated = normalized
            .replace(Regex("(?i)\\bRoad\\b"), "Rd")
            .replace(Regex("(?i)\\bStreet\\b"), "St")
            .replace(Regex("(?i)\\bAvenue\\b"), "Ave")
            .replace(Regex("(?i)\\bFlyover\\b"), "Fly")
            .replace(Regex("(?i)\\bHighway\\b"), "Hwy")
            .replace(Regex("(?i)\\bCross\\b"), "X")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (abbreviated.length <= maxLength) return abbreviated
        if (maxLength <= 2) return abbreviated.take(maxLength)
        return abbreviated.take(maxLength - 2).trimEnd() + ".."
    }

    fun formatTimeLeft(eta: String, nowMinutesOfDay: Int? = currentMinutesOfDay()): String {
        val cleanEta = eta.trim()
            .replace('\t', ' ')
            .replace(Regex("\\s+"), " ")
        if (cleanEta.isEmpty()) return ""

        val hrMinMatch = Regex("(?i)(\\d+)\\s*(?:hr|hrs|h)\\s*(\\d+)\\s*(?:min|mins|m)").find(cleanEta)
        if (hrMinMatch != null) {
            return "${hrMinMatch.groupValues[1]}H ${hrMinMatch.groupValues[2]}M LEFT"
        }

        val minMatch = Regex("(?i)^(?:in\\s+)?(\\d+)\\s*(?:min|mins|m)$").find(cleanEta)
        if (minMatch != null) {
            return "${minMatch.groupValues[1]}M LEFT"
        }

        val clockMatch = Regex("(\\d{1,2}):(\\d{2})").find(cleanEta)
        if (clockMatch != null && nowMinutesOfDay != null) {
            val hh = clockMatch.groupValues[1].toIntOrNull()
            val mm = clockMatch.groupValues[2].toIntOrNull()
            if (hh != null && mm != null && hh in 0..23 && mm in 0..59) {
                var diff = (hh * 60 + mm) - nowMinutesOfDay
                if (diff < 0) diff += 24 * 60
                return if (diff >= 60) {
                    "${diff / 60}H ${diff % 60}M LEFT"
                } else {
                    "${diff}M LEFT"
                }
            }
        }

        return if (cleanEta.startsWith("ETA", ignoreCase = true)) {
            cleanEta.uppercase()
        } else {
            cleanEta.uppercase()
        }
    }

    private fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun formatDistanceTag(rawDistance: String, distanceMeters: Int?): String {
        val trimmed = rawDistance.trim()
        if (trimmed.equals("now", ignoreCase = true) ||
            trimmed.equals("arriving", ignoreCase = true) ||
            distanceMeters == 0
        ) {
            return "NOW"
        }
        if (trimmed.isEmpty()) {
            return if (distanceMeters != null) "${distanceMeters}M" else "NAV"
        }

        val compact = trimmed
            .replace(Regex("(?i)^in\\s+"), "")
            .replace(Regex("\\s+"), "")
            .uppercase()
        return compact
    }

    private fun formatActionTag(direction: NavDirection, exitNumber: Int?): String = when (direction) {
        NavDirection.TURN_LEFT -> "LEFT"
        NavDirection.SHARP_LEFT -> "SHARP L"
        NavDirection.TURN_RIGHT -> "RIGHT"
        NavDirection.SHARP_RIGHT -> "SHARP R"
        NavDirection.SLIGHT_LEFT -> "SLIGHT L"
        NavDirection.SLIGHT_RIGHT -> "SLIGHT R"
        NavDirection.STRAIGHT -> "STRAIGHT"
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "U-TURN"
        NavDirection.ROUNDABOUT -> if (exitNumber != null) "EXIT $exitNumber" else "ROUND"
        NavDirection.MERGE -> "MERGE"
        NavDirection.KEEP_LEFT -> "KEEP L"
        NavDirection.KEEP_RIGHT -> "KEEP R"
        NavDirection.RAMP_LEFT -> "RAMP L"
        NavDirection.RAMP_RIGHT -> "RAMP R"
        NavDirection.FLYOVER -> "FLYOVER"
        NavDirection.ARRIVE -> "ARRIVE"
        NavDirection.UNKNOWN -> "NAV"
    }

    private fun formatShortActionTag(direction: NavDirection, exitNumber: Int?): String = when (direction) {
        NavDirection.TURN_LEFT -> "L"
        NavDirection.SHARP_LEFT -> "SHP L"
        NavDirection.TURN_RIGHT -> "R"
        NavDirection.SHARP_RIGHT -> "SHP R"
        NavDirection.SLIGHT_LEFT -> "SLT L"
        NavDirection.SLIGHT_RIGHT -> "SLT R"
        NavDirection.STRAIGHT -> "STRT"
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "UTURN"
        NavDirection.ROUNDABOUT -> if (exitNumber != null) "EX $exitNumber" else "RND"
        NavDirection.MERGE -> "MRG"
        NavDirection.KEEP_LEFT -> "KP L"
        NavDirection.KEEP_RIGHT -> "KP R"
        NavDirection.RAMP_LEFT -> "RMP L"
        NavDirection.RAMP_RIGHT -> "RMP R"
        NavDirection.FLYOVER -> "FLYVR"
        NavDirection.ARRIVE -> "ARR"
        NavDirection.UNKNOWN -> "NAV"
    }

    private fun renderCompactLine(direction: NavDirection, exitNumber: Int?): String = when (direction) {
        NavDirection.TURN_LEFT -> "<--"
        NavDirection.SHARP_LEFT -> "<<-"
        NavDirection.TURN_RIGHT -> "-->"
        NavDirection.SHARP_RIGHT -> "->>"
        NavDirection.SLIGHT_LEFT -> "^\\"
        NavDirection.SLIGHT_RIGHT -> "/^"
        NavDirection.STRAIGHT -> "^|"
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> "|<-|"
        NavDirection.U_TURN_RIGHT -> "|->|"
        NavDirection.ROUNDABOUT -> if (exitNumber != null) "O-> EX $exitNumber" else "O->"
        NavDirection.MERGE -> "/|\\"
        NavDirection.KEEP_LEFT -> "<|"
        NavDirection.KEEP_RIGHT -> "|>"
        NavDirection.RAMP_LEFT -> "<=|"
        NavDirection.RAMP_RIGHT -> "|=>"
        NavDirection.FLYOVER -> "/^\\"
        NavDirection.ARRIVE -> "[END]"
        NavDirection.UNKNOWN -> "---"
    }

    private fun renderBigLines(direction: NavDirection, exitNumber: Int?): List<String> = when (direction) {
        NavDirection.TURN_LEFT -> listOf(
            "/====",
            "<====",
            "\\===="
        )
        NavDirection.SHARP_LEFT -> listOf(
            "/===",
            "<===",
            "\\  |"
        )
        NavDirection.TURN_RIGHT -> listOf(
            "====\\",
            "====>",
            "====/"
        )
        NavDirection.SHARP_RIGHT -> listOf(
            "===\\",
            "===>",
            "|  /"
        )
        NavDirection.SLIGHT_LEFT -> listOf(
            "/^^",
            "/ |",
            "  |"
        )
        NavDirection.SLIGHT_RIGHT -> listOf(
            "^^\\",
            "| \\",
            "|"
        )
        NavDirection.STRAIGHT -> listOf(
            "/^\\",
            " |",
            " |"
        )
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> listOf(
            "/--\\",
            "|  |",
            "\\/ |"
        )
        NavDirection.U_TURN_RIGHT -> listOf(
            "/--\\",
            "|  |",
            "| \\/"
        )
        NavDirection.ROUNDABOUT -> listOf(
            "/-\\",
            "| |->",
            "\\-/",
            if (exitNumber != null) "EXIT $exitNumber" else " |"
        )
        NavDirection.MERGE -> listOf(
            " ^",
            "/|\\",
            "| |"
        )
        NavDirection.KEEP_LEFT -> listOf(
            "/^",
            "| \\",
            "| |"
        )
        NavDirection.KEEP_RIGHT -> listOf(
            "^\\",
            "/ |",
            "| |"
        )
        NavDirection.RAMP_LEFT -> listOf(
            "<==",
            "| \\",
            "| |"
        )
        NavDirection.RAMP_RIGHT -> listOf(
            "==>",
            "/ |",
            "| |"
        )
        NavDirection.FLYOVER -> listOf(
            " ^",
            "/^\\",
            "| |"
        )
        NavDirection.ARRIVE -> listOf(
            "[===]",
            "|END|",
            "[===]"
        )
        NavDirection.UNKNOWN -> listOf(
            " ^",
            " |"
        )
    }

    private fun renderBoldBlockLines(direction: NavDirection, exitNumber: Int?): List<String> = when (direction) {
        NavDirection.TURN_LEFT -> listOf(
            "${FULL_WIDTH_SPACE}◢█",
            "◢███",
            "◥███",
            "${FULL_WIDTH_SPACE}◥█"
        )
        NavDirection.SHARP_LEFT -> listOf(
            "◢███",
            "◥███",
            "█${FULL_WIDTH_SPACE}█"
        )
        NavDirection.TURN_RIGHT -> listOf(
            "${FULL_WIDTH_SPACE}${FULL_WIDTH_SPACE}█◣",
            "███◣",
            "███◤",
            "${FULL_WIDTH_SPACE}${FULL_WIDTH_SPACE}█◤"
        )
        NavDirection.SHARP_RIGHT -> listOf(
            "███◣",
            "███◤",
            "█${FULL_WIDTH_SPACE}█"
        )
        NavDirection.SLIGHT_LEFT -> listOf(
            "◢██◣",
            "███◤",
            "${FULL_WIDTH_SPACE}█"
        )
        NavDirection.SLIGHT_RIGHT -> listOf(
            "◢██◣",
            "◥███",
            "█"
        )
        NavDirection.STRAIGHT -> listOf(
            "${FULL_WIDTH_SPACE}▲",
            "◢█◣",
            "${FULL_WIDTH_SPACE}█"
        )
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> listOf(
            "◢██◣",
            "█${FULL_WIDTH_SPACE}█",
            "▼${FULL_WIDTH_SPACE}█"
        )
        NavDirection.U_TURN_RIGHT -> listOf(
            "◢██◣",
            "█${FULL_WIDTH_SPACE}█",
            "█${FULL_WIDTH_SPACE}▼"
        )
        NavDirection.ROUNDABOUT -> listOf(
            "◢█◣",
            "█${FULL_WIDTH_SPACE}█→",
            "◥█◤",
            if (exitNumber != null) "EX $exitNumber" else "${FULL_WIDTH_SPACE}█"
        )
        NavDirection.MERGE -> listOf(
            "${FULL_WIDTH_SPACE}▲",
            "◢█◣",
            "◢${FULL_WIDTH_SPACE}◣"
        )
        NavDirection.KEEP_LEFT -> listOf(
            "▲",
            "◢█◣",
            "█${FULL_WIDTH_SPACE}█"
        )
        NavDirection.KEEP_RIGHT -> listOf(
            "▲",
            "◢█◣",
            "█${FULL_WIDTH_SPACE}█"
        )
        NavDirection.RAMP_LEFT -> listOf(
            "◢██",
            "◥██",
            "▲${FULL_WIDTH_SPACE}█"
        )
        NavDirection.RAMP_RIGHT -> listOf(
            "██◣",
            "██◤",
            "█${FULL_WIDTH_SPACE}▲"
        )
        NavDirection.FLYOVER -> listOf(
            "${FULL_WIDTH_SPACE}▲",
            "◢█◣",
            "◢███◣"
        )
        NavDirection.ARRIVE -> listOf(
            "███",
            "END",
            "███"
        )
        NavDirection.UNKNOWN -> listOf(
            "▲",
            "█"
        )
    }
}
