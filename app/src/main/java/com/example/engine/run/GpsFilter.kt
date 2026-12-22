package com.example.engine.run

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class TrackPoint(
    val lat: Double,
    val lng: Double,
    val accuracyM: Float,
    val timestampMs: Long,
    val speedMps: Float = 0f,
)

enum class GpsRejectReason { ACCEPTED, POOR_ACCURACY, TELEPORT_JUMP, MICRO_JITTER }

/**
 * Pure Kotlin GPS filtering & run telemetry engine (no Android dependencies, JVM testable).
 * Rejects inaccurate points and unrealistic GPS teleport jumps so distance is never fabricated.
 */
object GpsFilter {
    const val MAX_ACCEPTABLE_ACCURACY_M = 28f
    const val MAX_HUMAN_SPEED_MPS = 12.0 // ~43 km/h sprint ceiling
    const val MIN_STEP_DISTANCE_M = 1.8

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    fun evaluatePoint(previous: TrackPoint?, candidate: TrackPoint): Pair<GpsRejectReason, Double> {
        if (candidate.accuracyM > MAX_ACCEPTABLE_ACCURACY_M || candidate.accuracyM <= 0f) {
            return GpsRejectReason.POOR_ACCURACY to 0.0
        }
        if (previous == null) return GpsRejectReason.ACCEPTED to 0.0
        val dtSec = ((candidate.timestampMs - previous.timestampMs) / 1000.0).coerceAtLeast(0.5)
        val dist = haversineMeters(previous.lat, previous.lng, candidate.lat, candidate.lng)
        if (dist < MIN_STEP_DISTANCE_M) return GpsRejectReason.MICRO_JITTER to 0.0
        val impliedSpeed = dist / dtSec
        if (impliedSpeed > MAX_HUMAN_SPEED_MPS) return GpsRejectReason.TELEPORT_JUMP to 0.0
        return GpsRejectReason.ACCEPTED to dist
    }

    fun paceSecPerKm(distanceMeters: Double, durationSec: Long): Double {
        if (distanceMeters < 10.0 || durationSec <= 0L) return 0.0
        return (durationSec / (distanceMeters / 1000.0)).coerceIn(0.0, 3600.0)
    }

    fun formatPace(secPerKm: Double): String {
        if (secPerKm <= 0.0 || secPerKm.isNaN()) return "--:--"
        val total = secPerKm.toInt()
        val m = total / 60
        val s = total % 60
        return "%d:%02d".format(m, s)
    }

    fun formatDuration(totalSec: Long): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    fun estimateCalories(distanceMeters: Double, weightKg: Double = 70.0): Double =
        (distanceMeters / 1000.0) * weightKg * 1.036

    fun encodeRoute(points: List<TrackPoint>, maxPoints: Int = 250): String {
        if (points.isEmpty()) return ""
        val step = (points.size / maxPoints).coerceAtLeast(1)
        return points.filterIndexed { idx, _ -> idx % step == 0 || idx == points.lastIndex }
            .joinToString(";") { "%.5f,%.5f".format(java.util.Locale.US, it.lat, it.lng) }
    }

    fun decodeRoute(encoded: String): List<Pair<Double, Double>> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size == 2) {
                val lat = parts[0].toDoubleOrNull()
                val lng = parts[1].toDoubleOrNull()
                if (lat != null && lng != null) lat to lng else null
            } else null
        }
    }
}
