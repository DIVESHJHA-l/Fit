package com.example

import com.example.data.model.LevelProgression
import com.example.engine.pose.ExerciseDetectorEngine
import com.example.engine.pose.PoseLandmarkIndex
import com.example.engine.pose.PosePoint
import com.example.engine.run.GpsFilter
import com.example.engine.run.GpsRejectReason
import com.example.engine.run.TrackPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BeastEngineTest {

    private fun blankPose(visibility: Float = 0.95f): MutableList<PosePoint> =
        MutableList(33) { PosePoint(0.5f, 0.5f, 0f, visibility) }

    /** Builds a pose where shoulder-elbow-wrist forms [elbowAngleDeg] and shoulder-hip-ankle is straight (178°). */
    private fun makePushUpPose(elbowAngleDeg: Double, visibility: Float = 0.95f): List<PosePoint> {
        val pts = blankPose(visibility)
        // Straight plank torso & legs (178°)
        pts[PoseLandmarkIndex.LEFT_SHOULDER] = PosePoint(0.30f, 0.50f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_SHOULDER] = PosePoint(0.30f, 0.50f, 0f, visibility)
        pts[PoseLandmarkIndex.LEFT_HIP] = PosePoint(0.55f, 0.50f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_HIP] = PosePoint(0.55f, 0.50f, 0f, visibility)
        pts[PoseLandmarkIndex.LEFT_ANKLE] = PosePoint(0.80f, 0.51f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_ANKLE] = PosePoint(0.80f, 0.51f, 0f, visibility)
        // Place elbow at (0.30, 0.65), shoulder at (0.30, 0.50) (vector up), wrist rotated by elbowAngleDeg
        val rad = elbowAngleDeg * PI / 180.0
        val wx = (0.30 + 0.15 * sin(rad)).toFloat()
        val wy = (0.65 - 0.15 * cos(rad)).toFloat()
        pts[PoseLandmarkIndex.LEFT_ELBOW] = PosePoint(0.30f, 0.65f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_ELBOW] = PosePoint(0.30f, 0.65f, 0f, visibility)
        pts[PoseLandmarkIndex.LEFT_WRIST] = PosePoint(wx, wy, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_WRIST] = PosePoint(wx, wy, 0f, visibility)
        return pts
    }

    /** Builds a pose where hip-knee-ankle forms [kneeAngleDeg]. */
    private fun makeSquatPose(kneeAngleDeg: Double, visibility: Float = 0.95f): List<PosePoint> {
        val pts = blankPose(visibility)
        pts[PoseLandmarkIndex.LEFT_HIP] = PosePoint(0.50f, 0.40f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_HIP] = PosePoint(0.50f, 0.40f, 0f, visibility)
        pts[PoseLandmarkIndex.LEFT_KNEE] = PosePoint(0.50f, 0.60f, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_KNEE] = PosePoint(0.50f, 0.60f, 0f, visibility)
        val rad = kneeAngleDeg * PI / 180.0
        val ax = (0.50 + 0.20 * sin(rad)).toFloat()
        val ay = (0.60 - 0.20 * cos(rad)).toFloat()
        pts[PoseLandmarkIndex.LEFT_ANKLE] = PosePoint(ax, ay, 0f, visibility)
        pts[PoseLandmarkIndex.RIGHT_ANKLE] = PosePoint(ax, ay, 0f, visibility)
        return pts
    }

    private fun makePlankPose(hipAngleDeg: Double): List<PosePoint> {
        val pts = blankPose(0.95f)
        pts[PoseLandmarkIndex.LEFT_SHOULDER] = PosePoint(0.25f, 0.50f, 0f, 0.95f)
        pts[PoseLandmarkIndex.RIGHT_SHOULDER] = PosePoint(0.25f, 0.50f, 0f, 0.95f)
        pts[PoseLandmarkIndex.LEFT_HIP] = PosePoint(0.50f, 0.50f, 0f, 0.95f)
        pts[PoseLandmarkIndex.RIGHT_HIP] = PosePoint(0.50f, 0.50f, 0f, 0.95f)
        val rad = hipAngleDeg * PI / 180.0
        val ax = (0.50 - 0.25 * cos(rad)).toFloat()
        val ay = (0.50 + 0.25 * sin(rad)).toFloat()
        pts[PoseLandmarkIndex.LEFT_ANKLE] = PosePoint(ax, ay, 0f, 0.95f)
        pts[PoseLandmarkIndex.RIGHT_ANKLE] = PosePoint(ax, ay, 0f, 0.95f)
        return pts
    }

    @Test
    fun pushUpCountsValidRepAndRejectsIncomplete() {
        val engine = ExerciseDetectorEngine("push_ups", minRepCooldownMs = 300L)
        var t = 1_000L
        // Incomplete rep: dip to 125° then return to 170°
        repeat(6) {
            engine.processLandmarks(makePushUpPose(170.0), t); t += 100L
        }
        repeat(6) {
            engine.processLandmarks(makePushUpPose(125.0), t); t += 100L
        }
        repeat(8) {
            engine.processLandmarks(makePushUpPose(170.0), t); t += 100L
        }
        var snap = engine.processLandmarks(makePushUpPose(170.0), t); t += 100L
        assertEquals(0, snap.reps)
        assertTrue("Expected rejected incomplete rep", snap.rejectedReps >= 1)

        // Full valid rep: down to 85° then lock out at 172°
        repeat(8) {
            engine.processLandmarks(makePushUpPose(85.0), t); t += 100L
        }
        repeat(10) {
            snap = engine.processLandmarks(makePushUpPose(172.0), t); t += 100L
        }
        assertEquals(1, snap.reps)
        assertFalse(snap.manuallyCorrected)

        // Manual correction clearly flags record
        val corrected = engine.applyManualCorrection(3)
        assertEquals(3, corrected.reps)
        assertTrue(corrected.manuallyCorrected)
    }

    @Test
    fun squatCountsValidRepAndBlocksRapidDoubleCount() {
        val engine = ExerciseDetectorEngine("squats", minRepCooldownMs = 600L)
        var t = 5_000L
        repeat(5) { engine.processLandmarks(makeSquatPose(175.0), t); t += 80L }
        repeat(8) { engine.processLandmarks(makeSquatPose(90.0), t); t += 80L }
        var snap = engine.processLandmarks(makeSquatPose(175.0), t)
        repeat(8) { snap = engine.processLandmarks(makeSquatPose(175.0), t); t += 80L }
        assertEquals(1, snap.reps)
    }

    @Test
    fun plankAdvancesOnlyWhenBodyAligned() {
        val engine = ExerciseDetectorEngine("plank")
        var t = 0L
        // Sagging plank (120°) should NOT advance hold timer
        repeat(10) {
            t += 200L
            engine.processLandmarks(makePlankPose(120.0), t)
        }
        val saggingSnap = engine.processLandmarks(makePlankPose(120.0), t + 200L)
        assertEquals(0, saggingSnap.holdSeconds)

        // Rigid straight plank (176°) SHOULD advance hold timer
        repeat(12) {
            t += 250L
            engine.processLandmarks(makePlankPose(176.0), t)
        }
        val alignedSnap = engine.processLandmarks(makePlankPose(176.0), t + 250L)
        assertTrue("Expected holdSeconds >= 2, got ${alignedSnap.holdSeconds}", alignedSnap.holdSeconds >= 2)
    }

    @Test
    fun unknownDetectorReportsManualTracking() {
        val engine = ExerciseDetectorEngine("custom_manual")
        val snap = engine.processLandmarks(blankPose(), 100L)
        assertFalse(snap.inFrame)
        assertTrue(snap.feedback.contains("manual", ignoreCase = true))
    }

    @Test
    fun gpsFilterRejectsBadAccuracyJitterAndTeleports() {
        val base = TrackPoint(lat = 37.7749, lng = -122.4194, accuracyM = 8f, timestampMs = 1_000L)
        // First valid anchor
        assertEquals(GpsRejectReason.ACCEPTED, GpsFilter.evaluatePoint(null, base).first)

        // Poor accuracy rejected
        val blurry = base.copy(accuracyM = 45f, timestampMs = 2_000L)
        assertEquals(GpsRejectReason.POOR_ACCURACY, GpsFilter.evaluatePoint(base, blurry).first)

        // Micro-jitter (< 1.8m) rejected
        val jitter = base.copy(lat = base.lat + 0.000005, timestampMs = 2_000L)
        assertEquals(GpsRejectReason.MICRO_JITTER, GpsFilter.evaluatePoint(base, jitter).first)

        // Teleport jump (~110m in 1s) rejected
        val jump = base.copy(lat = base.lat + 0.001, timestampMs = 2_000L)
        assertEquals(GpsRejectReason.TELEPORT_JUMP, GpsFilter.evaluatePoint(base, jump).first)

        // Normal running step (~11m in 3s ≈ 3.7 m/s) accepted
        val step = base.copy(lat = base.lat + 0.0001, timestampMs = 4_000L)
        val (reason, dist) = GpsFilter.evaluatePoint(base, step)
        assertEquals(GpsRejectReason.ACCEPTED, reason)
        assertTrue("Expected ~11m step, got $dist", dist in 9.0..13.5)

        // Encode/decode round-trip
        val encoded = GpsFilter.encodeRoute(listOf(base, step))
        val decoded = GpsFilter.decodeRoute(encoded)
        assertEquals(2, decoded.size)
        assertEquals("5:00", GpsFilter.formatPace(300.0))
        assertEquals("02:05", GpsFilter.formatDuration(125L))
        assertTrue(GpsFilter.estimateCalories(5000.0) > 300.0)
    }

    @Test
    fun levelProgressionCoversAllSevenTiersAndCapsXp() {
        assertEquals("Rookie", LevelProgression.tierForXp(0L).name)
        assertEquals("Beginner", LevelProgression.tierForXp(500L).name)
        assertEquals("Warrior", LevelProgression.tierForXp(1_500L).name)
        assertEquals("Athlete", LevelProgression.tierForXp(3_500L).name)
        assertEquals("Beast", LevelProgression.tierForXp(7_000L).name)
        assertEquals("Elite Beast", LevelProgression.tierForXp(13_000L).name)
        assertEquals("Legend", LevelProgression.tierForXp(25_000L).name)
        assertEquals(1f, LevelProgression.progressFraction(30_000L), 0.001f)
        assertEquals(1000L, LevelProgression.computeWorkoutXp(reps = 500, durationSec = 3600, xpPerRep = 10, baseXp = 100, multiplier = 2.0))
        assertEquals(1000L, LevelProgression.computeRunXp(distanceMeters = 50_000.0, durationSec = 10_000L, multiplier = 2.0))
    }
}
