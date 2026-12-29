package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxRouteManagerTest {

    @Test
    fun parsesGpxTrackAndExtractsTurnsAndDistance() {
        val gpx = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1">
              <trk>
                <name>Morning Ride</name>
                <trkseg>
                  <trkpt lat="12.9716" lon="77.5946"></trkpt>
                  <trkpt lat="12.9726" lon="77.5946"></trkpt>
                  <trkpt lat="12.9726" lon="77.5956"></trkpt>
                  <trkpt lat="12.9736" lon="77.5956"></trkpt>
                </trkseg>
              </trk>
            </gpx>
        """.trimIndent()

        val summary = GpxRouteManager.parseGpx(gpx)
        assertNotNull(summary)
        assertEquals("Morning Ride", summary!!.routeName)
        assertEquals(4, summary.pointCount)
        assertTrue(summary.totalDistanceMeters > 200)
        assertTrue(summary.steps.any { it.direction == NavDirection.TURN_RIGHT })
        assertTrue(summary.steps.any { it.direction == NavDirection.TURN_LEFT })
        assertEquals(NavDirection.ARRIVE, summary.steps.last().direction)
    }
}
