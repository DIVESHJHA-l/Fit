package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import com.example.engine.pose.PoseLandmarkIndex
import com.example.engine.pose.PosePoint
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessGreen

@Composable
fun PoseOverlayCanvas(
    landmarks: List<PosePoint>,
    formGood: Boolean,
    modifier: Modifier = Modifier,
) {
    val boneColor = if (formGood) NeonOrange else ElectricRed
    val jointColor = if (formGood) SuccessGreen else ElectricRed

    Canvas(modifier = modifier) {
        if (landmarks.size < 29) return@Canvas
        PoseLandmarkIndex.SKELETON_CONNECTIONS.forEach { (startIdx, endIdx) ->
            val a = landmarks[startIdx]
            val b = landmarks[endIdx]
            if (a.visibility > 0.4f && b.visibility > 0.4f) {
                drawLine(
                    color = boneColor,
                    start = Offset(a.x * size.width, a.y * size.height),
                    end = Offset(b.x * size.width, b.y * size.height),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
            }
        }
        landmarks.forEachIndexed { idx, pt ->
            if (idx in listOf(0, 11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28) && pt.visibility > 0.4f) {
                val center = Offset(pt.x * size.width, pt.y * size.height)
                drawCircle(color = jointColor, radius = 10f, center = center)
                drawCircle(color = PureWhite, radius = 4f, center = center)
            }
        }
    }
}
