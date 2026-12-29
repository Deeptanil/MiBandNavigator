package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrowArtTest {

    @Test
    fun allBigAndCompactArrowsArePureAsciiUnder11CharsWithNoTrailingSpacesOrTabs() {
        for (direction in NavDirection.entries) {
            val exitNumber = if (direction == NavDirection.ROUNDABOUT) 2 else null
            for (compact in listOf(false, true)) {
                val art = ArrowArt.renderArrow(direction, compactMode = compact, exitNumber = exitNumber)
                val lines = art.split("\n")

                if (!compact && direction != NavDirection.UNKNOWN) {
                    assertTrue(
                        "Expected 2-4 lines for $direction, got ${lines.size}",
                        lines.size in 2..4
                    )
                } else if (compact) {
                    assertEquals(1, lines.size)
                }

                for (line in lines) {
                    assertTrue(
                        "Line '$line' for $direction (compact=$compact) exceeds 10 chars",
                        line.length < 11
                    )
                    assertFalse("Line '$line' contains tab", line.contains('\t'))
                    assertEquals("Line '$line' has trailing space", line.trimEnd(), line)
                    assertTrue(
                        "Line '$line' contains non-ASCII character",
                        line.all { ch -> ch.code in 0x20..0x7E || ch == '\u3000' }
                    )
                }
            }
        }
    }

    @Test
    fun roundaboutIncludesExitNumber() {
        val big = ArrowArt.renderArrow(NavDirection.ROUNDABOUT, compactMode = false, exitNumber = 2)
        val compact = ArrowArt.renderArrow(NavDirection.ROUNDABOUT, compactMode = true, exitNumber = 2)

        assertTrue(big.contains("EX 2"))
        assertTrue(compact.contains("EX 2"))
    }

    @Test
    fun formatsCompactRidingTitleAndBottomPinnedTimeLeftBody() {
        val nav = NavData(
            distance = "150 m",
            roadName = "100 Feet Road Indiranagar",
            direction = NavDirection.TURN_LEFT,
            eta = "22:18",
            totalDistance = "3.4 km",
            distanceMeters = 150
        )

        // 22:03 -> 22:18 = 15 mins
        val msg = ArrowArt.formatNotification(nav, compactMode = false, nowMinutesOfDay = 22 * 60 + 3)
        assertEquals("TURN", msg.title)
        assertTrue(msg.fullText.startsWith("TURN:"))
        assertTrue(msg.body.contains("\u3000\u3000\u3000150M\n"))

        val allLines = msg.fullText.split("\n")
        assertTrue("Expected <= 11 lines, got ${allLines.size}", allLines.size <= 11)
        val etaLine = allLines[allLines.size - 2].trimStart('\u3000', ' ')
        val roadLine = allLines.last().trimStart('\u3000', ' ')

        assertTrue("Expected <= 10 chars, got $roadLine", roadLine.length <= 10)
        assertEquals("15 mins", etaLine)

        val hiddenRoad = ArrowArt.formatNotification(
            nav,
            style = ArrowStyle.BOLD_BLOCK,
            nowMinutesOfDay = 22 * 60 + 3,
            showRoadName = false
        )
        assertFalse(hiddenRoad.fullText.contains("100 Feet"))
        assertEquals("1h 20m", ArrowArt.formatTimeLeft("1 hr 20 min"))
        assertEquals("50 mins", ArrowArt.formatTimeLeft("50 min"))
        assertEquals("5 mins", ArrowArt.formatTimeLeft("11:55", nowMinutesOfDay = 23 * 60 + 50))
        assertEquals("5 mins", ArrowArt.formatTimeLeft("11:55 pm", nowMinutesOfDay = 23 * 60 + 50))
        assertEquals("15 mins", ArrowArt.formatTimeLeft("12:05 am", nowMinutesOfDay = 23 * 60 + 50))

        // When nextInstruction is set, it replaces ETA footer (centered)
        val doubleTurn = ArrowArt.formatNotification(
            nav.copy(nextInstruction = "THEN RIGHT"),
            style = ArrowStyle.BOLD_BLOCK
        )
        assertTrue(doubleTurn.fullText.contains("THEN RIGHT"))
        assertFalse(doubleTurn.fullText.contains("15 mins"))

        // Roundabout uses ROUNDABOUT title, hides time-left, and shows centered EXIT 2
        val roundabout = ArrowArt.formatNotification(
            nav.copy(
                direction = NavDirection.ROUNDABOUT,
                exitNumber = 2,
                roundaboutDirection = NavDirection.STRAIGHT
            ),
            style = ArrowStyle.BOLD_BLOCK
        )
        assertEquals("ROUNDABOUT", roundabout.title)
        assertTrue(roundabout.fullText.contains("EXIT 2"))
        assertTrue(roundabout.fullText.contains("◢██◣"))
        assertFalse(roundabout.fullText.contains("15 mins"))

        for (style in ArrowStyle.entries) {
            for (dir in NavDirection.entries) {
                val m = ArrowArt.formatNotification(
                    nav.copy(direction = dir, exitNumber = 2),
                    style = style,
                    nowMinutesOfDay = 22 * 60 + 3
                )
                val lineCount = m.fullText.split("\n").size
                assertTrue("$style / $dir exceeded 11 lines ($lineCount)", lineCount <= 11)
            }
        }
    }

    @Test
    fun formatsNowUTurnTitle() {
        val nav = NavData(
            distance = "Now",
            roadName = "MG Rd",
            direction = NavDirection.U_TURN,
            distanceMeters = 0
        )

        assertEquals("NOW\nUTURN", ArrowArt.formatTitle(nav))
    }

    @Test
    fun titleOmitsLeftRightAndSplitsCleanly() {
        val roundabout = NavData("200 m", "Silk Board", NavDirection.ROUNDABOUT, exitNumber = 2, distanceMeters = 200)
        assertEquals("200M\nROUNDABOUT", ArrowArt.formatTitle(roundabout))

        val slightRight = NavData("500 m", "MG Rd", NavDirection.SLIGHT_RIGHT, distanceMeters = 500)
        assertEquals("500M\nSLIGHT", ArrowArt.formatTitle(slightRight))
    }

    @Test
    fun boldBlockArrowsStayWithinBoundsAndUseVerifiedCustomFontGlyphs() {
        val allowed = setOf(' ', '\u3000', '█', '◢', '◣', '◤', '◥', '▲', '▼', '=', '>', 'E', 'X', 'I', 'T', 'N', 'D', '2')
        for (direction in NavDirection.entries) {
            val exitNumber = if (direction == NavDirection.ROUNDABOUT) 2 else null
            val art = ArrowArt.renderArrow(direction, style = ArrowStyle.BOLD_BLOCK, exitNumber = exitNumber)
            val lines = art.split("\n")

            if (direction != NavDirection.UNKNOWN) {
                assertTrue("Expected 2-4 lines for $direction", lines.size in 2..4)
            }
            for (line in lines) {
                assertTrue("Bold line '$line' for $direction exceeds 12 chars", line.length <= 12)
                assertFalse("Bold line '$line' contains tab", line.contains('\t'))
                assertEquals("Bold line '$line' has trailing space", line.trimEnd(), line)
                assertTrue(
                    "Bold line '$line' has unverified char",
                    line.all { it in allowed }
                )
            }
        }
    }

    @Test
    fun pixelTilesUseFourByFourNavFontSlotsAndRespectBounds() {
        for (direction in NavDirection.entries) {
            val art = ArrowArt.renderArrow(direction, style = ArrowStyle.PIXEL_TILES)
            val lines = art.split("\n")
            assertEquals("Expected 4 tile rows for $direction", 4, lines.size)
            for (line in lines) {
                val tiles = line.trimStart(' ')
                assertEquals("Expected 4 tile chars for $direction", 4, tiles.length)
                assertTrue("Expected <= 2 leading spaces for $direction", line.length <= 6)
                for (ch in tiles) {
                    assertTrue(
                        "Tile char U+${ch.code.toString(16)} outside CJK tile range",
                        ch.code in 0x4E00..0x4F53
                    )
                }
            }
        }
        val roundaboutLeft2 = ArrowArt.formatNotification(
            NavData("200 m", "Silk Board", NavDirection.ROUNDABOUT, exitNumber = 2, distanceMeters = 200, roundaboutDirection = NavDirection.TURN_LEFT),
            style = ArrowStyle.PIXEL_TILES
        )
        assertTrue(roundaboutLeft2.body.contains("\u4EA3\u4EB5\u4EB6\u4EA8"))
        assertTrue(roundaboutLeft2.body.contains("\u3000\u3000\u3000200M"))

        val roundaboutSlightRight6 = ArrowArt.formatNotification(
            NavData("200 m", "Silk Board", NavDirection.ROUNDABOUT, exitNumber = 6, distanceMeters = 200, roundaboutDirection = NavDirection.SLIGHT_RIGHT),
            style = ArrowStyle.PIXEL_TILES
        )
        assertTrue(roundaboutSlightRight6.body.contains("\u4EDA\u4EB5\u4EF9\u4EF1"))
        assertFalse(roundaboutSlightRight6.body.contains("EXIT 6"))

        val fiftyM = ArrowArt.formatNotification(
            NavData("50 m", "MG Rd", NavDirection.TURN_LEFT, eta = "15 mins", distanceMeters = 50),
            style = ArrowStyle.PIXEL_TILES,
            showRoadName = false,
            showEta = true
        )
        assertTrue(fiftyM.body.contains("\n \n\u3000\u3000\u3000\u300050M\n\u3000\u300015 mins\n "))

        val bothEnabled = ArrowArt.formatNotification(
            NavData("50 m", "MG Rd", NavDirection.TURN_LEFT, eta = "15 mins", distanceMeters = 50),
            style = ArrowStyle.PIXEL_TILES,
            showRoadName = true,
            showEta = true
        )
        assertFalse(bothEnabled.body.contains("\n \n\u3000\u3000\u3000\u300050M"))
        assertTrue(bothEnabled.body.contains("\u3000\u3000\u3000\u300050M\n\u3000\u300015 mins\n\u3000\u3000\u3000MG Rd"))

        val hiddenEta = ArrowArt.formatNotification(
            NavData("50 m", "MG Rd", NavDirection.TURN_LEFT, eta = "15 mins", distanceMeters = 50),
            style = ArrowStyle.PIXEL_TILES,
            showRoadName = false,
            showEta = false
        )
        assertFalse(hiddenEta.body.contains("15 mins"))
        assertEquals(fiftyM.fullText.lines().size, hiddenEta.fullText.lines().size)

        val roadOnly = ArrowArt.formatNotification(
            NavData("50 m", "MG Rd", NavDirection.TURN_LEFT, eta = "15 mins", distanceMeters = 50),
            style = ArrowStyle.PIXEL_TILES,
            showRoadName = true,
            showEta = false
        )
        assertTrue(roadOnly.body.contains("\u3000\u3000\u3000\u300050M\n\u3000\u3000\u3000MG Rd\n "))
    }

    @Test
    fun scalesArrowsAndFallsBackFromTilesOnWideBands() {
        val mediumAscii = ArrowArt.renderArrow(
            NavDirection.TURN_LEFT,
            style = ArrowStyle.ASCII_4_LINE,
            profile = BandDisplayProfile.MEDIUM_6
        )
        assertEquals(5, mediumAscii.lines().size)

        val wideAscii = ArrowArt.renderArrow(
            NavDirection.TURN_LEFT,
            style = ArrowStyle.ASCII_4_LINE,
            profile = BandDisplayProfile.WIDE_7_8_9
        )
        assertEquals(6, wideAscii.lines().size)

        val wideTilesMsg = ArrowArt.formatNotification(
            NavData("150 m", "Outer Ring Road", NavDirection.TURN_LEFT, eta = "12 mins", distanceMeters = 150),
            style = ArrowStyle.PIXEL_TILES,
            showRoadName = true,
            showEta = true,
            profile = BandDisplayProfile.WIDE_7_8_9
        )
        assertTrue(wideTilesMsg.body.contains("◢██"))
        assertTrue(wideTilesMsg.body.contains("Outer Ring Road"))
    }

    @Test
    fun filtersAvailableArrowStylesPerDeviceAndBridgeToggle() {
        assertEquals(
            listOf(ArrowStyle.COMPACT_1_LINE, ArrowStyle.ASCII_4_LINE, ArrowStyle.BOLD_BLOCK, ArrowStyle.PIXEL_TILES),
            ArrowArt.availableStylesForDevice(WatchDeviceModel.MI_BAND_5, zeppBridgeEnabled = false)
        )
        assertEquals(
            listOf(ArrowStyle.COMPACT_1_LINE, ArrowStyle.ASCII_4_LINE, ArrowStyle.BOLD_BLOCK),
            ArrowArt.availableStylesForDevice(WatchDeviceModel.MI_BAND_7, zeppBridgeEnabled = false)
        )
        assertEquals(
            listOf(ArrowStyle.COMPACT_1_LINE, ArrowStyle.ASCII_4_LINE, ArrowStyle.BOLD_BLOCK, ArrowStyle.ZEPP_MINI_APP),
            ArrowArt.availableStylesForDevice(WatchDeviceModel.MI_BAND_7, zeppBridgeEnabled = true)
        )
        assertEquals(
            ArrowStyle.BOLD_BLOCK,
            ArrowArt.resolveCompatibleStyle(ArrowStyle.ZEPP_MINI_APP, WatchDeviceModel.MI_BAND_7, zeppBridgeEnabled = false)
        )
        assertEquals(
            ArrowStyle.COMPACT_1_LINE,
            ArrowArt.resolveCompatibleStyle(ArrowStyle.PIXEL_TILES, WatchDeviceModel.MI_BAND_3, zeppBridgeEnabled = false)
        )
    }

    @Test
    fun replacesIdeographicSpaceWithAsciiSpacesForNonCjkWatches() {
        val redmiMsg = ArrowArt.formatNotification(
            NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, eta = "12 mins", distanceMeters = 150),
            style = ArrowStyle.ASCII_4_LINE,
            showRoadName = true,
            showEta = true,
            profile = WatchDeviceModel.REDMI_XIAOMI_WATCH.profile,
            useIdeographicSpace = WatchDeviceModel.REDMI_XIAOMI_WATCH.supportsIdeographicSpace
        )
        assertFalse(redmiMsg.body.contains('\u3000'))
        assertTrue(redmiMsg.body.contains("  "))
    }

    @Test
    fun enforcesPineTimeByteLimitAndHidesBoldBlocksOnAsciiOnlyWatches() {
        assertFalse(
            ArrowStyle.BOLD_BLOCK in ArrowArt.availableStylesForDevice(WatchDeviceModel.PINETIME_WATCH, zeppBridgeEnabled = false)
        )
        assertFalse(
            ArrowStyle.BOLD_BLOCK in ArrowArt.availableStylesForDevice(WatchDeviceModel.PEBBLE_WATCH, zeppBridgeEnabled = false)
        )
        assertFalse(
            ArrowStyle.BOLD_BLOCK in ArrowArt.availableStylesForDevice(WatchDeviceModel.REDMI_XIAOMI_WATCH, zeppBridgeEnabled = false)
        )

        val pineTimeMsg = ArrowArt.formatNotification(
            NavData("150 m", "Outer Ring Road", NavDirection.TURN_LEFT, eta = "12 mins", distanceMeters = 150),
            style = ArrowStyle.ASCII_4_LINE,
            showRoadName = true,
            showEta = true,
            profile = WatchDeviceModel.PINETIME_WATCH.profile,
            useIdeographicSpace = false,
            leadingNewline = false,
            padHiddenLines = false,
            maxPayloadBytes = WatchDeviceModel.PINETIME_WATCH.maxPayloadBytes
        )
        assertTrue(
            "PineTime payload exceeded 96 bytes: ${pineTimeMsg.fullText.toByteArray(Charsets.UTF_8).size}",
            pineTimeMsg.fullText.toByteArray(Charsets.UTF_8).size <= 96
        )
        assertFalse(pineTimeMsg.body.startsWith("\n"))
    }

    @Test
    fun imageNotificationModeOnlyShownOnImageCapableWatchesAndNeverMiBand5() {
        assertTrue(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.HUAWEI_WATCH_FIT_2, false)
        )
        assertTrue(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.REDMI_XIAOMI_WATCH, false)
        )
        assertFalse(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.MI_BAND_5, false)
        )
        assertFalse(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.MI_BAND_7, true)
        )
        assertFalse(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.PEBBLE_WATCH, false)
        )
        assertFalse(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.PINETIME_WATCH, false)
        )
        assertFalse(
            ArrowStyle.IMAGE_NOTIFICATION in ArrowArt.availableStylesForDevice(WatchDeviceModel.BANGLE_JS, false)
        )
        assertTrue(
            ArrowStyle.IMAGE_NOTIFICATION !=
                ArrowArt.resolveCompatibleStyle(ArrowStyle.IMAGE_NOTIFICATION, WatchDeviceModel.MI_BAND_5, false)
        )
        assertFalse(WatchDeviceModel.MI_BAND_5.supportsImageNotifications)
        assertFalse(WatchDeviceModel.MI_BAND_5.supportsGbNavigationIntent)
        assertTrue(WatchDeviceModel.BANGLE_JS.supportsGbNavigationIntent)
        assertTrue(WatchDeviceModel.PINETIME_WATCH.supportsGbNavigationIntent)
    }

    @Test
    fun formatsLaneGuidanceAndExitsWithinSingleLinePerScreenWidth() {
        val narrowLane = ArrowArt.formatLaneGuidance("LANE:L:2", BandDisplayProfile.COMPACT_4_5.maxRoadLength)
        assertTrue("Expected <= 10 chars, got '$narrowLane'", narrowLane.length <= 10)
        assertFalse(narrowLane.contains('\n'))

        val wideLane = ArrowArt.formatLaneGuidance("LANE:L:2", BandDisplayProfile.WIDE_7_8_9.maxRoadLength)
        assertTrue("Expected expanded text on wide screen, got '$wideLane'", wideLane.length > narrowLane.length)
        assertTrue("Expected <= 16 chars, got '$wideLane'", wideLane.length <= 16)
        assertFalse(wideLane.contains('\n'))

        val narrowExit = ArrowArt.formatLaneGuidance("EXIT:14B", BandDisplayProfile.TINY_3.maxRoadLength)
        assertTrue("Expected <= 8 chars, got '$narrowExit'", narrowExit.length <= 8)

        val msg = ArrowArt.formatNotification(
            NavData("200 yd", "NH 44", NavDirection.TURN_LEFT, distanceMeters = 183, laneGuidance = "LANE:R:2"),
            style = ArrowStyle.ASCII_4_LINE,
            showRoadName = true,
            showEta = false,
            profile = BandDisplayProfile.COMPACT_4_5
        )
        assertTrue(msg.body.contains("200YD"))
        assertTrue(msg.body.contains("2R LANES"))

        val totalAndHazard = ArrowArt.formatNotification(
            NavData("150 m", "MG Rd", NavDirection.TURN_LEFT, eta = "12 mins", totalDistance = "3.4 km", distanceMeters = 150, hazardAlert = "! CAMERA"),
            style = ArrowStyle.ASCII_4_LINE,
            showRoadName = true,
            showEta = true,
            profile = BandDisplayProfile.COMPACT_4_5,
            showTotalDistance = true,
            showHazards = true
        )
        assertTrue(totalAndHazard.body.contains("! CAM"))
        assertTrue(totalAndHazard.body.lines().size <= BandDisplayProfile.COMPACT_4_5.maxTotalLines - 1)

        val rerouteMsg = ArrowArt.formatNotification(
            NavData("", "", NavDirection.STRAIGHT, isRerouting = true),
            style = ArrowStyle.ASCII_4_LINE,
            profile = BandDisplayProfile.COMPACT_4_5,
            customLineWidth = 14
        )
        assertTrue(rerouteMsg.body.contains("REROUTE"))

        val narrowTitle = ArrowArt.formatTitle(NavData("10 m", "MG Rd", NavDirection.TURN_RIGHT, distanceMeters = 10), maxChars = 10)
        assertEquals("10M R", narrowTitle)

        assertEquals("! CAM", ArrowArt.formatHazardAlert("! CAMERA", maxChars = 10, useSymbol = false))
        assertEquals("⚠ CAM", ArrowArt.formatHazardAlert("! CAMERA", maxChars = 10, useSymbol = true))
        assertEquals("⚠ CAMERA", ArrowArt.formatHazardAlert("! CAMERA", maxChars = 16, useSymbol = true))
    }
}
