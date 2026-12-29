package com.satvik.mibandnavigator

import android.content.SharedPreferences
import java.util.Calendar

enum class ArrowStyle {
    ASCII_4_LINE,
    COMPACT_1_LINE,
    BOLD_BLOCK,
    PIXEL_TILES,
    ZEPP_MINI_APP,
    IMAGE_NOTIFICATION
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
        prefs.getBoolean("zepp_mini_app_arrows", false) -> ArrowStyle.ZEPP_MINI_APP
        prefs.getBoolean("pixel_tile_arrows", false) -> ArrowStyle.PIXEL_TILES
        prefs.getBoolean("image_notif_arrows", false) -> ArrowStyle.IMAGE_NOTIFICATION
        prefs.getBoolean("bold_block_arrows", false) -> ArrowStyle.BOLD_BLOCK
        else -> ArrowStyle.ASCII_4_LINE
    }

    fun saveStyleToPrefs(prefs: SharedPreferences, style: ArrowStyle) {
        prefs.edit()
            .putBoolean("compact_mode", style == ArrowStyle.COMPACT_1_LINE)
            .putBoolean("zepp_mini_app_arrows", style == ArrowStyle.ZEPP_MINI_APP)
            .putBoolean("pixel_tile_arrows", style == ArrowStyle.PIXEL_TILES)
            .putBoolean("image_notif_arrows", style == ArrowStyle.IMAGE_NOTIFICATION)
            .putBoolean("bold_block_arrows", style == ArrowStyle.BOLD_BLOCK)
            .apply()
    }

    fun availableStylesForDevice(
        deviceModel: WatchDeviceModel,
        zeppBridgeEnabled: Boolean
    ): List<ArrowStyle> {
        if (deviceModel.profile == BandDisplayProfile.TINY_3) {
            return listOf(ArrowStyle.COMPACT_1_LINE)
        }
        return buildList {
            add(ArrowStyle.COMPACT_1_LINE)
            add(ArrowStyle.ASCII_4_LINE)
            if (deviceModel.supportsBoldBlocks) {
                add(ArrowStyle.BOLD_BLOCK)
            }
            if (deviceModel.profile.supportsPixelTiles) {
                add(ArrowStyle.PIXEL_TILES)
            }
            if (deviceModel.supportsZeppOs && zeppBridgeEnabled) {
                add(ArrowStyle.ZEPP_MINI_APP)
            }
            if (deviceModel.supportsImageNotifications) {
                add(ArrowStyle.IMAGE_NOTIFICATION)
            }
        }
    }

    fun resolveCompatibleStyle(
        requested: ArrowStyle,
        deviceModel: WatchDeviceModel,
        zeppBridgeEnabled: Boolean
    ): ArrowStyle {
        val available = availableStylesForDevice(deviceModel, zeppBridgeEnabled)
        if (requested in available) return requested
        return when {
            ArrowStyle.BOLD_BLOCK in available -> ArrowStyle.BOLD_BLOCK
            ArrowStyle.ASCII_4_LINE in available -> ArrowStyle.ASCII_4_LINE
            else -> available.first()
        }
    }

    fun renderArrow(
        direction: NavDirection,
        style: ArrowStyle,
        exitNumber: Int? = null,
        profile: BandDisplayProfile = BandDisplayProfile.COMPACT_4_5
    ): String {
        val effectiveStyle = when {
            profile == BandDisplayProfile.TINY_3 -> ArrowStyle.COMPACT_1_LINE
            style == ArrowStyle.ZEPP_MINI_APP -> ArrowStyle.BOLD_BLOCK
            style == ArrowStyle.PIXEL_TILES && !profile.supportsPixelTiles -> ArrowStyle.BOLD_BLOCK
            style == ArrowStyle.IMAGE_NOTIFICATION -> ArrowStyle.ASCII_4_LINE
            else -> style
        }
        val lines = when (effectiveStyle) {
            ArrowStyle.COMPACT_1_LINE -> listOf(renderCompactLine(direction, exitNumber))
            ArrowStyle.ASCII_4_LINE, ArrowStyle.IMAGE_NOTIFICATION -> renderScaledAsciiLines(direction, exitNumber, profile)
            ArrowStyle.BOLD_BLOCK, ArrowStyle.ZEPP_MINI_APP -> renderScaledBoldLines(direction, exitNumber, profile)
            ArrowStyle.PIXEL_TILES -> renderPixelTileLines(direction)
        }

        val maxLineLen = if (effectiveStyle == ArrowStyle.BOLD_BLOCK) {
            profile.maxBoldLineLength
        } else {
            profile.maxArrowLineLength
        }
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
        showRoadName: Boolean = true,
        showEta: Boolean = true
    ): BandMessage = formatNotification(
        navData = navData,
        style = if (compactMode) ArrowStyle.COMPACT_1_LINE else ArrowStyle.ASCII_4_LINE,
        nowMinutesOfDay = nowMinutesOfDay,
        showRoadName = showRoadName,
        showEta = showEta
    )

    fun formatNotification(
        navData: NavData,
        style: ArrowStyle,
        nowMinutesOfDay: Int? = currentMinutesOfDay(),
        showRoadName: Boolean = true,
        showEta: Boolean = true,
        profile: BandDisplayProfile = BandDisplayProfile.COMPACT_4_5,
        useIdeographicSpace: Boolean = true,
        leadingNewline: Boolean = true,
        padHiddenLines: Boolean = true,
        maxPayloadBytes: Int? = null,
        showTotalDistance: Boolean = false,
        showHazards: Boolean = false,
        customLineWidth: Int? = null,
        customMaxRoadLength: Int? = null,
        customMaxTotalLines: Int? = null,
        useHazardSymbol: Boolean = false
    ): BandMessage {
        val lineWidthChars = customLineWidth?.coerceIn(8, 28) ?: profile.lineWidthChars
        val maxRoadLength = customMaxRoadLength?.coerceIn(6, 26) ?: profile.maxRoadLength
        val maxTotalLines = customMaxTotalLines?.coerceIn(4, 18) ?: profile.maxTotalLines
        val effectiveStyle = when {
            profile == BandDisplayProfile.TINY_3 -> ArrowStyle.COMPACT_1_LINE
            style == ArrowStyle.ZEPP_MINI_APP -> ArrowStyle.BOLD_BLOCK
            style == ArrowStyle.PIXEL_TILES && !profile.supportsPixelTiles -> ArrowStyle.BOLD_BLOCK
            style == ArrowStyle.IMAGE_NOTIFICATION -> ArrowStyle.ASCII_4_LINE
            else -> style
        }
        val distLine = formatDistanceTag(navData.distance, navData.distanceMeters)
        val actionLine = if (showHazards && navData.hazardAlert.isNotEmpty()) {
            if (maxRoadLength <= 10) (if (useHazardSymbol) "⚠ WARN" else "WARN") else "WARNING"
        } else {
            formatActionTag(navData.direction, navData.exitNumber, maxRoadLength)
        }
        val effectiveArrowDir = if (navData.direction == NavDirection.ROUNDABOUT && navData.roundaboutDirection != null) {
            navData.roundaboutDirection
        } else {
            navData.direction
        }
        val arrowBlock = when {
            effectiveStyle == ArrowStyle.PIXEL_TILES && navData.direction == NavDirection.ROUNDABOUT ->
                renderPixelTileRoundabout(navData.roundaboutDirection, navData.exitNumber).joinToString("\n")
            effectiveStyle == ArrowStyle.COMPACT_1_LINE ->
                centerTextForBand(renderArrow(effectiveArrowDir, effectiveStyle, navData.exitNumber, profile), lineWidthChars)
            else ->
                renderArrow(effectiveArrowDir, effectiveStyle, navData.exitNumber, profile)
        }
        val road = truncateRoadName(navData.roadName, maxLength = maxRoadLength)
        val timeLeft = formatTimeLeft(navData.eta, nowMinutesOfDay)
        val compactTotal = if (showTotalDistance && navData.totalDistance.isNotEmpty()) {
            navData.totalDistance.replace(Regex("\\s+"), "").take(maxRoadLength)
        } else ""
        val etaOrTotalText = when {
            showEta && timeLeft.isNotEmpty() && compactTotal.isNotEmpty() -> {
                val shortEta = timeLeft.replace(" mins", "m").replace(" ", "")
                val combined = "$shortEta/$compactTotal"
                when {
                    combined.length <= maxRoadLength -> combined
                    shortEta.contains("h") -> {
                        val compactHourEta = "${shortEta.substringBefore("h")}h/$compactTotal"
                        if (compactHourEta.length <= maxRoadLength) compactHourEta else timeLeft
                    }
                    else -> timeLeft
                }
            }
            showEta && timeLeft.isNotEmpty() -> timeLeft
            compactTotal.isNotEmpty() -> compactTotal
            else -> ""
        }
        val blankLine = if (effectiveStyle == ArrowStyle.BOLD_BLOCK && useIdeographicSpace) FULL_WIDTH_SPACE.toString() else " "

        val bothEtaAndRoadVisible = etaOrTotalText.isNotEmpty() && showRoadName && road.isNotEmpty()
        val footerLines = buildList {
            val primaryLine = when {
                navData.isRerouting -> centerTextForBand(if (maxRoadLength < 7) "RECALC" else "REROUTE", lineWidthChars)
                showHazards && navData.hazardAlert.isNotEmpty() -> centerTextForBand(formatHazardAlert(navData.hazardAlert, maxRoadLength, useHazardSymbol), lineWidthChars)
                navData.nextInstruction.isNotEmpty() -> centerTextForBand(abbreviateNextInstruction(navData.nextInstruction, maxRoadLength), lineWidthChars)
                navData.laneGuidance.isNotEmpty() -> centerTextForBand(formatLaneGuidance(navData.laneGuidance, maxRoadLength), lineWidthChars)
                navData.direction == NavDirection.ROUNDABOUT &&
                    !(effectiveStyle == ArrowStyle.PIXEL_TILES && navData.exitNumber in 1..8) &&
                    navData.exitNumber != null -> centerTextForBand("EXIT ${navData.exitNumber}", lineWidthChars)
                navData.direction == NavDirection.ARRIVE_LEFT -> centerTextForBand("END LEFT", lineWidthChars)
                navData.direction == NavDirection.ARRIVE_RIGHT -> centerTextForBand("END RIGHT", lineWidthChars)
                etaOrTotalText.isNotEmpty() -> centerTextForBand(etaOrTotalText, lineWidthChars)
                else -> null
            }
            val roadLine = if (showRoadName && road.isNotEmpty()) centerTextForBand(road, lineWidthChars) else null

            if (primaryLine != null) {
                add(primaryLine)
                if (roadLine != null) add(roadLine) else if (padHiddenLines) add(blankLine)
            } else if (roadLine != null) {
                // Place road name directly below distance when ETA is off so it stays visible
                add(roadLine)
                if (padHiddenLines) add(blankLine)
            } else if (padHiddenLines) {
                add(blankLine)
                add(blankLine)
            }
        }

        val formattedDistLine = if (distLine.isNotEmpty()) centerTextForBand(distLine, lineWidthChars) else ""

        val bodyParts = buildList {
            add(arrowBlock)
            if (maxPayloadBytes == null && (effectiveStyle != ArrowStyle.PIXEL_TILES || !bothEtaAndRoadVisible)) {
                add(blankLine)
            }
            if (formattedDistLine.isNotEmpty()) add(formattedDistLine)
            if (maxPayloadBytes == null && effectiveStyle == ArrowStyle.COMPACT_1_LINE) add(blankLine)
            if (maxPayloadBytes == null && !bothEtaAndRoadVisible && profile.extraVerticalSpaces > 0) {
                repeat(profile.extraVerticalSpaces) { add(blankLine) }
            }
            addAll(footerLines)
        }

        // Start body on a new line for Huami/Gadgetbridge so line 1 isn't shifted after "title:"
        val rawBody = (if (leadingNewline) "\n" else "") + bodyParts.joinToString("\n")
        val maxBodyLines = (maxTotalLines - 1).coerceAtLeast(1)
        val asciiReplacement = if (maxPayloadBytes != null) " " else "  "
        var cappedBody = rawBody.split("\n").take(maxBodyLines).joinToString("\n")
            .let { if (useIdeographicSpace) it else it.replace(FULL_WIDTH_SPACE.toString(), asciiReplacement) }

        if (maxPayloadBytes != null) {
            val allowedBodyBytes = (maxPayloadBytes - actionLine.toByteArray(Charsets.UTF_8).size - 2).coerceAtLeast(24)
            if (cappedBody.toByteArray(Charsets.UTF_8).size > allowedBodyBytes) {
                val compactLines = cappedBody.lines().map { it.trim() }.filter { it.isNotEmpty() }
                cappedBody = compactLines.joinToString("\n")
                while (cappedBody.toByteArray(Charsets.UTF_8).size > allowedBodyBytes && cappedBody.isNotEmpty()) {
                    cappedBody = cappedBody.dropLast(1)
                }
            }
        }

        return BandMessage(
            title = actionLine,
            body = cappedBody
        )
    }

    private fun centerTextForBand(text: String, lineWidth: Int = 11): String {
        val spaces = ((lineWidth - text.length) / 2).coerceIn(1, (lineWidth / 2).coerceAtLeast(1))
        return FULL_WIDTH_SPACE.toString().repeat(spaces) + text
    }

    fun formatTitle(navData: NavData, maxChars: Int = 11): String {
        val distTag = formatDistanceTag(navData.distance, navData.distanceMeters)
        val actionTag = formatActionTag(navData.direction, navData.exitNumber, if (maxChars <= 10) 8 else maxChars)
        if (maxChars <= 10) {
            return listOf(distTag, actionTag).filter { it.isNotEmpty() }.joinToString(" ").take(maxChars).trim()
        }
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
        val distMatch = Regex("(?i)\\b(\\d+(?:\\.\\d+)?\\s*(?:km|m|mi|ft|yds?))\\b").find(trimmed)
        if (distMatch != null) {
            return distMatch.groupValues[1].replace(Regex("\\s+"), "").uppercase().replace("YDS", "YD")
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

    fun formatLaneGuidance(rawGuidance: String, maxChars: Int): String {
        val clean = rawGuidance.trim()
        if (clean.isEmpty() || maxChars <= 0) return ""
        val result = when {
            clean.startsWith("LANE:") -> {
                val parts = clean.split(":")
                val side = parts.getOrNull(1) ?: "ANY"
                val count = parts.getOrNull(2)?.toIntOrNull() ?: 1
                if (maxChars <= 10) {
                    when (side) {
                        "L" -> if (count > 1) "${count}L LANES" else "LEFT LANE"
                        "R" -> if (count > 1) "${count}R LANES" else "RGHT LANE"
                        "M" -> "MID LANE"
                        else -> "ANY LANE"
                    }.let { candidate ->
                        if (candidate.length <= maxChars) candidate else when (side) {
                            "L" -> if (count > 1) "${count}L LN" else "L LANE"
                            "R" -> if (count > 1) "${count}R LN" else "R LANE"
                            "M" -> "MID LN"
                            else -> "ANY LN"
                        }
                    }
                } else {
                    when (side) {
                        "L" -> if (count > 1) "USE $count LEFT LANES" else "USE LEFT LANE"
                        "R" -> if (count > 1) "USE $count RIGHT LANES" else "USE RIGHT LANE"
                        "M" -> "USE MIDDLE LANE"
                        else -> "USE ANY LANE"
                    }.let { candidate ->
                        if (candidate.length <= maxChars) candidate else when (side) {
                            "L" -> if (count > 1) "USE $count LEFT" else "LEFT LANE"
                            "R" -> if (count > 1) "USE $count RIGHT" else "RIGHT LANE"
                            "M" -> "MIDDLE LANE"
                            else -> "ANY LANE"
                        }
                    }
                }
            }
            clean.startsWith("EXIT:") -> {
                val id = clean.removePrefix("EXIT:").uppercase()
                val candidate = if (maxChars >= 13) "HWY EXIT $id" else "EXIT $id"
                if (candidate.length <= maxChars) candidate else "EX $id"
            }
            else -> clean.uppercase()
        }
        return result.replace('\n', ' ').take(maxChars).trimEnd()
    }

    fun formatHazardAlert(rawHazard: String, maxChars: Int, useSymbol: Boolean): String {
        val prefix = if (useSymbol) "⚠" else "!"
        val upper = rawHazard.uppercase()
        val label = when {
            upper.contains("CAMERA") -> if (maxChars <= 10) "CAM" else "CAMERA"
            upper.contains("POLICE") -> if (maxChars <= 10) "POL" else "POLICE"
            upper.contains("CRASH") -> if (maxChars <= 10) "CRSH" else "CRASH"
            upper.contains("WORK") -> if (maxChars <= 10) "WRK" else "WORK"
            upper.contains("TOLL") -> "TOLL"
            else -> if (maxChars <= 10) "HAZ" else "HAZARD"
        }
        return "$prefix $label".take(maxChars).trimEnd()
    }

    private fun abbreviateNextInstruction(raw: String, maxChars: Int): String {
        if (raw.length <= maxChars) return raw
        return raw.replace("THEN ", "THN ")
            .replace("LEFT", "L")
            .replace("RIGHT", "R")
            .replace(" ", "")
            .take(maxChars)
            .trimEnd()
    }

    private fun formatActionTag(direction: NavDirection, exitNumber: Int?, maxChars: Int = 11): String {
        if (maxChars <= 8) {
            return when (direction) {
                NavDirection.TURN_LEFT -> "L"
                NavDirection.TURN_RIGHT -> "R"
                NavDirection.SHARP_LEFT -> "SHP L"
                NavDirection.SHARP_RIGHT -> "SHP R"
                NavDirection.SLIGHT_LEFT -> "SLT L"
                NavDirection.SLIGHT_RIGHT -> "SLT R"
                NavDirection.STRAIGHT -> "STR"
                NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> "UTRN"
                NavDirection.ROUNDABOUT -> if (exitNumber != null) "RND E$exitNumber" else "RND"
                NavDirection.MERGE -> "MRG"
                NavDirection.KEEP_LEFT -> "KP L"
                NavDirection.KEEP_RIGHT -> "KP R"
                NavDirection.RAMP_LEFT -> "RMP L"
                NavDirection.RAMP_RIGHT -> "RMP R"
                NavDirection.FLYOVER -> "FLY"
                NavDirection.ARRIVE, NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT -> "END"
                NavDirection.UNKNOWN -> "NAV"
            }
        }
        return when (direction) {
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

    private fun renderScaledAsciiLines(
        direction: NavDirection,
        exitNumber: Int?,
        profile: BandDisplayProfile
    ): List<String> = when (profile) {
        BandDisplayProfile.TINY_3 -> listOf(renderCompactLine(direction, exitNumber))
        BandDisplayProfile.COMPACT_4_5 -> renderBigLines(direction, exitNumber)
        BandDisplayProfile.MEDIUM_6 -> renderLargeAsciiLines(direction, exitNumber, padCount = 3, tall = false)
        BandDisplayProfile.WIDE_7_8_9 -> renderLargeAsciiLines(direction, exitNumber, padCount = 4, tall = true)
    }

    private fun renderScaledBoldLines(
        direction: NavDirection,
        exitNumber: Int?,
        profile: BandDisplayProfile
    ): List<String> = when (profile) {
        BandDisplayProfile.TINY_3 -> listOf(renderCompactLine(direction, exitNumber))
        BandDisplayProfile.COMPACT_4_5 -> renderBoldBlockLines(direction, exitNumber)
        BandDisplayProfile.MEDIUM_6 -> renderLargeBoldLines(direction, exitNumber, padCount = 3, tall = false)
        BandDisplayProfile.WIDE_7_8_9 -> renderLargeBoldLines(direction, exitNumber, padCount = 4, tall = true)
    }

    private fun renderLargeAsciiLines(
        direction: NavDirection,
        exitNumber: Int?,
        padCount: Int,
        tall: Boolean
    ): List<String> {
        val p = FULL_WIDTH_SPACE.toString().repeat(padCount)
        val pWide = FULL_WIDTH_SPACE.toString().repeat((padCount - 1).coerceAtLeast(1))
        val leftArrow = if (tall) {
            listOf("$p   /===", "$p  /====", "$p<======", "$p  \\====", "$p   \\===", "$p     ||")
        } else {
            listOf("$p  /===", "$p<=====", "$p  \\===", "$p    ||", "$p    ||")
        }
        val rightArrow = if (tall) {
            listOf("$p===\\   ", "$p====\\  ", "$p======>", "$p====/  ", "$p===/   ", "$p||")
        } else {
            listOf("$p===\\  ", "$p=====>", "$p===/  ", "$p||", "$p||")
        }
        val upArrow = if (tall) {
            listOf("$p  /\\  ", "$p /||\\ ", "$p/ || \\", "$p  ||  ", "$p  ||  ", "$p  ||  ")
        } else {
            listOf("$p  /\\  ", "$p /||\\ ", "$p/ || \\", "$p  ||  ", "$p  ||  ")
        }
        return when (direction) {
            NavDirection.TURN_LEFT,
            NavDirection.SHARP_LEFT,
            NavDirection.SLIGHT_LEFT,
            NavDirection.KEEP_LEFT,
            NavDirection.RAMP_LEFT,
            NavDirection.ARRIVE_LEFT -> leftArrow

            NavDirection.U_TURN,
            NavDirection.U_TURN_LEFT -> if (tall) {
                listOf("$p /---\\", "$p|    |", "$p|    |", "${p}V    |", "$p     |", "$p     |")
            } else {
                listOf("$p /--\\", "$p|   |", "${p}V   |", "$p    |", "$p    |")
            }

            NavDirection.U_TURN_RIGHT -> if (tall) {
                listOf("$p /---\\", "$p|    |", "$p|    |", "$p|    V", "$p|", "$p|")
            } else {
                listOf("$p /--\\", "$p|   |", "$p|   V", "$p|", "$p|")
            }

            NavDirection.TURN_RIGHT,
            NavDirection.SHARP_RIGHT,
            NavDirection.SLIGHT_RIGHT,
            NavDirection.KEEP_RIGHT,
            NavDirection.RAMP_RIGHT,
            NavDirection.ARRIVE_RIGHT -> rightArrow

            NavDirection.STRAIGHT,
            NavDirection.FLYOVER,
            NavDirection.MERGE -> upArrow

            NavDirection.ROUNDABOUT -> if (tall) {
                listOf(
                    "$pWide /---\\",
                    "$pWide|     |",
                    "$pWide|   ==+>",
                    "$pWide|     |",
                    "$pWide \\---/",
                    if (exitNumber != null) "$pWide EX $exitNumber" else "$pWide  ||"
                )
            } else {
                listOf(
                    "$pWide /--\\",
                    "$pWide|    |",
                    "$pWide|  ==+>",
                    "$pWide \\--/",
                    if (exitNumber != null) "$pWide EX $exitNumber" else "$pWide  ||"
                )
            }
            NavDirection.ARRIVE -> listOf("$p[====]", "$p| END|", "$p|    |", "$p[====]")
            NavDirection.UNKNOWN -> listOf("$p  ^", "$p  |")
        }
    }

    private fun renderLargeBoldLines(
        direction: NavDirection,
        exitNumber: Int?,
        padCount: Int,
        tall: Boolean
    ): List<String> {
        val p = FULL_WIDTH_SPACE.toString().repeat(padCount)
        val pLead = FULL_WIDTH_SPACE.toString().repeat((padCount - 1).coerceAtLeast(1))
        val leftArrow = if (tall) {
            listOf("${p}◢██", "${pLead}◢████", "${pLead}█████", "${pLead}◥████", "${p}◥██", "${p}  ██")
        } else {
            listOf("${p}◢██", "${pLead}◢████", "${pLead}◥████", "${p}◥██", "${p}  ██")
        }
        val rightArrow = if (tall) {
            listOf("${p}██◣", "${pLead}████◣", "${pLead}█████", "${pLead}████◤", "${p}██◤", "${p}██")
        } else {
            listOf("${p}██◣", "${pLead}████◣", "${pLead}████◤", "${p}██◤", "${p}██")
        }
        val upArrow = if (tall) {
            listOf("${p} ◢◣", "${p}◢██◣", "${p}████", "${p} ██", "${p} ██", "${p} ██")
        } else {
            listOf("${p} ◢◣", "${p}◢██◣", "${p}████", "${p} ██", "${p} ██")
        }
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

            NavDirection.ROUNDABOUT -> if (tall) {
                listOf(
                    "${p}◢██◣",
                    "${p}█${FULL_WIDTH_SPACE}█",
                    "${p}█${FULL_WIDTH_SPACE}██>",
                    "${p}█${FULL_WIDTH_SPACE}█",
                    "${p}◥██◤",
                    if (exitNumber != null) "${p}EX $exitNumber" else "${p} ██"
                )
            } else {
                listOf(
                    "${p}◢██◣",
                    "${p}█${FULL_WIDTH_SPACE}██>",
                    "${p}█${FULL_WIDTH_SPACE}█",
                    "${p}◥██◤",
                    if (exitNumber != null) "${p}EX $exitNumber" else "${p} ██"
                )
            }
            NavDirection.ARRIVE -> listOf("${p}████", "${p}END", "${p}████")
            NavDirection.UNKNOWN -> listOf("${p}██", "${p}██")
        }
    }

    private fun renderBigLines(direction: NavDirection, exitNumber: Int?): List<String> {
        val p = "$FULL_WIDTH_SPACE$FULL_WIDTH_SPACE"
        val p3 = "$p$FULL_WIDTH_SPACE"
        val leftArrow = listOf("$p  /==", "$p<====", "$p  \\==", "$p   |")
        val rightArrow = listOf("$p==\\ ", "$p====>", "$p==/ ", "$p |")
        val upArrow = listOf("$p3 /\\", "$p3/||\\", "$p3 ||", "$p3 ||")

        return when (direction) {
            NavDirection.TURN_LEFT,
            NavDirection.SHARP_LEFT,
            NavDirection.SLIGHT_LEFT,
            NavDirection.KEEP_LEFT,
            NavDirection.RAMP_LEFT,
            NavDirection.ARRIVE_LEFT -> leftArrow

            NavDirection.U_TURN,
            NavDirection.U_TURN_LEFT -> listOf("$p /-\\", "$p|   |", "${p}V   |", "$p    |")

            NavDirection.U_TURN_RIGHT -> listOf("$p /-\\", "$p|   |", "$p|   V", "$p|")

            NavDirection.TURN_RIGHT,
            NavDirection.SHARP_RIGHT,
            NavDirection.SLIGHT_RIGHT,
            NavDirection.KEEP_RIGHT,
            NavDirection.RAMP_RIGHT,
            NavDirection.ARRIVE_RIGHT -> rightArrow

            NavDirection.STRAIGHT,
            NavDirection.FLYOVER,
            NavDirection.MERGE -> upArrow

            NavDirection.ROUNDABOUT -> listOf(
                "$p /--\\",
                "$p|  |->",
                "$p \\--/",
                if (exitNumber != null) "$p EX $exitNumber" else "$p  |"
            )
            NavDirection.ARRIVE -> listOf("$p[===]", "$p|END|", "$p[===]")
            NavDirection.UNKNOWN -> listOf("$p3 ^", "$p3 |")
        }
    }

    private fun renderBoldBlockLines(direction: NavDirection, exitNumber: Int?): List<String> {
        val pad2 = "$FULL_WIDTH_SPACE"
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

    private fun renderPixelTileRoundabout(exitDir: NavDirection?, exitNumber: Int? = null): List<String> {
        val rows = when (exitDir) {
            NavDirection.TURN_LEFT, NavDirection.KEEP_LEFT -> when (exitNumber) {
                1 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EB1\u4EB2\u4EA8", "\u4EA9\u4EB3\u4EB4\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                2 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EB5\u4EB6\u4EA8", "\u4EA9\u4EB7\u4EB8\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                3 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EB5\u4EB6\u4EA8", "\u4EA9\u4EB9\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                4 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EBC\u4EBD\u4EA8", "\u4EA9\u4EBE\u4EC1\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                5 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EC3\u4EC4\u4EA8", "\u4EA9\u4EC5\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                6 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EB5\u4EC7\u4EA8", "\u4EA9\u4EC8\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                7 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EC9\u4ECA\u4EA8", "\u4EA9\u4ECB\u4ECC\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                8 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EB5\u4EB6\u4EA8", "\u4EA9\u4ECD\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                else -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EA3\u4EA4\u4EA6\u4EA8", "\u4EA9\u4EAA\u4EAB\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
            }
            NavDirection.SLIGHT_LEFT -> when (exitNumber) {
                1 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED3\u4EB2\u4EA8", "\u4ED2\u4EB3\u4EB4\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                2 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED4\u4EB6\u4EA8", "\u4ED2\u4EB7\u4EB8\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                3 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED4\u4EB6\u4EA8", "\u4ED2\u4EB9\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                4 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED6\u4EBD\u4EA8", "\u4ED2\u4EBE\u4EC1\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                5 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED7\u4EC4\u4EA8", "\u4ED2\u4EC5\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                6 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED4\u4EC7\u4EA8", "\u4ED2\u4EC8\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                7 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED8\u4ECA\u4EA8", "\u4ED2\u4ECB\u4ECC\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                8 -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED4\u4EB6\u4EA8", "\u4ED2\u4ECD\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                else -> listOf("\u4ECE\u4ECF\u4EA2\u4E00", "\u4ED0\u4ED1\u4EA6\u4EA8", "\u4ED2\u4EAA\u4EAB\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
            }
            NavDirection.SHARP_LEFT -> when (exitNumber) {
                1 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB1\u4EB2\u4EA8", "\u4EDB\u4EE0\u4EB4\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                2 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4EDB\u4EE3\u4EB8\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                3 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4EDB\u4EE4\u4EBA\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                4 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EBC\u4EBD\u4EA8", "\u4EDB\u4EE5\u4EC1\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                5 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC3\u4EC4\u4EA8", "\u4EDB\u4EE6\u4EC6\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                6 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EC7\u4EA8", "\u4EDB\u4EE7\u4EC6\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                7 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC9\u4ECA\u4EA8", "\u4EDB\u4EE8\u4ECC\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                8 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4EDB\u4EE9\u4EBA\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
                else -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EA4\u4EA6\u4EA8", "\u4EDB\u4EDC\u4EAB\u4EAE", "\u4EDD\u4EDF\u4EB0\u4E00")
            }
            NavDirection.TURN_RIGHT, NavDirection.KEEP_RIGHT -> when (exitNumber) {
                1 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB1\u4EB2\u4EEA", "\u4ED2\u4EB3\u4EB4\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                2 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EEA", "\u4ED2\u4EB7\u4EB8\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                3 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EEA", "\u4ED2\u4EB9\u4EBA\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                4 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EBC\u4EBD\u4EEA", "\u4ED2\u4EBE\u4EC1\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                5 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC3\u4EC4\u4EEA", "\u4ED2\u4EC5\u4EC6\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                6 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EC7\u4EEA", "\u4ED2\u4EC8\u4EC6\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                7 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC9\u4ECA\u4EEA", "\u4ED2\u4ECB\u4ECC\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                8 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EEA", "\u4ED2\u4ECD\u4EBA\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
                else -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EA4\u4EA6\u4EEA", "\u4ED2\u4EAA\u4EAB\u4EEB", "\u4E00\u4EAF\u4EB0\u4E00")
            }
            NavDirection.SLIGHT_RIGHT -> when (exitNumber) {
                1 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EB1\u4EF3\u4EF1", "\u4ED2\u4EB3\u4EB4\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                2 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EB5\u4EF5\u4EF1", "\u4ED2\u4EB7\u4EB8\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                3 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EB5\u4EF5\u4EF1", "\u4ED2\u4EB9\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                4 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EBC\u4EF6\u4EF1", "\u4ED2\u4EBE\u4EC1\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                5 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EC3\u4EF7\u4EF1", "\u4ED2\u4EC5\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                6 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EB5\u4EF9\u4EF1", "\u4ED2\u4EC8\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                7 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EC9\u4EFA\u4EF1", "\u4ED2\u4ECB\u4ECC\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                8 -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EB5\u4EF5\u4EF1", "\u4ED2\u4ECD\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                else -> listOf("\u4E00\u4EA1\u4EED\u4EEE", "\u4EDA\u4EA4\u4EEF\u4EF1", "\u4ED2\u4EAA\u4EAB\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
            }
            NavDirection.SHARP_RIGHT -> when (exitNumber) {
                1 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB1\u4EB2\u4EA8", "\u4ED2\u4EB3\u4EFF\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                2 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4EB7\u4F00\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                3 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4EB9\u4F01\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                4 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EBC\u4EBD\u4EA8", "\u4ED2\u4EBE\u4F02\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                5 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC3\u4EC4\u4EA8", "\u4ED2\u4EC5\u4F03\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                6 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EC7\u4EA8", "\u4ED2\u4EC8\u4F03\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                7 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EC9\u4ECA\u4EA8", "\u4ED2\u4ECB\u4F04\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                8 -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4ECD\u4F01\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
                else -> listOf("\u4E00\u4EA1\u4EA2\u4E00", "\u4EDA\u4EA4\u4EA6\u4EA8", "\u4ED2\u4EAA\u4EFB\u4EFC", "\u4E00\u4EAF\u4EFD\u4EFE")
            }
            else -> when (exitNumber) {
                1 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EB1\u4EB2\u4EA8", "\u4ED2\u4EB3\u4EB4\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                2 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4EB7\u4EB8\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                3 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4EB9\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                4 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EBC\u4EBD\u4EA8", "\u4ED2\u4EBE\u4EC1\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                5 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EC3\u4EC4\u4EA8", "\u4ED2\u4EC5\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                6 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EB5\u4EC7\u4EA8", "\u4ED2\u4EC8\u4EC6\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                7 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EC9\u4ECA\u4EA8", "\u4ED2\u4ECB\u4ECC\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                8 -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EB5\u4EB6\u4EA8", "\u4ED2\u4ECD\u4EBA\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
                else -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EA4\u4EA6\u4EA8", "\u4ED2\u4EAA\u4EAB\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
            }
        }
        return rows.map { " $it" }
    }

    private fun renderPixelTileLines(direction: NavDirection): List<String> {
        val pad = when (direction) {
            NavDirection.ARRIVE_LEFT -> ""
            NavDirection.ARRIVE_RIGHT -> "  "
            else -> " "
        }
        val rows = when (direction) {
            NavDirection.TURN_LEFT -> listOf("\u4E01\u4E02\u4E00\u4E00", "\u4E03\u4E04\u4E05\u4E00", "\u4E06\u4E08\u4E09\u4E00", "\u4E00\u4E00\u4E0A\u4E00")
            NavDirection.TURN_RIGHT -> listOf("\u4E00\u4E00\u4E0C\u4E0F", "\u4E00\u4E10\u4E11\u4E12", "\u4E00\u4E14\u4E15\u4E16", "\u4E00\u4E17\u4E00\u4E00")
            NavDirection.SLIGHT_LEFT -> listOf("\u4E18\u4E19\u4E00\u4E00", "\u4E1A\u4E1B\u4E1C\u4E00", "\u4E00\u4E1D\u4E1E\u4E00", "\u4E00\u4E00\u4E17\u4E00")
            NavDirection.SLIGHT_RIGHT -> listOf("\u4E00\u4E00\u4E1F\u4E20", "\u4E00\u4E21\u4E22\u4E23", "\u4E00\u4E24\u4E25\u4E00", "\u4E00\u4E0A\u4E00\u4E00")
            NavDirection.SHARP_LEFT -> listOf("\u4E00\u4E00\u4E26\u4E27", "\u4E2A\u4E2E\u4E2F\u4E30", "\u4E34\u4E35\u4E38\u4E30", "\u4E39\u4E3B\u4E3C\u4E3D")
            NavDirection.SHARP_RIGHT -> listOf("\u4E3E\u4E40\u4E00\u4E00", "\u4E41\u4E42\u4E45\u4E46", "\u4E41\u4E47\u4E48\u4E49", "\u4E4B\u4E4D\u4E4E\u4E4F")
            NavDirection.STRAIGHT, NavDirection.UNKNOWN -> listOf("\u4E00\u4E51\u4E52\u4E00", "\u4E00\u4E53\u4E54\u4E00", "\u4E00\u4E55\u4E56\u4E00", "\u4E00\u4E57\u4E58\u4E00")
            NavDirection.FLYOVER -> listOf("\u4E00\u4E5B\u4E5C\u4E00", "\u4E00\u4E5D\u4E5F\u4E00", "\u4E62\u4E63\u4E64\u4E67", "\u4E68\u4E69\u4E6A\u4E6B")
            NavDirection.RAMP_LEFT -> listOf("\u4E6C\u4E6D\u4E6E\u4E00", "\u4E6F\u4E71\u4E72\u4E00", "\u4E00\u4E73\u4E74\u4E00", "\u4E00\u4E00\u4E75\u4E00")
            NavDirection.RAMP_RIGHT -> listOf("\u4E00\u4E76\u4E77\u4E78", "\u4E00\u4E79\u4E7A\u4E7B", "\u4E00\u4E7C\u4E7D\u4E00", "\u4E00\u4E7E\u4E00\u4E00")
            NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> listOf("\u4E7F\u4E80\u4E81\u4E82", "\u4E83\u4E84\u4E89\u4E8A", "\u4E8B\u4E8C\u4E8D\u4E8E", "\u4E8F\u4E90\u4E92\u4E93")
            NavDirection.U_TURN_RIGHT -> listOf("\u4E94\u4E95\u4E96\u4E97", "\u4E98\u4E99\u4E9A\u4E9C", "\u4E9D\u4E9E\u4E8B\u4E8C", "\u4E9F\u4EA0\u4E8F\u4E90")
            NavDirection.ROUNDABOUT -> listOf("\u4E00\u4F05\u4F07\u4E00", "\u4EDA\u4EA4\u4EA6\u4EA8", "\u4ED2\u4EAA\u4EAB\u4EAE", "\u4E00\u4EAF\u4EB0\u4E00")
            NavDirection.MERGE -> listOf("\u4E00\u4F08\u4F09\u4E00", "\u4E00\u4F0A\u4F0B\u4E00", "\u4E00\u4F0C\u4F0D\u4E00", "\u4F0E\u4F0F\u4F10\u4F11")
            NavDirection.KEEP_LEFT -> listOf("\u4F12\u4F13\u4E00\u4F14", "\u4F15\u4F16\u4F17\u4F18", "\u4E00\u4F19\u4F1A\u4E00", "\u4E00\u4F1B\u4F1C\u4E00")
            NavDirection.KEEP_RIGHT -> listOf("\u4F1D\u4E00\u4F1E\u4F20", "\u4F21\u4F22\u4F24\u4F25", "\u4E00\u4F26\u4F27\u4E00", "\u4E00\u4F1B\u4F1C\u4E00")
            NavDirection.ARRIVE_LEFT -> listOf("\u4F29\u4F2D\u4F2E\u4E00", "\u4F30\u4F32\u4F33\u4E00", "\u4F34\u4F35\u4E00\u4E00", "\u4F36\u4F39\u4E00\u4E00")
            NavDirection.ARRIVE_RIGHT -> listOf("\u4E00\u4F3B\u4F3C\u4F3E", "\u4E00\u4F44\u4F45\u4F46", "\u4E00\u4E00\u4F47\u4F48", "\u4E00\u4E00\u4F49\u4F4A")
            NavDirection.ARRIVE -> listOf("\u4E00\u4F4C\u4F4D\u4E00", "\u4E00\u4F4E\u4F4F\u4E00", "\u4E00\u4F50\u4F51\u4E00", "\u4E00\u4F52\u4F53\u4E00")
        }
        return rows.map { "$pad$it" }
    }
}
