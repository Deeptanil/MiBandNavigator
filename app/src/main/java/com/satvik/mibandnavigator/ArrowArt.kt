package com.satvik.mibandnavigator

import android.content.SharedPreferences
import java.util.Calendar

enum class ArrowStyle {
    ASCII_4_LINE,
    COMPACT_1_LINE,
    BOLD_BLOCK,
    PIXEL_TILES
}

data class BandMessage(
    val title: String,
    val body: String
) {
    val fullText: String
        get() = if (title.isBlank()) body else "$title:$body"
}

object ArrowArt {
    private const val MAX_ASCII_LINE_LENGTH = 10
    private const val MAX_BOLD_LINE_LENGTH = 12
    private const val MAX_ROAD_LENGTH = 10
    private const val MAX_TOTAL_LINES = 11
    private const val NO_SCROLL_LINES = 9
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

    fun styleFromPrefs(prefs: SharedPreferences): ArrowStyle = when {
        prefs.getBoolean("compact_mode", false) -> ArrowStyle.COMPACT_1_LINE
        prefs.getBoolean("pixel_tile_arrows", false) -> ArrowStyle.PIXEL_TILES
        prefs.getBoolean("bold_block_arrows", false) -> ArrowStyle.BOLD_BLOCK
        else -> ArrowStyle.ASCII_4_LINE
    }

    fun saveStyleToPrefs(prefs: SharedPreferences, style: ArrowStyle) {
        prefs.edit()
            .putBoolean("compact_mode", style == ArrowStyle.COMPACT_1_LINE)
            .putBoolean("pixel_tile_arrows", style == ArrowStyle.PIXEL_TILES)
            .putBoolean("bold_block_arrows", style == ArrowStyle.BOLD_BLOCK)
            .apply()
    }

    fun renderArrow(
        direction: NavDirection,
        style: ArrowStyle,
        exitNumber: Int? = null
    ): String {
        val lines = when (style) {
            ArrowStyle.COMPACT_1_LINE -> listOf(renderCompactLine(direction, exitNumber))
            ArrowStyle.ASCII_4_LINE -> renderBigLines(direction, exitNumber)
            ArrowStyle.BOLD_BLOCK -> renderBoldBlockLines(direction, exitNumber)
            ArrowStyle.PIXEL_TILES -> renderPixelTileLines(direction)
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
        nowMinutesOfDay: Int? = currentMinutesOfDay(),
        showRoadName: Boolean = true
    ): BandMessage = formatNotification(
        navData = navData,
        style = if (compactMode) ArrowStyle.COMPACT_1_LINE else ArrowStyle.ASCII_4_LINE,
        nowMinutesOfDay = nowMinutesOfDay,
        showRoadName = showRoadName
    )

    fun formatNotification(
        navData: NavData,
        style: ArrowStyle,
        nowMinutesOfDay: Int? = currentMinutesOfDay(),
        showRoadName: Boolean = true
    ): BandMessage {
        val distLine = formatDistanceTag(navData.distance, navData.distanceMeters)
        val actionLine = formatActionTag(navData.direction, navData.exitNumber)
        val effectiveArrowDir = if (navData.direction == NavDirection.ROUNDABOUT && navData.roundaboutDirection != null) {
            navData.roundaboutDirection
        } else {
            navData.direction
        }
        val arrowBlock = if (style == ArrowStyle.PIXEL_TILES && navData.direction == NavDirection.ROUNDABOUT) {
            renderPixelTileRoundabout(navData.roundaboutDirection).joinToString("\n")
        } else {
            renderArrow(effectiveArrowDir, style, navData.exitNumber)
        }
        val road = truncateRoadName(navData.roadName)
        val timeLeft = formatTimeLeft(navData.eta, nowMinutesOfDay)
        val blankLine = if (style == ArrowStyle.BOLD_BLOCK) FULL_WIDTH_SPACE.toString() else " "

        val hasExtraContext = navData.nextInstruction.isNotEmpty() || navData.direction == NavDirection.ROUNDABOUT
        val footerLines = when {
            navData.nextInstruction.isNotEmpty() -> listOf(blankLine, navData.nextInstruction.take(10))
            navData.direction == NavDirection.ROUNDABOUT -> buildList {
                add(blankLine)
                if (navData.exitNumber != null) add("EXIT ${navData.exitNumber}")
                if (showRoadName && road.isNotEmpty()) add(road)
            }
            navData.direction == NavDirection.ARRIVE_LEFT -> buildList {
                add(blankLine)
                add("END LEFT")
                if (showRoadName && road.isNotEmpty()) add(road)
            }
            navData.direction == NavDirection.ARRIVE_RIGHT -> buildList {
                add(blankLine)
                add("END RIGHT")
                if (showRoadName && road.isNotEmpty()) add(road)
            }
            else -> buildList {
                if (showRoadName) {
                    if (road.isNotEmpty()) add(road)
                } else {
                    add(blankLine)
                }
                if (!hasExtraContext && timeLeft.isNotEmpty()) add(timeLeft)
            }
        }

        val bodyParts = buildList {
            add(arrowBlock)
            if (distLine.isNotEmpty()) add(distLine)
            addAll(footerLines)
        }

        // Start body on a new line so Gadgetbridge doesn't shift line 1 of the arrow after "title:"
        val rawBody = "\n" + bodyParts.joinToString("\n")
        val maxBodyLines = (MAX_TOTAL_LINES - 1).coerceAtLeast(1)
        val cappedBody = rawBody.split("\n").take(maxBodyLines).joinToString("\n")

        return BandMessage(
            title = actionLine,
            body = cappedBody
        )
    }

    fun formatTitle(navData: NavData): String {
        val distTag = formatDistanceTag(navData.distance, navData.distanceMeters)
        val actionTag = formatActionTag(navData.direction, navData.exitNumber)
        return "$distTag\n$actionTag".trim()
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
            return "${hrMinMatch.groupValues[1]}h ${hrMinMatch.groupValues[2]}m"
        }

        val minMatch = Regex("(?i)^(?:in\\s+)?(\\d+)\\s*(?:min|mins|m)(?:\\s*\\(.*\\))?$").find(cleanEta)
        if (minMatch != null) {
            return "${minMatch.groupValues[1]} mins"
        }

        if (Regex("(?i)^\\d+\\s*(?:sec|secs|s)$").containsMatchIn(cleanEta)) {
            return "< 1 min"
        }

        val clockMatch = Regex("(?i)(\\d{1,2}):(\\d{2})(?:\\s*(am|pm))?").find(cleanEta)
        if (clockMatch != null && nowMinutesOfDay != null) {
            val rawHh = clockMatch.groupValues[1].toIntOrNull()
            val mm = clockMatch.groupValues[2].toIntOrNull()
            val amPm = clockMatch.groupValues[3].lowercase()
            if (rawHh != null && mm != null && rawHh in 0..23 && mm in 0..59) {
                val diff = if (amPm.isNotEmpty()) {
                    val hh24 = when {
                        amPm == "pm" && rawHh < 12 -> rawHh + 12
                        amPm == "am" && rawHh == 12 -> 0
                        else -> rawHh
                    }
                    (hh24 * 60 + mm - nowMinutesOfDay + 24 * 60) % (24 * 60)
                } else if (rawHh in 1..12) {
                    // Phone/Maps may emit 12-hour clock without AM/PM (e.g., "11:55" at 23:50)
                    val candidateA = (rawHh * 60 + mm - nowMinutesOfDay + 24 * 60) % (24 * 60)
                    val altHh = if (rawHh == 12) 0 else rawHh + 12
                    val candidateB = (altHh * 60 + mm - nowMinutesOfDay + 24 * 60) % (24 * 60)
                    minOf(candidateA, candidateB)
                } else {
                    (rawHh * 60 + mm - nowMinutesOfDay + 24 * 60) % (24 * 60)
                }
                return if (diff >= 60) {
                    "${diff / 60}h ${diff % 60}m"
                } else {
                    "$diff mins"
                }
            }
        }

        return cleanEta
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
        val distMatch = Regex("(?i)\\b(\\d+(?:\\.\\d+)?\\s*(?:km|m|mi|ft))\\b").find(trimmed)
        if (distMatch != null) {
            return distMatch.groupValues[1].replace(Regex("\\s+"), "").uppercase()
        }
        if (distanceMeters != null) {
            return if (distanceMeters >= 1000) {
                val km = distanceMeters / 1000.0
                "${"%.1f".format(km)}KM"
            } else {
                "${distanceMeters}M"
            }
        }
        return ""
    }

    private fun formatActionTag(direction: NavDirection, exitNumber: Int?): String = when (direction) {
        NavDirection.TURN_LEFT, NavDirection.TURN_RIGHT -> "TURN"
        NavDirection.SHARP_LEFT, NavDirection.SHARP_RIGHT -> "SHARP"
        NavDirection.SLIGHT_LEFT, NavDirection.SLIGHT_RIGHT -> "SLIGHT"
        NavDirection.STRAIGHT -> "STRAIGHT"
        NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "UTURN"
        NavDirection.ROUNDABOUT -> "ROUNDABOUT"
        NavDirection.MERGE -> "MERGE"
        NavDirection.KEEP_LEFT, NavDirection.KEEP_RIGHT -> "KEEP"
        NavDirection.RAMP_LEFT, NavDirection.RAMP_RIGHT -> "RAMP"
        NavDirection.FLYOVER -> "FLYOVER"
        NavDirection.ARRIVE, NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT -> "ARRIVE"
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
        NavDirection.ARRIVE_LEFT -> "<[END]"
        NavDirection.ARRIVE_RIGHT -> "[END]>"
        NavDirection.UNKNOWN -> "---"
    }

    private fun renderBigLines(direction: NavDirection, exitNumber: Int?): List<String> {
        val leftArrow = listOf("/====", "<====", "\\====")
        val rightArrow = listOf("====\\", "====>", "====/")
        val upArrow = listOf("/^\\", " |", " |")

        return when (direction) {
            NavDirection.TURN_LEFT,
            NavDirection.SHARP_LEFT,
            NavDirection.SLIGHT_LEFT,
            NavDirection.KEEP_LEFT,
            NavDirection.RAMP_LEFT,
            NavDirection.U_TURN,
            NavDirection.U_TURN_LEFT,
            NavDirection.ARRIVE_LEFT -> leftArrow

            NavDirection.TURN_RIGHT,
            NavDirection.SHARP_RIGHT,
            NavDirection.SLIGHT_RIGHT,
            NavDirection.KEEP_RIGHT,
            NavDirection.RAMP_RIGHT,
            NavDirection.U_TURN_RIGHT,
            NavDirection.ARRIVE_RIGHT -> rightArrow

            NavDirection.STRAIGHT,
            NavDirection.FLYOVER,
            NavDirection.MERGE -> upArrow

            NavDirection.ROUNDABOUT -> listOf(
                "/-\\",
                "| |->",
                "\\-/",
                if (exitNumber != null) "EXIT $exitNumber" else " |"
            )
            NavDirection.ARRIVE -> listOf("[===]", "|END|", "[===]")
            NavDirection.UNKNOWN -> listOf(" ^", " |")
        }
    }

    private fun renderBoldBlockLines(direction: NavDirection, exitNumber: Int?): List<String> {
        val pad2 = "$FULL_WIDTH_SPACE$FULL_WIDTH_SPACE"
        val pad3 = "$pad2$FULL_WIDTH_SPACE"
        val pad4 = "$pad3$FULL_WIDTH_SPACE"
        val leftArrow = listOf(
            "${pad3}◢█",
            "${pad2}◢███",
            "${pad2}◥███",
            "${pad3}◥█"
        )
        val rightArrow = listOf(
            "${pad3}█◣",
            "${pad2}███◣",
            "${pad2}███◤",
            "${pad3}█◤"
        )
        val upArrow = listOf(
            "${pad3}◢◣",
            "${pad2}◢██◣",
            "${pad3}██",
            "${pad3}██"
        )

        return when (direction) {
            NavDirection.TURN_LEFT,
            NavDirection.SHARP_LEFT,
            NavDirection.SLIGHT_LEFT,
            NavDirection.KEEP_LEFT,
            NavDirection.RAMP_LEFT,
            NavDirection.U_TURN,
            NavDirection.U_TURN_LEFT,
            NavDirection.ARRIVE_LEFT -> leftArrow

            NavDirection.TURN_RIGHT,
            NavDirection.SHARP_RIGHT,
            NavDirection.SLIGHT_RIGHT,
            NavDirection.KEEP_RIGHT,
            NavDirection.RAMP_RIGHT,
            NavDirection.U_TURN_RIGHT,
            NavDirection.ARRIVE_RIGHT -> rightArrow

            NavDirection.STRAIGHT,
            NavDirection.FLYOVER,
            NavDirection.MERGE -> upArrow

            NavDirection.ROUNDABOUT -> listOf(
                "${pad3}◢█◣",
                "${pad3}█${FULL_WIDTH_SPACE}█==>",
                "${pad3}◥█◤",
                if (exitNumber != null) "${pad3}EX $exitNumber" else "${pad3}██"
            )
            NavDirection.ARRIVE -> listOf(
                "${pad3}███",
                "${pad3}END",
                "${pad3}███"
            )
            NavDirection.UNKNOWN -> listOf("${pad3}██", "${pad3}██")
        }
    }

    private fun renderPixelTileRoundabout(exitDir: NavDirection?): List<String> {
        val rows = when (exitDir) {
            NavDirection.TURN_LEFT,
            NavDirection.SHARP_LEFT,
            NavDirection.SLIGHT_LEFT,
            NavDirection.KEEP_LEFT -> listOf("\u4E00\u4E56\u4E00", "\u4E57\u4E58\u4E5B", "\u4E5C\u4E5D\u4E5F")
            NavDirection.TURN_RIGHT,
            NavDirection.SHARP_RIGHT,
            NavDirection.SLIGHT_RIGHT,
            NavDirection.KEEP_RIGHT -> listOf("\u4E00\u4E56\u4E00", "\u4E62\u4E58\u4E63", "\u4E64\u4E5D\u4E67")
            else -> listOf("\u4E68\u4E69\u4E6A", "\u4E62\u4E58\u4E5B", "\u4E64\u4E5D\u4E5F")
        }
        return rows.map { "   $it" }
    }

    private fun renderPixelTileLines(direction: NavDirection): List<String> {
        val pad = when (direction) {
            NavDirection.ARRIVE_LEFT -> ""
            NavDirection.ARRIVE_RIGHT -> "    "
            NavDirection.TURN_LEFT,
            NavDirection.TURN_RIGHT,
            NavDirection.U_TURN,
            NavDirection.U_TURN_LEFT,
            NavDirection.U_TURN_RIGHT,
            NavDirection.ROUNDABOUT -> "   "
            else -> "  "
        }
        val rows = when (direction) {
            NavDirection.TURN_LEFT -> listOf("\u4E01\u4E02\u4E00", "\u4E03\u4E04\u4E00", "\u4E00\u4E05\u4E00")
            NavDirection.TURN_RIGHT -> listOf("\u4E00\u4E06\u4E08", "\u4E00\u4E09\u4E0A", "\u4E00\u4E0C\u4E00")
            NavDirection.SLIGHT_LEFT, NavDirection.RAMP_LEFT -> listOf("\u4E0F\u4E10\u4E00", "\u4E11\u4E12\u4E14", "\u4E00\u4E15\u4E16")
            NavDirection.SLIGHT_RIGHT, NavDirection.RAMP_RIGHT -> listOf("\u4E00\u4E17\u4E18", "\u4E19\u4E1A\u4E1B", "\u4E1C\u4E1D\u4E00")
            NavDirection.SHARP_LEFT -> listOf("\u4E00\u4E1E\u4E1F", "\u4E20\u4E21\u4E22", "\u4E23\u4E24\u4E25")
            NavDirection.SHARP_RIGHT -> listOf("\u4E26\u4E27\u4E00", "\u4E2A\u4E2E\u4E2F", "\u4E30\u4E34\u4E35")
            NavDirection.STRAIGHT, NavDirection.FLYOVER, NavDirection.UNKNOWN -> listOf("\u4E38\u4E39\u4E3B", "\u4E00\u4E3C\u4E00", "\u4E00\u4E3D\u4E00")
            NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> listOf("\u4E3E\u4E40\u4E41", "\u4E42\u4E45\u4E46", "\u4E47\u4E48\u4E49")
            NavDirection.U_TURN_RIGHT -> listOf("\u4E4B\u4E4D\u4E4E", "\u4E4F\u4E51\u4E52", "\u4E53\u4E54\u4E55")
            NavDirection.ROUNDABOUT -> listOf("\u4E68\u4E69\u4E6A", "\u4E62\u4E58\u4E5B", "\u4E64\u4E5D\u4E5F")
            NavDirection.MERGE -> listOf("\u4E6B\u4E6C\u4E6D", "\u4E6E\u4E6F\u4E71", "\u4E72\u4E73\u4E74")
            NavDirection.KEEP_LEFT -> listOf("\u4E75\u4E76\u4E77", "\u4E78\u4E79\u4E7A", "\u4E00\u4E7B\u4E00")
            NavDirection.KEEP_RIGHT -> listOf("\u4E7C\u4E7D\u4E7E", "\u4E7F\u4E80\u4E81", "\u4E00\u4E7B\u4E00")
            NavDirection.ARRIVE_LEFT -> listOf("\u4E82\u4E83\u4E00", "\u4E84\u4E89\u4E00", "\u4E8A\u4E8B\u4E00")
            NavDirection.ARRIVE_RIGHT -> listOf("\u4E00\u4E8C\u4E8D", "\u4E00\u4E8E\u4E8F", "\u4E00\u4E90\u4E92")
            NavDirection.ARRIVE -> listOf("\u4E93\u4E94\u4E95", "\u4E96\u4E97\u4E98", "\u4E00\u4E99\u4E00")
        }
        return rows.map { "$pad$it" }
    }
}
