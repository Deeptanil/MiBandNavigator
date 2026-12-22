package com.satvik.mibandnavigator

enum class ArrowStyle {
    ASCII_4_LINE,
    COMPACT_1_LINE,
    BOLD_BLOCK
}

data class BandMessage(
    val title: String,
    val body: String
)

object ArrowArt {
    private const val MAX_ASCII_LINE_LENGTH = 10
    private const val MAX_BOLD_LINE_LENGTH = 22
    private const val MAX_ROAD_LENGTH = 12
    private const val MAX_TITLE_SINGLE_LINE = 10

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

    fun formatNotification(navData: NavData, compactMode: Boolean): BandMessage =
        formatNotification(
            navData = navData,
            style = if (compactMode) ArrowStyle.COMPACT_1_LINE else ArrowStyle.ASCII_4_LINE
        )

    fun formatNotification(navData: NavData, style: ArrowStyle): BandMessage {
        val title = formatTitle(navData)
        val arrowBlock = renderArrow(navData.direction, style, navData.exitNumber)
        val road = truncateRoadName(navData.roadName)
        val bottomLine = formatBottomLine(navData.eta, navData.totalDistance)

        val bodyParts = buildList {
            add(arrowBlock)
            if (road.isNotEmpty()) add(road)
            if (bottomLine.isNotEmpty()) add(bottomLine)
        }

        // Leading newline prevents Gadgetbridge from gluing line 1 of the arrow onto "title: "
        return BandMessage(
            title = title,
            body = "\n" + bodyParts.joinToString("\n")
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

    fun formatBottomLine(eta: String, totalDistance: String): String {
        val cleanEta = eta.trim()
            .replace('\t', ' ')
            .replace(Regex("\\s+"), " ")
        val cleanDist = totalDistance.trim()
            .replace('\t', ' ')
            .replace(Regex("\\s+"), "")
            .uppercase()

        val etaPart = when {
            cleanEta.isEmpty() -> ""
            cleanEta.startsWith("ETA", ignoreCase = true) -> cleanEta.uppercase()
            else -> cleanEta.uppercase()
        }

        return when {
            etaPart.isNotEmpty() && cleanDist.isNotEmpty() -> "$etaPart | $cleanDist"
            etaPart.isNotEmpty() -> if (etaPart.contains(":")) "ETA $etaPart" else etaPart
            cleanDist.isNotEmpty() -> cleanDist
            else -> ""
        }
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
            "◢█████",
            "◥█████"
        )
        NavDirection.SHARP_LEFT -> listOf(
            "◢████",
            "◥████",
            "█   █"
        )
        NavDirection.TURN_RIGHT -> listOf(
            "█████◣",
            "█████◤"
        )
        NavDirection.SHARP_RIGHT -> listOf(
            "████◣",
            "████◤",
            "█   █"
        )
        NavDirection.SLIGHT_LEFT -> listOf(
            "◢██◣",
            "███◤",
            "  █"
        )
        NavDirection.SLIGHT_RIGHT -> listOf(
            "◢██◣",
            "◥███",
            "█"
        )
        NavDirection.STRAIGHT -> listOf(
            " ▲",
            "◢█◣",
            " █"
        )
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> listOf(
            "◢██◣",
            "█  █",
            "▼  █"
        )
        NavDirection.U_TURN_RIGHT -> listOf(
            "◢██◣",
            "█  █",
            "█  ▼"
        )
        NavDirection.ROUNDABOUT -> listOf(
            "◢█◣",
            "█ █→",
            "◥█◤",
            if (exitNumber != null) "EXIT $exitNumber" else " █"
        )
        NavDirection.MERGE -> listOf(
            " ▲",
            "◢█◣",
            "◢ █ ◣"
        )
        NavDirection.KEEP_LEFT -> listOf(
            "▲",
            "◢█◣",
            "█ █"
        )
        NavDirection.KEEP_RIGHT -> listOf(
            "▲",
            "◢█◣",
            "█ █"
        )
        NavDirection.RAMP_LEFT -> listOf(
            "◢███",
            "◥███",
            "▲  █"
        )
        NavDirection.RAMP_RIGHT -> listOf(
            "███◣",
            "███◤",
            "█  ▲"
        )
        NavDirection.FLYOVER -> listOf(
            " ▲",
            "◢█◣",
            "◢███◣"
        )
        NavDirection.ARRIVE -> listOf(
            "█████",
            "█END█",
            "█████"
        )
        NavDirection.UNKNOWN -> listOf(
            "▲",
            "█"
        )
    }
}
