package com.example.engine.pose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

private const val TAG = "MediaPipePoseAnalyzer"
private const val MODEL_ASSET_NAME = "pose_landmarker_lite.task"

class MediaPipePoseAnalyzer(
    context: Context,
    private val isFrontCamera: () -> Boolean,
    private val onResult: (List<PosePoint>, Long) -> Unit,
    private val onError: (String) -> Unit,
) : ImageAnalysis.Analyzer {

    private var landmarker: PoseLandmarker? = null

    init {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_NAME)
                .build()
            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.45f)
                .setMinPosePresenceConfidence(0.45f)
                .setMinTrackingConfidence(0.45f)
                .setResultListener { result: PoseLandmarkerResult, _ ->
                    val firstPose = result.landmarks().firstOrNull()
                    if (firstPose != null) {
                        val pts = firstPose.map { lm ->
                            PosePoint(
                                x = lm.x(),
                                y = lm.y(),
                                z = lm.z(),
                                visibility = lm.visibility().orElse(0.8f)
                            )
                        }
                        onResult(pts, SystemClock.elapsedRealtime())
                    } else {
                        onResult(emptyList(), SystemClock.elapsedRealtime())
                    }
                }
                .setErrorListener { error ->
                    Log.e(TAG, "PoseLandmarker runtime error", error)
                    onError(error.localizedMessage ?: "Pose detection interrupted.")
                }
                .build()
            landmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MediaPipe PoseLandmarker", e)
            onError("MediaPipe model failed to load: ${e.localizedMessage}")
        }
    }

    override fun analyze(imageProxy: ImageProxy) {
        val activeLandmarker = landmarker
        if (activeLandmarker == null) {
            imageProxy.close()
            return
        }
        try {
            val bitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees.toFloat()
            val matrix = Matrix().apply {
                postRotate(rotationDegrees)
                if (isFrontCamera()) {
                    postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
                }
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            val mpImage = BitmapImageBuilder(rotated).build()
            activeLandmarker.detectAsync(mpImage, SystemClock.uptimeMillis())
        } catch (e: Exception) {
            Log.w(TAG, "Frame analysis skipped: ${e.message}")
        } finally {
            imageProxy.close()
        }
    }

    fun close() {
        try {
            landmarker?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing PoseLandmarker: ${e.message}")
        } finally {
            landmarker = null
        }
    }
}
