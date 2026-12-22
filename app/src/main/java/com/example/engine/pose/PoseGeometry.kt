package com.example.engine.pose

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class PosePoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val visibility: Float = 1f,
)

/**
 * Standard MediaPipe Pose Landmarker 33-point indices.
 */
object PoseLandmarkIndex {
    const val NOSE = 0
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28

    val SKELETON_CONNECTIONS = listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_SHOULDER to LEFT_ELBOW,
        LEFT_ELBOW to LEFT_WRIST,
        RIGHT_SHOULDER to RIGHT_ELBOW,
        RIGHT_ELBOW to RIGHT_WRIST,
        LEFT_SHOULDER to LEFT_HIP,
        RIGHT_SHOULDER to RIGHT_HIP,
        LEFT_HIP to RIGHT_HIP,
        LEFT_HIP to LEFT_KNEE,
        LEFT_KNEE to LEFT_ANKLE,
        RIGHT_HIP to RIGHT_KNEE,
        RIGHT_KNEE to RIGHT_ANKLE,
        NOSE to LEFT_SHOULDER,
        NOSE to RIGHT_SHOULDER,
    )
}

object PoseGeometry {
    fun angleDegrees(a: PosePoint, b: PosePoint, c: PosePoint): Double {
        val rad = atan2((c.y - b.y).toDouble(), (c.x - b.x).toDouble()) -
            atan2((a.y - b.y).toDouble(), (a.x - b.x).toDouble())
        var deg = abs(rad * 180.0 / PI)
        if (deg > 180.0) deg = 360.0 - deg
        return deg
    }

    fun distance(a: PosePoint, b: PosePoint): Double =
        hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble())

    fun midpoint(a: PosePoint, b: PosePoint): PosePoint = PosePoint(
        x = (a.x + b.x) / 2f,
        y = (a.y + b.y) / 2f,
        z = (a.z + b.z) / 2f,
        visibility = minOf(a.visibility, b.visibility)
    )

    fun isVisible(point: PosePoint, threshold: Float = 0.45f): Boolean =
        point.visibility >= threshold && point.x in -0.05f..1.05f && point.y in -0.05f..1.05f

    fun averageVisibility(points: List<PosePoint>, indices: List<Int>): Float {
        if (indices.isEmpty() || points.size <= indices.max()) return 0f
        return indices.map { points[it].visibility }.average().toFloat().coerceIn(0f, 1f)
    }

    fun bestSideAngle(
        points: List<PosePoint>,
        leftTriple: Triple<Int, Int, Int>,
        rightTriple: Triple<Int, Int, Int>,
    ): Pair<Double, Float> {
        val lVis = minOf(
            points[leftTriple.first].visibility,
            points[leftTriple.second].visibility,
            points[leftTriple.third].visibility
        )
        val rVis = minOf(
            points[rightTriple.first].visibility,
            points[rightTriple.second].visibility,
            points[rightTriple.third].visibility
        )
        return if (lVis >= rVis) {
            angleDegrees(points[leftTriple.first], points[leftTriple.second], points[leftTriple.third]) to lVis
        } else {
            angleDegrees(points[rightTriple.first], points[rightTriple.second], points[rightTriple.third]) to rVis
        }
    }
}
