package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationParserTest {
    private val parser = NavigationParser()

    @Test
    fun parsesStandardTurnAndMetadata() {
        val result = parser.parseMapsData(
            title = "150 m",
            text = "Turn left onto Main Road",
            subText = "10 min • 4.5 km",
            textLines = null
        )

        assertEquals(
            NavData(
                distance = "150 m",
                roadName = "Main Road",
                direction = NavDirection.TURN_LEFT,
                eta = "10 min",
                totalDistance = "4.5 km",
                distanceMeters = 150,
                exitNumber = null
            ),
            result
        )
    }

    @Test
    fun parsesIndianRoadLabelsAndFillerPrefixes() {
        val nh44 = parser.parseMapsData("500 m", "Head northeast on NH 44", "22:18 · 3.4 km", null)
        assertEquals("NH 44", nh44.roadName)
        assertEquals(NavDirection.STRAIGHT, nh44.direction)
        assertEquals(500, nh44.distanceMeters)

        val mgRd = parser.parseMapsData("200 m", "Continue onto MG Rd", "", null)
        assertEquals("MG Rd", mgRd.roadName)
        assertEquals(NavDirection.STRAIGHT, mgRd.direction)

        val hundredFeet = parser.parseMapsData("50 m", "Sharp left onto 100 Feet Rd", "", null)
        assertEquals("100 Feet Rd", hundredFeet.roadName)
        assertEquals(NavDirection.SHARP_LEFT, hundredFeet.direction)

        val flyover = parser.parseMapsData("1.2 km", "Take the flyover onto Outer Ring Rd", "", null)
        assertEquals("Outer Ring Rd", flyover.roadName)
        assertEquals(NavDirection.FLYOVER, flyover.direction)
        assertEquals(1200, flyover.distanceMeters)

        val rampLeft = parser.parseMapsData("250 m", "Take the ramp on the left onto NH 44", "", null)
        assertEquals(NavDirection.RAMP_LEFT, rampLeft.direction)

        val rampRight = parser.parseMapsData("250 m", "Take exit right onto Airport Rd", "", null)
        assertEquals(NavDirection.RAMP_RIGHT, rampRight.direction)

        val toward = parser.parseMapsData("300 m", "Toward Silk Board Flyover", "", null)
        assertEquals("Silk Board Flyover", toward.roadName)
    }

    @Test
    fun parsesRoundaboutExitNumberAndManeuvers() {
        val roundabout = parser.parseMapsData(
            title = "200 m",
            text = "At the roundabout, take the 2nd exit onto Airport Rd",
            subText = "",
            textLines = null
        )
        assertEquals(NavDirection.ROUNDABOUT, roundabout.direction)
        assertEquals(2, roundabout.exitNumber)
        assertEquals(NavDirection.STRAIGHT, roundabout.roundaboutDirection)
        assertEquals("Airport Rd", roundabout.roadName)

        val cases = mapOf(
            "Keep left at the fork" to NavDirection.KEEP_LEFT,
            "Keep right onto Express Hwy" to NavDirection.KEEP_RIGHT,
            "Bear right" to NavDirection.SLIGHT_RIGHT,
            "Slight left onto 12th Main" to NavDirection.SLIGHT_LEFT,
            "Sharp right onto Cross Rd" to NavDirection.SHARP_RIGHT,
            "Merge onto NH 48" to NavDirection.MERGE,
            "Make a left U-turn" to NavDirection.U_TURN_LEFT,
            "Make a right U-turn" to NavDirection.U_TURN_RIGHT,
            "Make a U-turn" to NavDirection.U_TURN,
            "Arrive at destination" to NavDirection.ARRIVE,
            "Arrive at Home on the left" to NavDirection.ARRIVE_LEFT,
            "Your destination is on the right" to NavDirection.ARRIVE_RIGHT
        )

        cases.forEach { (instruction, expected) ->
            val result = parser.parseMapsData("150 m", instruction, "", null)
            assertEquals(instruction, expected, result.direction)
        }
    }

    @Test
    fun fallsBackToExpandedNotificationLines() {
        val result = parser.parseMapsData(
            title = "Navigation",
            text = "",
            subText = "",
            textLines = arrayOf("In 300 m", "Turn right onto Market Road")
        )

        assertEquals(NavDirection.TURN_RIGHT, result.direction)
        assertEquals(300, result.distanceMeters)
        assertEquals("300 m", result.distance)
    }

    @Test
    fun parsesHeadTowardInTitleWithoutTurningRoadIntoDistance() {
        val result = parser.parseMapsData(
            title = "Head toward C Block Rd",
            text = "",
            subText = "10 min • 2.1 km",
            textLines = null
        )

        assertEquals(NavDirection.STRAIGHT, result.direction)
        assertEquals("", result.distance)
        assertEquals(null, result.distanceMeters)
        assertEquals("C Block Rd", result.roadName)
        assertEquals("10 min", result.eta)
    }

    @Test
    fun extractsThenNextInstructionForCloseTurns() {
        val result = parser.parseMapsData(
            title = "100 m",
            text = "Turn right onto MG Rd",
            subText = "5 min • 1.2 km",
            textLines = arrayOf("100 m", "Turn right onto MG Rd", "Then turn right")
        )

        assertEquals(NavDirection.TURN_RIGHT, result.direction)
        assertEquals("THEN RIGHT", result.nextInstruction)
    }

    @Test
    fun handlesCompassDirectionsInVariousFormats() {
        val cases = listOf(
            "Head south-east on Ring Rd" to "Ring Rd",
            "Go north west toward NH 44" to "NH 44",
            "Northeast onto Outer Ring Rd" to "Outer Ring Rd",
            "Continue southwest on MG Rd" to "MG Rd"
        )
        for ((input, expectedRoad) in cases) {
            val res = parser.parseMapsData("200 m", input, "", null)
            assertEquals(input, NavDirection.STRAIGHT, res.direction)
            assertEquals(input, expectedRoad, res.roadName)
        }
    }

    @Test
    fun ignoresReroutingAndParsesCommaDistancesAndLaneHints() {
        val reroute = parser.parseMapsData("Rerouting...", "Searching for GPS", "", null)
        assertEquals(NavDirection.UNKNOWN, reroute.direction)

        val lanes = parser.parseMapsData("1,200 m", "Use the left 2 lanes to turn left onto NH 44", "", null)
        assertEquals(1200, lanes.distanceMeters)
        assertEquals(NavDirection.TURN_LEFT, lanes.direction)
        assertEquals("NH 44", lanes.roadName)
    }

    @Test
    fun flipsRoundaboutExitDirectionsForRightHandTraffic() {
        val ex1 = parser.parseMapsData("200 m", "At the roundabout, take the 1st exit", "", null, rightHandTraffic = true)
        val ex2 = parser.parseMapsData("200 m", "At the roundabout, take the 2nd exit", "", null, rightHandTraffic = true)
        val ex3 = parser.parseMapsData("200 m", "At the roundabout, take the 3rd exit", "", null, rightHandTraffic = true)

        assertEquals(NavDirection.TURN_RIGHT, ex1.roundaboutDirection)
        assertEquals(NavDirection.STRAIGHT, ex2.roundaboutDirection)
        assertEquals(NavDirection.TURN_LEFT, ex3.roundaboutDirection)
    }

    @Test
    fun parsesMultiLanguageYardsAndLaneGuidance() {
        val es = parser.parseMapsData("200 m", "Gira a la izquierda hacia Gran Vía", "", null)
        assertEquals(NavDirection.TURN_LEFT, es.direction)

        val de = parser.parseMapsData("300 m", "Rechts abbiegen auf Hauptstraße", "", null)
        assertEquals(NavDirection.TURN_RIGHT, de.direction)

        val fr = parser.parseMapsData("150 m", "Au rond-point, prenez la 2e sortie", "", null)
        assertEquals(NavDirection.ROUNDABOUT, fr.direction)

        val hi = parser.parseMapsData("100 m", "बाएं मुड़ें", "", null)
        assertEquals(NavDirection.TURN_LEFT, hi.direction)

        val yards = parser.parseMapsData("200 yd", "Turn right onto Baker St", "", null)
        assertEquals("200 yd", yards.distance)
        assertEquals(183, yards.distanceMeters)

        val lanes = parser.parseMapsData("400 m", "Use the left 2 lanes to turn left onto I-95", "", null)
        assertEquals("LANE:L:2", lanes.laneGuidance)

        val exit = parser.parseMapsData("500 m", "Take exit 14B toward Airport", "", null)
        assertEquals("EXIT:14B", exit.laneGuidance)

        val cam = parser.parseMapsData("300 m", "Speed camera ahead on MG Rd", "", null)
        assertEquals("! CAMERA", cam.hazardAlert)

        val toll = parser.parseMapsData("400 m", "Toll booth ahead", "", null)
        assertEquals("! TOLL", toll.hazardAlert)

        val reroute = parser.parseMapsData("Rerouting...", "Searching for GPS", "", null, includeRerouting = true)
        assertEquals(true, reroute.isRerouting)
    }
}
