package com.satvik.mibandnavigator

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/**
 * Lightweight on-demand GPS turn tracker for imported .gpx routes.
 * Only registers GPS listener while the user explicitly starts a GPX ride.
 */
object GpxNavigationTracker {
    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var activeRouteName: String = ""
        private set

    private var listener: LocationListener? = null

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(
        context: Context,
        summary: GpxRouteSummary,
        onStatusUpdate: (String) -> Unit
    ): Boolean {
        if (!hasLocationPermission(context) || summary.steps.isEmpty()) return false
        stop(context)

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        val appContext = context.applicationContext
        val notifier = NotificationHelper(appContext)
        val policy = NavigationUpdatePolicy()
        var stepIdx = 0
        var lastStepLatLon: GpxPoint? = null

        val locListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (!isRunning || stepIdx >= summary.steps.size) return
                val step = summary.steps[stepIdx]
                val targetDist = step.distanceMeters
                val prevLoc = lastStepLatLon
                val moved = if (prevLoc == null) {
                    lastStepLatLon = GpxPoint(location.latitude, location.longitude)
                    0
                } else {
                    GpxRouteManager.haversineMeters(prevLoc, GpxPoint(location.latitude, location.longitude)).roundToInt()
                }
                val remaining = (targetDist - moved).coerceAtLeast(0)
                val distLabel = if (remaining <= 15) "Now" else if (remaining >= 1000) "${"%.1f".format(remaining / 1000.0)} km" else "$remaining m"
                val nav = NavData(
                    distance = distLabel,
                    roadName = step.label,
                    direction = step.direction,
                    distanceMeters = remaining
                )
                val decision = policy.evaluate(nav, System.currentTimeMillis(), vibrationEnabled = true, liveDistanceUpdates = true)
                if (decision.shouldNotify) {
                    notifier.clear()
                    notifier.sendToBand(nav, alert = decision.shouldAlert)
                }
                onStatusUpdate("Step ${stepIdx + 1}/${summary.steps.size}: ${step.direction.name} in $distLabel")
                if (remaining <= 15 && stepIdx < summary.steps.lastIndex) {
                    stepIdx++
                    lastStepLatLon = GpxPoint(location.latitude, location.longitude)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return false
        }

        listener = locListener
        isRunning = true
        activeRouteName = summary.routeName
        lm.requestLocationUpdates(provider, 3_000L, 10f, locListener, Looper.getMainLooper())
        onStatusUpdate("Live GPS started for ${summary.routeName}")
        return true
    }

    @SuppressLint("MissingPermission")
    fun stop(context: Context) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        listener?.let { l ->
            runCatching { lm?.removeUpdates(l) }
        }
        listener = null
        isRunning = false
        activeRouteName = ""
        NotificationHelper(context.applicationContext).clear()
    }
}
