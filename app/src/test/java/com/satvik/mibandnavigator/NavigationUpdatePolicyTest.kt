package com.satvik.mibandnavigator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationUpdatePolicyTest {
    private val baseTurn = NavData("600 m", "MG Rd", NavDirection.TURN_LEFT, "22:18", "3.4 km", 600)

    @Test
    fun firstManeuverAndRoadOrDirectionChangesNotifyAndAlert() {
        val policy = NavigationUpdatePolicy()

        val first = policy.evaluate(baseTurn, nowMs = 1_000L)
        assertTrue(first.shouldNotify)
        assertTrue(first.shouldAlert)

        val roadChange = policy.evaluate(baseTurn.copy(roadName = "NH 44"), nowMs = 2_000L)
        assertTrue(roadChange.shouldNotify)
        assertTrue(roadChange.shouldAlert)

        val dirChange = policy.evaluate(baseTurn.copy(roadName = "NH 44", direction = NavDirection.TURN_RIGHT), nowMs = 3_000L)
        assertTrue(dirChange.shouldNotify)
        assertTrue(dirChange.shouldAlert)
    }

    @Test
    fun suppressesIntermediateOneSecondTicksAndFiresAtThresholds() {
        val policy = NavigationUpdatePolicy(cooldownMs = 4_000L)

        // Start at 650m -> maneuver change fires
        assertTrue(policy.evaluate(baseTurn.copy(distance = "650 m", distanceMeters = 650), nowMs = 0L).shouldNotify)

        // Intermediate ticks above 500m are suppressed
        assertFalse(policy.evaluate(baseTurn.copy(distance = "600 m", distanceMeters = 600), nowMs = 1_000L).shouldNotify)
        assertFalse(policy.evaluate(baseTurn.copy(distance = "520 m", distanceMeters = 520), nowMs = 2_000L).shouldNotify)

        // Cross 500m after cooldown (notifies silently; vibration reserved for 200m/50m/NOW)
        val at500 = policy.evaluate(baseTurn.copy(distance = "490 m", distanceMeters = 490), nowMs = 5_000L)
        assertTrue(at500.shouldNotify)
        assertFalse(at500.shouldAlert)
        assertEquals(DistanceThreshold.M500, at500.crossedThreshold)

        // Intermediate ticks between 500m and 200m are suppressed
        assertFalse(policy.evaluate(baseTurn.copy(distance = "350 m", distanceMeters = 350), nowMs = 6_000L).shouldNotify)

        // Cross 200m after cooldown -> light 1x vibration
        val at200 = policy.evaluate(baseTurn.copy(distance = "195 m", distanceMeters = 195), nowMs = 10_000L)
        assertTrue(at200.shouldNotify)
        assertTrue(at200.shouldAlert)
        assertEquals(1, at200.alertCount)
        assertEquals(DistanceThreshold.M200, at200.crossedThreshold)

        // Cross 50m (urgent, even if within cooldown) -> sudden strong 3x vibration
        val at50 = policy.evaluate(baseTurn.copy(distance = "45 m", distanceMeters = 45), nowMs = 11_000L)
        assertTrue(at50.shouldNotify)
        assertEquals(3, at50.alertCount)
        assertEquals(DistanceThreshold.M50, at50.crossedThreshold)

        // Cross NOW -> sudden strong 3x vibration
        val atNow = policy.evaluate(baseTurn.copy(distance = "Now", distanceMeters = 0), nowMs = 12_000L)
        assertTrue(atNow.shouldNotify)
        assertEquals(3, atNow.alertCount)
        assertEquals(DistanceThreshold.NOW, atNow.crossedThreshold)
    }

    @Test
    fun hysteresisPreventsGpsJitterDoubleFire() {
        val policy = NavigationUpdatePolicy(hysteresisMeters = 25, cooldownMs = 0L)

        policy.evaluate(baseTurn.copy(distance = "400 m", distanceMeters = 400), nowMs = 1_000L)

        // Cross 200m
        val at195 = policy.evaluate(baseTurn.copy(distance = "195 m", distanceMeters = 195), nowMs = 2_000L)
        assertTrue(at195.shouldNotify)

        // GPS jitters back to 210m (within 200 + 25m hysteresis) then drops to 198m
        assertFalse(policy.evaluate(baseTurn.copy(distance = "210 m", distanceMeters = 210), nowMs = 3_000L).shouldNotify)
        assertFalse(policy.evaluate(baseTurn.copy(distance = "198 m", distanceMeters = 198), nowMs = 4_000L).shouldNotify)
    }

    @Test
    fun cooldownSuppressesNonUrgentThresholdAlert() {
        val policy = NavigationUpdatePolicy(cooldownMs = 4_000L)

        // Maneuver change at t=1000ms sets cooldown
        assertTrue(policy.evaluate(baseTurn.copy(distance = "600 m", distanceMeters = 600), nowMs = 1_000L).shouldNotify)

        // Crossing 500m at t=2500ms (< 4000ms cooldown) is suppressed
        assertFalse(policy.evaluate(baseTurn.copy(distance = "480 m", distanceMeters = 480), nowMs = 2_500L).shouldNotify)

        // Once cooldown elapses at t=5500ms, 500m threshold fires
        assertTrue(policy.evaluate(baseTurn.copy(distance = "470 m", distanceMeters = 470), nowMs = 5_500L).shouldNotify)
    }

    @Test
    fun liveDistanceUpdatesEmitSilentRefreshesWithoutBuzzing() {
        val policy = NavigationUpdatePolicy()
        assertTrue(policy.evaluate(baseTurn.copy(distance = "450 m", distanceMeters = 450), nowMs = 0L, liveDistanceUpdates = true).shouldNotify)

        // Small 10m tick < 5s is suppressed
        assertFalse(policy.evaluate(baseTurn.copy(distance = "440 m", distanceMeters = 440), nowMs = 2_000L, liveDistanceUpdates = true).shouldNotify)

        // >= 50m drop triggers silent live update
        val liveTick = policy.evaluate(baseTurn.copy(distance = "390 m", distanceMeters = 390), nowMs = 3_000L, liveDistanceUpdates = true)
        assertTrue(liveTick.shouldNotify)
        assertFalse(liveTick.shouldAlert)
    }

    @Test
    fun respectsCustomVibrationPulsesPerManeuver() {
        val policy = NavigationUpdatePolicy()

        val turnDecision = policy.evaluate(
            baseTurn.copy(distance = "400 m", distanceMeters = 400),
            nowMs = 0L,
            turnPulses = 2,
            roundaboutPulses = 3,
            closePulses = 1,
            arrivePulses = 0
        )
        assertEquals(2, turnDecision.alertCount)

        val roundaboutDecision = policy.evaluate(
            NavData("300 m", "Ring Rd", NavDirection.ROUNDABOUT, distanceMeters = 300, exitNumber = 2),
            nowMs = 5_000L,
            turnPulses = 2,
            roundaboutPulses = 3,
            closePulses = 1,
            arrivePulses = 0
        )
        assertEquals(3, roundaboutDecision.alertCount)

        val arriveDecision = policy.evaluate(
            NavData("0 m", "Home", NavDirection.ARRIVE, distanceMeters = 0),
            nowMs = 10_000L,
            turnPulses = 2,
            roundaboutPulses = 3,
            closePulses = 1,
            arrivePulses = 0
        )
        assertFalse(arriveDecision.shouldAlert)
        assertEquals(0, arriveDecision.alertCount)
    }
}
