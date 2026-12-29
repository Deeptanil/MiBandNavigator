package com.satvik.mibandnavigator

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GpxPoint(val lat: Double, val lon: Double, val name: String = "")

data class GpxTurnStep(
    val direction: NavDirection,
    val distanceMeters: Int,
    val label: String
)

data class GpxRouteSummary(
    val routeName: String,
    val pointCount: Int,
    val totalDistanceMeters: Int,
    val steps: List<GpxTurnStep>
)

object GpxRouteManager {
    private val pointRegex = Regex(
        """<(?:trkpt|rtept|wpt)\b[^>]*\blat=["']([-+]?\d+(?:\.\d+)?)["'][^>]*\blon=["']([-+]?\d+(?:\.\d+)?)["'][^>]*>""",
        RegexOption.IGNORE_CASE
    )
    private val nameRegex = Regex("""<name>\s*([^<]+?)\s*</name>""", RegexOption.IGNORE_CASE)

    fun parseGpx(xml: String): GpxRouteSummary? {
        val points = pointRegex.findAll(xml).mapNotNull { m ->
            val lat = m.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
            val lon = m.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
            GpxPoint(lat, lon)
        }.toList()
        if (points.size < 2) return null

        val routeName = nameRegex.find(xml)?.groupValues?.get(1)?.trim()?.ifBlank { "GPX Route" } ?: "GPX Route"
        var totalMeters = 0.0
        var segmentAccum = 0.0
        val steps = mutableListOf<GpxTurnStep>()

        for (i in 1 until points.size) {
            val seg = haversineMeters(points[i - 1], points[i])
            totalMeters += seg
            segmentAccum += seg

            if (i < points.size - 1 && segmentAccum >= 25.0) {
                val b1 = bearingDegrees(points[i - 1], points[i])
                val b2 = bearingDegrees(points[i], points[i + 1])
                val turnDir = classifyBearingDelta(normalizeAngleDelta(b2 - b1))
                if (turnDir != NavDirection.STRAIGHT) {
                    steps.add(
                        GpxTurnStep(
                            direction = turnDir,
                            distanceMeters = segmentAccum.roundToInt(),
                            label = routeName
                        )
                    )
                    segmentAccum = 0.0
                }
            }
        }

        steps.add(
            GpxTurnStep(
                direction = NavDirection.ARRIVE,
                distanceMeters = segmentAccum.roundToInt(),
                label = routeName
            )
        )

        return GpxRouteSummary(
            routeName = routeName,
            pointCount = points.size,
            totalDistanceMeters = totalMeters.roundToInt(),
            steps = steps
        )
    }

    internal fun classifyBearingDelta(deltaDeg: Double): NavDirection = when {
        deltaDeg in -22.0..22.0 -> NavDirection.STRAIGHT
        deltaDeg in -55.0..-22.0 -> NavDirection.SLIGHT_LEFT
        deltaDeg in -125.0..-55.0 -> NavDirection.TURN_LEFT
        deltaDeg in -160.0..-125.0 -> NavDirection.SHARP_LEFT
        deltaDeg in 22.0..55.0 -> NavDirection.SLIGHT_RIGHT
        deltaDeg in 55.0..125.0 -> NavDirection.TURN_RIGHT
        deltaDeg in 125.0..160.0 -> NavDirection.SHARP_RIGHT
        else -> NavDirection.U_TURN
    }

    internal fun normalizeAngleDelta(delta: Double): Double {
        var d = (delta + 540.0) % 360.0 - 180.0
        if (d < -180.0) d += 360.0
        return d
    }

    internal fun haversineMeters(a: GpxPoint, b: GpxPoint): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    internal fun bearingDegrees(a: GpxPoint, b: GpxPoint): Double {
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }
}
