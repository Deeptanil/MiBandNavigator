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
    val reason: String = ""
)

class NavigationUpdatePolicy(
    private val thresholdsMeters: List<Int> = listOf(500, 200, 50, 15),
    private val hysteresisMeters: Int = 25,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    private var lastNotifiedData: NavData? = null
    private var lastAlertTimeMs: Long = Long.MIN_VALUE
    private val firedThresholds = mutableSetOf<Int>()

    fun reset() {
        lastNotifiedData = null
        lastAlertTimeMs = Long.MIN_VALUE
        firedThresholds.clear()
    }

    fun evaluate(current: NavData, nowMs: Long = System.currentTimeMillis(), vibrationEnabled: Boolean = true): AlertDecision {
        val previous = lastNotifiedData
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
            if (vibrationEnabled) {
                lastAlertTimeMs = nowMs
            }
            return AlertDecision(
                shouldNotify = true,
                shouldAlert = vibrationEnabled,
                crossedThreshold = current.distanceMeters?.let { toThresholdEnum(matchingThreshold(it)) },
                reason = "maneuver_changed"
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
            return AlertDecision(
                shouldNotify = false,
                shouldAlert = false,
                reason = "suppressed_intermediate_tick"
            )
        }

        val isUrgent = crossed <= 50 || current.direction == NavDirection.ARRIVE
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
        val shouldAlert = vibrationEnabled
        if (shouldAlert) {
            lastAlertTimeMs = nowMs
        }

        return AlertDecision(
            shouldNotify = true,
            shouldAlert = shouldAlert,
            crossedThreshold = toThresholdEnum(crossed),
            reason = "threshold_crossed_$crossed"
        )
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
