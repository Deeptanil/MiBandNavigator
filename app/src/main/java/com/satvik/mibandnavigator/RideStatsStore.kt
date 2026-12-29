package com.satvik.mibandnavigator

import android.content.SharedPreferences

data class RideSummaryStats(
    val totalRides: Int,
    val totalTurns: Int,
    val totalDistanceMeters: Long,
    val lastRideDurationMinutes: Int,
    val lastWatchName: String
)

object RideStatsStore {
    private const val KEY_TOTAL_RIDES = "stats_total_rides"
    private const val KEY_TOTAL_TURNS = "stats_total_turns"
    private const val KEY_TOTAL_DIST_M = "stats_total_distance_m"
    private const val KEY_LAST_DURATION_MIN = "stats_last_duration_min"
    private const val KEY_LAST_WATCH = "stats_last_watch"

    fun recordTurn(prefs: SharedPreferences, watchName: String) {
        val turns = prefs.getInt(KEY_TOTAL_TURNS, 0) + 1
        prefs.edit()
            .putInt(KEY_TOTAL_TURNS, turns)
            .putString(KEY_LAST_WATCH, watchName)
            .apply()
    }

    fun recordRideCompleted(
        prefs: SharedPreferences,
        durationMs: Long,
        distanceMeters: Long,
        watchName: String
    ) {
        val rides = prefs.getInt(KEY_TOTAL_RIDES, 0) + 1
        val totalDist = prefs.getLong(KEY_TOTAL_DIST_M, 0L) + distanceMeters.coerceAtLeast(0L)
        val durationMin = (durationMs / 60_000L).toInt().coerceAtLeast(1)
        prefs.edit()
            .putInt(KEY_TOTAL_RIDES, rides)
            .putLong(KEY_TOTAL_DIST_M, totalDist)
            .putInt(KEY_LAST_DURATION_MIN, durationMin)
            .putString(KEY_LAST_WATCH, watchName)
            .apply()
    }

    fun read(prefs: SharedPreferences): RideSummaryStats = RideSummaryStats(
        totalRides = prefs.getInt(KEY_TOTAL_RIDES, 0),
        totalTurns = prefs.getInt(KEY_TOTAL_TURNS, 0),
        totalDistanceMeters = prefs.getLong(KEY_TOTAL_DIST_M, 0L),
        lastRideDurationMinutes = prefs.getInt(KEY_LAST_DURATION_MIN, 0),
        lastWatchName = prefs.getString(KEY_LAST_WATCH, "") ?: ""
    )

    fun reset(prefs: SharedPreferences) {
        prefs.edit()
            .remove(KEY_TOTAL_RIDES)
            .remove(KEY_TOTAL_TURNS)
            .remove(KEY_TOTAL_DIST_M)
            .remove(KEY_LAST_DURATION_MIN)
            .remove(KEY_LAST_WATCH)
            .apply()
    }
}
