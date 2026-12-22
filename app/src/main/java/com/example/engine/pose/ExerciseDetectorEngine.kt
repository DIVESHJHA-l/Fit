package com.example.engine.pose

import kotlin.math.abs

enum class MovementPhase { READY, DESCENDING, PEAK_HOLD, ASCENDING }

data class DetectorSnapshot(
    val reps: Int = 0,
    val rejectedReps: Int = 0,
    val holdSeconds: Int = 0,
    val phase: MovementPhase = MovementPhase.READY,
    val confidence: Float = 0f,
    val inFrame: Boolean = false,
    val formGood: Boolean = true,
    val feedback: String = "Step into frame so your full body is visible.",
    val manuallyCorrected: Boolean = false,
    val averageConfidence: Double = 0.0,
)

/**
 * Configurable movement state machine supporting all 12 verified BEAST MODE exercises.
 * Uses hysteresis angles, minimum rep cooldown (no double counting), visibility gating,
 * and incomplete repetition rejection.
 */
class ExerciseDetectorEngine(
    private val detectorKey: String,
    private val minRepCooldownMs: Long = 380L,
    private val minConfidence: Float = 0.48f,
) {
    private var reps = 0
    private var rejectedReps = 0
    private var phase = MovementPhase.READY
    private var reachedPeak = false
    private var lastRepTimestampMs = 0L
    private var activeHoldMs = 0L
    private var lastFrameTimestampMs = 0L
    private var confidenceSum = 0.0
    private var confidenceSamples = 0L
    private var manuallyCorrected = false
    private var alternateSide = 0 // for alternating moves (lunges, mountain climbers, high knees)
    private var smoothPrimaryMetric = 0.0
    private var hasSmoothMetric = false

    private fun smooth(value: Double, alpha: Double = 0.42): Double {
        if (!hasSmoothMetric) {
            smoothPrimaryMetric = value
            hasSmoothMetric = true
        } else {
            smoothPrimaryMetric = alpha * value + (1.0 - alpha) * smoothPrimaryMetric
        }
        return smoothPrimaryMetric
    }

    fun processLandmarks(landmarks: List<PosePoint>, timestampMs: Long): DetectorSnapshot {
        if (landmarks.size < 29) {
            lastFrameTimestampMs = timestampMs
            return snapshot(confidence = 0f, inFrame = false, formGood = false, feedback = "No person detected in frame.")
        }

        val dtMs = if (lastFrameTimestampMs in 1 until timestampMs) (timestampMs - lastFrameTimestampMs).coerceAtMost(350L) else 0L
        lastFrameTimestampMs = timestampMs

        val result = when (detectorKey) {
            "push_ups" -> detectPushUp(landmarks, timestampMs)
            "pull_ups" -> detectPullUp(landmarks, timestampMs)
            "squats" -> detectSquat(landmarks, timestampMs)
            "sit_ups" -> detectSitUp(landmarks, timestampMs)
            "jumping_jacks" -> detectJumpingJack(landmarks, timestampMs)
            "lunges" -> detectLunge(landmarks, timestampMs)
            "plank" -> detectPlank(landmarks, dtMs)
            "burpees" -> detectBurpee(landmarks, timestampMs)
            "mountain_climbers" -> detectMountainClimber(landmarks, timestampMs)
            "high_knees" -> detectHighKnee(landmarks, timestampMs)
            "crunches" -> detectCrunch(landmarks, timestampMs)
            "shoulder_press" -> detectShoulderPress(landmarks, timestampMs)
            else -> Triple(0f, false, "This exercise uses manual tracking — AI detector not registered.")
        }

        val conf = result.first
        val inFrame = conf >= minConfidence
        if (inFrame) {
            confidenceSum += conf
            confidenceSamples++
        }
        return snapshot(
            confidence = conf,
            inFrame = inFrame,
            formGood = inFrame && !result.third.contains("incomplete", ignoreCase = true) && !result.third.contains("keep", ignoreCase = true),
            feedback = result.third
        )
    }

    private fun recordValidRep(timestampMs: Long): Boolean {
        if (timestampMs - lastRepTimestampMs < minRepCooldownMs) return false
        reps++
        lastRepTimestampMs = timestampMs
        phase = MovementPhase.READY
        reachedPeak = false
        return true
    }

    private fun detectPushUp(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val (elbowDegRaw, armVis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.LEFT_WRIST),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_ELBOW, PoseLandmarkIndex.RIGHT_WRIST)
        )
        val (hipDeg, hipVis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_ANKLE),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_ANKLE)
        )
        val conf = minOf(armVis, hipVis)
        if (conf < minConfidence) return Triple(conf, false, "Position camera at side floor level showing full body.")
        val elbowDeg = smooth(elbowDegRaw)
        if (hipDeg < 142.0) return Triple(conf, true, "Keep hips straight — avoid sagging or piking.")

        return when (phase) {
            MovementPhase.READY -> {
                if (elbowDeg < 140.0) {
                    phase = MovementPhase.DESCENDING
                    reachedPeak = false
                    Triple(conf, true, "Lower chest to 90° elbow depth.")
                } else Triple(conf, true, "Clean lockout. Begin rep.")
            }
            MovementPhase.DESCENDING -> {
                if (elbowDeg <= 98.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(conf, true, "Full depth hit! Drive up.")
                } else if (elbowDeg > 158.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(conf, true, "Incomplete rep rejected — go deeper.")
                } else Triple(conf, true, "Going down (${elbowDeg.toInt()}°)...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (elbowDeg > 115.0) phase = MovementPhase.ASCENDING
                Triple(conf, true, "Press up strong!")
            }
            MovementPhase.ASCENDING -> {
                if (elbowDeg >= 156.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(conf, true, "Clean push-up! Rep #$reps")
                    else Triple(conf, true, "Hold top position.")
                } else Triple(conf, true, "Lock out elbows at the top.")
            }
        }
    }

    private fun detectPullUp(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val conf = PoseGeometry.averageVisibility(
            p, listOf(PoseLandmarkIndex.NOSE, PoseLandmarkIndex.LEFT_WRIST, PoseLandmarkIndex.RIGHT_WRIST, PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.RIGHT_ELBOW)
        )
        if (conf < minConfidence) return Triple(conf, false, "Step back so head, bar, and full body are visible.")
        val wristY = (p[PoseLandmarkIndex.LEFT_WRIST].y + p[PoseLandmarkIndex.RIGHT_WRIST].y) / 2.0
        val noseY = p[PoseLandmarkIndex.NOSE].y.toDouble()
        val delta = smooth(noseY - wristY) // <= 0 means chin/nose above wrists!
        val (elbowDeg, _) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.LEFT_WRIST),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_ELBOW, PoseLandmarkIndex.RIGHT_WRIST)
        )

        return when (phase) {
            MovementPhase.READY -> {
                if (delta < 0.14 && elbowDeg < 145.0) {
                    phase = MovementPhase.ASCENDING
                    reachedPeak = false
                    Triple(conf, true, "Pull chin over wrist level.")
                } else Triple(conf, true, "Dead hang ready. Pull up.")
            }
            MovementPhase.ASCENDING -> {
                if (delta <= 0.02 || elbowDeg <= 72.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(conf, true, "Chin cleared! Lower with control.")
                } else if (delta > 0.22 && elbowDeg > 155.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(conf, true, "Incomplete pull rejected — pull higher.")
                } else Triple(conf, true, "Keep pulling up...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (delta > 0.06) phase = MovementPhase.DESCENDING
                Triple(conf, true, "Lower slowly.")
            }
            MovementPhase.DESCENDING -> {
                if (elbowDeg >= 150.0 && delta >= 0.14 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(conf, true, "Solid pull-up! Rep #$reps")
                    else Triple(conf, true, "Full hang.")
                } else Triple(conf, true, "Extend arms fully at bottom.")
            }
        }
    }

    private fun detectSquat(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val (kneeRaw, vis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.LEFT_ANKLE),
            Triple(PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_KNEE, PoseLandmarkIndex.RIGHT_ANKLE)
        )
        if (vis < minConfidence) return Triple(vis, false, "Show hips, knees, and ankles inside frame.")
        val kneeDeg = smooth(kneeRaw)

        return when (phase) {
            MovementPhase.READY -> {
                if (kneeDeg < 150.0) {
                    phase = MovementPhase.DESCENDING
                    reachedPeak = false
                    Triple(vis, true, "Sit hips back and down.")
                } else Triple(vis, true, "Stand tall. Start squat.")
            }
            MovementPhase.DESCENDING -> {
                if (kneeDeg <= 104.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(vis, true, "Parallel hit! Drive up.")
                } else if (kneeDeg > 164.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(vis, true, "Incomplete squat rejected — hit parallel.")
                } else Triple(vis, true, "Depth: ${kneeDeg.toInt()}°")
            }
            MovementPhase.PEAK_HOLD -> {
                if (kneeDeg > 120.0) phase = MovementPhase.ASCENDING
                Triple(vis, true, "Explode up through heels!")
            }
            MovementPhase.ASCENDING -> {
                if (kneeDeg >= 162.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(vis, true, "BEAST squat! Rep #$reps")
                    else Triple(vis, true, "Hold upright.")
                } else Triple(vis, true, "Stand all the way up.")
            }
        }
    }

    private fun detectSitUp(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val (torsoRaw, vis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_KNEE)
        )
        if (vis < minConfidence) return Triple(vis, false, "Set phone on side capturing shoulders, hips, and knees.")
        val angle = smooth(torsoRaw)

        return when (phase) {
            MovementPhase.READY -> {
                if (angle < 105.0) {
                    phase = MovementPhase.ASCENDING
                    reachedPeak = false
                    Triple(vis, true, "Curl torso toward knees.")
                } else Triple(vis, true, "Lie flat. Begin sit-up.")
            }
            MovementPhase.ASCENDING -> {
                if (angle <= 65.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(vis, true, "Top reached! Control down.")
                } else if (angle > 122.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(vis, true, "Incomplete sit-up rejected — curl higher.")
                } else Triple(vis, true, "Keep curling up...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (angle > 80.0) phase = MovementPhase.DESCENDING
                Triple(vis, true, "Lower shoulders down.")
            }
            MovementPhase.DESCENDING -> {
                if (angle >= 115.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(vis, true, "Core locked! Rep #$reps")
                    else Triple(vis, true, "Reset on mat.")
                } else Triple(vis, true, "Lower back to mat.")
            }
        }
    }

    private fun detectJumpingJack(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val conf = PoseGeometry.averageVisibility(
            p, listOf(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.LEFT_WRIST, PoseLandmarkIndex.RIGHT_WRIST, PoseLandmarkIndex.LEFT_ANKLE, PoseLandmarkIndex.RIGHT_ANKLE)
        )
        if (conf < minConfidence) return Triple(conf, false, "Face camera straight on with full height visible.")
        val shoulderWidth = PoseGeometry.distance(p[PoseLandmarkIndex.LEFT_SHOULDER], p[PoseLandmarkIndex.RIGHT_SHOULDER]).coerceAtLeast(0.05)
        val ankleRatio = PoseGeometry.distance(p[PoseLandmarkIndex.LEFT_ANKLE], p[PoseLandmarkIndex.RIGHT_ANKLE]) / shoulderWidth
        val handsUp = p[PoseLandmarkIndex.LEFT_WRIST].y < p[PoseLandmarkIndex.LEFT_SHOULDER].y &&
            p[PoseLandmarkIndex.RIGHT_WRIST].y < p[PoseLandmarkIndex.RIGHT_SHOULDER].y
        val handsDown = p[PoseLandmarkIndex.LEFT_WRIST].y > p[PoseLandmarkIndex.LEFT_HIP].y - 0.08f &&
            p[PoseLandmarkIndex.RIGHT_WRIST].y > p[PoseLandmarkIndex.RIGHT_HIP].y - 0.08f

        return when (phase) {
            MovementPhase.READY -> {
                if (handsUp && ankleRatio > 1.25) {
                    phase = MovementPhase.PEAK_HOLD
                    reachedPeak = true
                    Triple(conf, true, "Snap back to center!")
                } else Triple(conf, true, "Jump wide & hands overhead.")
            }
            MovementPhase.PEAK_HOLD -> {
                if (handsDown && ankleRatio < 0.95 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(conf, true, "Explosive! Rep #$reps")
                    else Triple(conf, true, "Keep pace!")
                } else Triple(conf, true, "Bring hands down & feet together.")
            }
            else -> {
                phase = MovementPhase.READY
                Triple(conf, true, "Ready.")
            }
        }
    }

    private fun detectLunge(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val leftDeg = PoseGeometry.angleDegrees(p[PoseLandmarkIndex.LEFT_HIP], p[PoseLandmarkIndex.LEFT_KNEE], p[PoseLandmarkIndex.LEFT_ANKLE])
        val rightDeg = PoseGeometry.angleDegrees(p[PoseLandmarkIndex.RIGHT_HIP], p[PoseLandmarkIndex.RIGHT_KNEE], p[PoseLandmarkIndex.RIGHT_ANKLE])
        val vis = PoseGeometry.averageVisibility(p, listOf(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_KNEE))
        if (vis < minConfidence) return Triple(vis, false, "Step to side angle so both legs show clearly.")
        val minKnee = smooth(minOf(leftDeg, rightDeg))

        return when (phase) {
            MovementPhase.READY -> {
                if (minKnee < 142.0) {
                    phase = MovementPhase.DESCENDING
                    reachedPeak = false
                    Triple(vis, true, "Drop rear knee low.")
                } else Triple(vis, true, "Step out into lunge.")
            }
            MovementPhase.DESCENDING -> {
                if (minKnee <= 104.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(vis, true, "Deep lunge! Push back up.")
                } else if (minKnee > 160.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(vis, true, "Incomplete lunge rejected — drop lower.")
                } else Triple(vis, true, "Lowering (${minKnee.toInt()}°)...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (minKnee > 125.0) phase = MovementPhase.ASCENDING
                Triple(vis, true, "Drive up!")
            }
            MovementPhase.ASCENDING -> {
                if (minKnee >= 158.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(vis, true, "Lunge locked! Rep #$reps")
                    else Triple(vis, true, "Switch legs.")
                } else Triple(vis, true, "Return to tall stance.")
            }
        }
    }

    private fun detectPlank(p: List<PosePoint>, dtMs: Long): Triple<Float, Boolean, String> {
        val (hipDeg, vis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_ANKLE),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_ANKLE)
        )
        if (vis < minConfidence) return Triple(vis, false, "Set phone low on side showing shoulders to ankles.")
        val aligned = hipDeg in 152.0..195.0
        return if (aligned) {
            activeHoldMs += dtMs
            val sec = (activeHoldMs / 1000L).toInt()
            reps = sec
            Triple(vis, true, "Rock solid plank! ${sec}s held.")
        } else {
            Triple(vis, true, "Keep body straight (${hipDeg.toInt()}°) — timer paused.")
        }
    }

    private fun detectBurpee(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val conf = PoseGeometry.averageVisibility(p, listOf(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_ANKLE))
        if (conf < minConfidence) return Triple(conf, false, "Side view with extra headroom for full burpee.")
        val shoulderHipYDelta = abs(p[PoseLandmarkIndex.LEFT_SHOULDER].y - p[PoseLandmarkIndex.LEFT_HIP].y)
        val wristAboveHead = p[PoseLandmarkIndex.LEFT_WRIST].y < p[PoseLandmarkIndex.NOSE].y &&
            p[PoseLandmarkIndex.RIGHT_WRIST].y < p[PoseLandmarkIndex.NOSE].y

        return when (phase) {
            MovementPhase.READY -> {
                if (shoulderHipYDelta < 0.14f) {
                    phase = MovementPhase.PEAK_HOLD
                    reachedPeak = true
                    Triple(conf, true, "Plank hit! Snap up & jump!")
                } else Triple(conf, true, "Drop down to plank.")
            }
            MovementPhase.PEAK_HOLD -> {
                if (shoulderHipYDelta > 0.22f) {
                    phase = MovementPhase.ASCENDING
                    Triple(conf, true, "Explode up overhead!")
                } else Triple(conf, true, "Pop feet under hips.")
            }
            MovementPhase.ASCENDING -> {
                if (wristAboveHead && reachedPeak) {
                    if (recordValidRep(ts)) Triple(conf, true, "BEAST burpee! Rep #$reps")
                    else Triple(conf, true, "Reset stance.")
                } else Triple(conf, true, "Reach overhead at top!")
            }
            else -> {
                phase = MovementPhase.READY
                Triple(conf, true, "Drop to plank.")
            }
        }
    }

    private fun detectMountainClimber(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val conf = PoseGeometry.averageVisibility(p, listOf(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.RIGHT_KNEE, PoseLandmarkIndex.LEFT_SHOULDER))
        if (conf < minConfidence) return Triple(conf, false, "Low side view showing plank and knees.")
        val torsoLen = PoseGeometry.distance(p[PoseLandmarkIndex.LEFT_SHOULDER], p[PoseLandmarkIndex.LEFT_HIP]).coerceAtLeast(0.08)
        val lDist = PoseGeometry.distance(p[PoseLandmarkIndex.LEFT_KNEE], p[PoseLandmarkIndex.LEFT_SHOULDER]) / torsoLen
        val rDist = PoseGeometry.distance(p[PoseLandmarkIndex.RIGHT_KNEE], p[PoseLandmarkIndex.RIGHT_SHOULDER]) / torsoLen

        val leftDriven = lDist < 0.92
        val rightDriven = rDist < 0.92
        return when {
            leftDriven && alternateSide != 1 -> {
                alternateSide = 1
                if (recordValidRep(ts)) Triple(conf, true, "Drive right knee! Rep #$reps")
                else Triple(conf, true, "Keep hips flat!")
            }
            rightDriven && alternateSide != 2 -> {
                alternateSide = 2
                if (recordValidRep(ts)) Triple(conf, true, "Drive left knee! Rep #$reps")
                else Triple(conf, true, "Keep pace!")
            }
            else -> Triple(conf, true, "Alternate knees rapidly toward chest.")
        }
    }

    private fun detectHighKnee(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val conf = PoseGeometry.averageVisibility(p, listOf(PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.LEFT_KNEE, PoseLandmarkIndex.RIGHT_KNEE))
        if (conf < minConfidence) return Triple(conf, false, "Face camera capturing hips and knees.")
        val leftUp = p[PoseLandmarkIndex.LEFT_KNEE].y <= p[PoseLandmarkIndex.LEFT_HIP].y + 0.04f
        val rightUp = p[PoseLandmarkIndex.RIGHT_KNEE].y <= p[PoseLandmarkIndex.RIGHT_HIP].y + 0.04f
        return when {
            leftUp && alternateSide != 1 -> {
                alternateSide = 1
                if (recordValidRep(ts)) Triple(conf, true, "Fast feet! Rep #$reps")
                else Triple(conf, true, "Drive right knee!")
            }
            rightUp && alternateSide != 2 -> {
                alternateSide = 2
                if (recordValidRep(ts)) Triple(conf, true, "Keep height! Rep #$reps")
                else Triple(conf, true, "Drive left knee!")
            }
            else -> Triple(conf, true, "Lift knees to hip height.")
        }
    }

    private fun detectCrunch(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val (torsoRaw, vis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_HIP, PoseLandmarkIndex.LEFT_KNEE),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_HIP, PoseLandmarkIndex.RIGHT_KNEE)
        )
        if (vis < minConfidence) return Triple(vis, false, "Low side view capturing shoulders, hips, and knees.")
        val angle = smooth(torsoRaw)

        return when (phase) {
            MovementPhase.READY -> {
                if (angle < 118.0) {
                    phase = MovementPhase.ASCENDING
                    reachedPeak = false
                    Triple(vis, true, "Squeeze upper abs tight.")
                } else Triple(vis, true, "Ready. Crunch up.")
            }
            MovementPhase.ASCENDING -> {
                if (angle <= 95.0) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(vis, true, "Peak squeeze! Lower down.")
                } else if (angle > 132.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(vis, true, "Incomplete crunch rejected — lift shoulders higher.")
                } else Triple(vis, true, "Squeeze higher...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (angle > 108.0) phase = MovementPhase.DESCENDING
                Triple(vis, true, "Control down.")
            }
            MovementPhase.DESCENDING -> {
                if (angle >= 122.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(vis, true, "Sharp crunch! Rep #$reps")
                    else Triple(vis, true, "Lower fully.")
                } else Triple(vis, true, "Return shoulders down.")
            }
        }
    }

    private fun detectShoulderPress(p: List<PosePoint>, ts: Long): Triple<Float, Boolean, String> {
        val (elbowRaw, vis) = PoseGeometry.bestSideAngle(
            p,
            Triple(PoseLandmarkIndex.LEFT_SHOULDER, PoseLandmarkIndex.LEFT_ELBOW, PoseLandmarkIndex.LEFT_WRIST),
            Triple(PoseLandmarkIndex.RIGHT_SHOULDER, PoseLandmarkIndex.RIGHT_ELBOW, PoseLandmarkIndex.RIGHT_WRIST)
        )
        if (vis < minConfidence) return Triple(vis, false, "Face camera from waist up with overhead clearance.")
        val elbowDeg = smooth(elbowRaw)
        val handsOverhead = p[PoseLandmarkIndex.LEFT_WRIST].y < p[PoseLandmarkIndex.LEFT_SHOULDER].y - 0.08f &&
            p[PoseLandmarkIndex.RIGHT_WRIST].y < p[PoseLandmarkIndex.RIGHT_SHOULDER].y - 0.08f

        return when (phase) {
            MovementPhase.READY -> {
                if (elbowDeg > 110.0 && handsOverhead) {
                    phase = MovementPhase.ASCENDING
                    reachedPeak = false
                    Triple(vis, true, "Press straight overhead.")
                } else Triple(vis, true, "Hands at shoulder height.")
            }
            MovementPhase.ASCENDING -> {
                if (elbowDeg >= 158.0 && handsOverhead) {
                    reachedPeak = true
                    phase = MovementPhase.PEAK_HOLD
                    Triple(vis, true, "Locked out! Lower under control.")
                } else if (elbowDeg < 90.0) {
                    rejectedReps++
                    phase = MovementPhase.READY
                    Triple(vis, true, "Incomplete press rejected — lock out arms.")
                } else Triple(vis, true, "Press higher (${elbowDeg.toInt()}°)...")
            }
            MovementPhase.PEAK_HOLD -> {
                if (elbowDeg < 130.0) phase = MovementPhase.DESCENDING
                Triple(vis, true, "Bring down to shoulders.")
            }
            MovementPhase.DESCENDING -> {
                if (elbowDeg <= 98.0 && reachedPeak) {
                    if (recordValidRep(ts)) Triple(vis, true, "Strong press! Rep #$reps")
                    else Triple(vis, true, "Reset at shoulders.")
                } else Triple(vis, true, "Lower to shoulder level.")
            }
        }
    }

    fun applyManualCorrection(newCount: Int): DetectorSnapshot {
        reps = newCount.coerceIn(0, 2000)
        manuallyCorrected = true
        return snapshot(
            confidence = if (confidenceSamples > 0) (confidenceSum / confidenceSamples).toFloat() else 0f,
            inFrame = true,
            formGood = true,
            feedback = "Count manually corrected to $reps (flagged in record)."
        )
    }

    fun reset() {
        reps = 0
        rejectedReps = 0
        phase = MovementPhase.READY
        reachedPeak = false
        lastRepTimestampMs = 0L
        activeHoldMs = 0L
        lastFrameTimestampMs = 0L
        confidenceSum = 0.0
        confidenceSamples = 0L
        manuallyCorrected = false
        alternateSide = 0
        hasSmoothMetric = false
    }

    private fun snapshot(confidence: Float, inFrame: Boolean, formGood: Boolean, feedback: String): DetectorSnapshot =
        DetectorSnapshot(
            reps = reps,
            rejectedReps = rejectedReps,
            holdSeconds = (activeHoldMs / 1000L).toInt(),
            phase = phase,
            confidence = confidence,
            inFrame = inFrame,
            formGood = formGood,
            feedback = feedback,
            manuallyCorrected = manuallyCorrected,
            averageConfidence = if (confidenceSamples > 0) confidenceSum / confidenceSamples else 0.0
        )
}
