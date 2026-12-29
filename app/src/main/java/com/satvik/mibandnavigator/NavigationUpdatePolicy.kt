package com.satvik.mibandnavigator

enum class DistanceThreshold(val maxMeters: Int) {
    M500(500),
    M200(200),
    M50(50),
    NOW(15)
}

data class AlertDecision(
    val shouldNotify: Boolean,
    val shouldAlert: Boolean,
    val crossedThreshold: DistanceThreshold? = null,
    val reason: String = "",
    val alertCount: Int = 0
)

class NavigationUpdatePolicy(
    private val thresholdsMeters: List<Int> = listOf(500, 200, 50, 15),
    private val hysteresisMeters: Int = 25,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    private var lastNotifiedData: NavData? = null
    private var lastAlertTimeMs: Long = Long.MIN_VALUE
    private var lastLiveTickTimeMs: Long = Long.MIN_VALUE
    private val firedThresholds = mutableSetOf<Int>()

    fun reset() {
        lastNotifiedData = null
        lastAlertTimeMs = Long.MIN_VALUE
        lastLiveTickTimeMs = Long.MIN_VALUE
        firedThresholds.clear()
    }

    fun evaluate(
        current: NavData,
        nowMs: Long = System.currentTimeMillis(),
        vibrationEnabled: Boolean = true,
        liveDistanceUpdates: Boolean = false,
        turnPulses: Int = 1,
        closePulses: Int = 3,
        roundaboutPulses: Int = 1,
        arrivePulses: Int = 3,
        hazardAlertsEnabled: Boolean = false,
        hazardPulses: Int = 2,
        rerouteAlertsEnabled: Boolean = false,
        reroutePulses: Int = 2
    ): AlertDecision {
        val previous = lastNotifiedData
        if (current.isRerouting) {
            if (!rerouteAlertsEnabled || previous?.isRerouting == true) {
                return AlertDecision(shouldNotify = false, shouldAlert = false, reason = "rerouting_suppressed")
            }
            lastNotifiedData = current
            val pulses = if (vibrationEnabled) reroutePulses.coerceIn(0, 5) else 0
            return AlertDecision(
                shouldNotify = true,
                shouldAlert = pulses > 0,
                reason = "rerouting",
                alertCount = pulses
            )
        }
        val maneuverChanged = isNewManeuver(previous, current)

        if (maneuverChanged) {
            firedThresholds.clear()
            current.distanceMeters?.let { meters ->
                // Mark already-passed thresholds except the active immediate one so we don't fire stale bands
                val activeThreshold = matchingThreshold(meters)
                thresholdsMeters.filter { it > (activeThreshold ?: Int.MAX_VALUE) }.forEach { firedThresholds.add(it) }
                activeThreshold?.let { firedThresholds.add(it) }
            }
            lastNotifiedData = current
            lastLiveTickTimeMs = nowMs
            if (vibrationEnabled) {
                lastAlertTimeMs = nowMs
            }
            val isVeryClose = (current.distanceMeters != null && current.distanceMeters <= 50) ||
                current.direction == NavDirection.ARRIVE ||
                current.direction == NavDirection.ARRIVE_LEFT ||
                current.direction == NavDirection.ARRIVE_RIGHT
            val pulses = if (vibrationEnabled) {
                resolvePulseCount(current.direction, isVeryClose, turnPulses, closePulses, roundaboutPulses, arrivePulses)
            } else 0
            return AlertDecision(
                shouldNotify = true,
                shouldAlert = pulses > 0,
                crossedThreshold = current.distanceMeters?.let { toThresholdEnum(matchingThreshold(it)) },
                reason = "maneuver_changed",
                alertCount = pulses
            )
        }

        val meters = current.distanceMeters ?: return AlertDecision(
            shouldNotify = false,
            shouldAlert = false,
            reason = "no_numeric_distance"
        )

        // Reset a fired threshold only if GPS moves well back above threshold + hysteresis (e.g. reroute)
        firedThresholds.removeAll { threshold -> meters > threshold + hysteresisMeters }

        val crossed = matchingThreshold(meters)
        if (crossed == null || crossed in firedThresholds) {
            if (hazardAlertsEnabled && current.hazardAlert.isNotEmpty() && current.hazardAlert != previous?.hazardAlert) {
                lastNotifiedData = current
                val pulses = if (vibrationEnabled) hazardPulses.coerceIn(0, 5) else 0
                return AlertDecision(
                    shouldNotify = true,
                    shouldAlert = pulses > 0,
                    reason = "hazard_alert",
                    alertCount = pulses
                )
            }
            if (liveDistanceUpdates && shouldSendLiveTick(previous, meters, nowMs)) {
                lastNotifiedData = current
                lastLiveTickTimeMs = nowMs
                return AlertDecision(
                    shouldNotify = true,
                    shouldAlert = false,
                    reason = "live_distance_tick"
                )
            }
            return AlertDecision(
                shouldNotify = false,
                shouldAlert = false,
                reason = "suppressed_intermediate_tick"
            )
        }

        val isUrgent = crossed <= 50 ||
            current.direction == NavDirection.ARRIVE ||
            current.direction == NavDirection.ARRIVE_LEFT ||
            current.direction == NavDirection.ARRIVE_RIGHT
        val inCooldown = lastAlertTimeMs != Long.MIN_VALUE && (nowMs - lastAlertTimeMs) < cooldownMs
        if (!isUrgent && inCooldown) {
            return AlertDecision(
                shouldNotify = false,
                shouldAlert = false,
                reason = "cooldown_active"
            )
        }

        firedThresholds.add(crossed)
        lastNotifiedData = current
        lastLiveTickTimeMs = nowMs
        val isVeryClose = crossed <= 50 || current.direction == NavDirection.ARRIVE ||
            current.direction == NavDirection.ARRIVE_LEFT || current.direction == NavDirection.ARRIVE_RIGHT
        val isImportantThreshold = crossed <= 200 || isVeryClose
        val alertCount = if (vibrationEnabled && isImportantThreshold) {
            resolvePulseCount(current.direction, isVeryClose, turnPulses, closePulses, roundaboutPulses, arrivePulses)
        } else 0
        val shouldAlert = alertCount > 0
        if (shouldAlert) {
            lastAlertTimeMs = nowMs
        }

        return AlertDecision(
            shouldNotify = true,
            shouldAlert = shouldAlert,
            crossedThreshold = toThresholdEnum(crossed),
            reason = "threshold_crossed_$crossed",
            alertCount = alertCount
        )
    }

    private fun resolvePulseCount(
        direction: NavDirection,
        isVeryClose: Boolean,
        turnPulses: Int,
        closePulses: Int,
        roundaboutPulses: Int,
        arrivePulses: Int
    ): Int = when {
        direction == NavDirection.ARRIVE ||
            direction == NavDirection.ARRIVE_LEFT ||
            direction == NavDirection.ARRIVE_RIGHT -> arrivePulses.coerceIn(0, 5)
        isVeryClose -> closePulses.coerceIn(0, 5)
        direction == NavDirection.ROUNDABOUT -> roundaboutPulses.coerceIn(0, 5)
        else -> turnPulses.coerceIn(0, 5)
    }

    private fun shouldSendLiveTick(previous: NavData?, meters: Int, nowMs: Long): Boolean {
        val prevMeters = previous?.distanceMeters ?: return false
        if (prevMeters == meters) return false
        val delta = kotlin.math.abs(prevMeters - meters)
        val elapsed = if (lastLiveTickTimeMs == Long.MIN_VALUE) Long.MAX_VALUE else nowMs - lastLiveTickTimeMs
        return delta >= 50 || (meters <= 500 && elapsed >= 5_000L)
    }

    private fun matchingThreshold(meters: Int): Int? =
        thresholdsMeters.sorted().firstOrNull { meters <= it }

    private fun toThresholdEnum(thresholdMeters: Int?): DistanceThreshold? = when (thresholdMeters) {
        null -> null
        in 0..15 -> DistanceThreshold.NOW
        in 16..50 -> DistanceThreshold.M50
        in 51..200 -> DistanceThreshold.M200
        else -> DistanceThreshold.M500
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 4_000L

        fun isNewManeuver(previous: NavData?, current: NavData): Boolean {
            if (previous == null) return true

            return previous.direction != current.direction ||
                previous.exitNumber != current.exitNumber ||
                normalizeRoad(previous.roadName) != normalizeRoad(current.roadName)
        }

        private fun normalizeRoad(roadName: String): String =
            roadName.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
