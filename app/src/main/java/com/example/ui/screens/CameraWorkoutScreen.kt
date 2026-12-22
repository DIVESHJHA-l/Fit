package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Exercise
import com.example.engine.pose.DetectorSnapshot
import com.example.engine.pose.ExerciseDetectorEngine
import com.example.engine.pose.MediaPipePoseAnalyzer
import com.example.engine.pose.PosePoint
import com.example.engine.run.GpsFilter
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.components.PoseOverlayCanvas
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelLight
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun CameraWorkoutScreen(
    exercise: Exercise,
    onBack: () -> Unit,
    onFinishWorkout: (reps: Int, rejected: Int, durationSec: Int, avgConf: Double, manual: Boolean, note: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    var isFrontCamera by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var restSeconds by remember { mutableIntStateOf(0) }
    var isResting by remember { mutableStateOf(false) }
    var poseError by remember { mutableStateOf<String?>(null) }

    var landmarks by remember { mutableStateOf<List<PosePoint>>(emptyList()) }
    val detector = remember(exercise.detectorKey) { ExerciseDetectorEngine(exercise.detectorKey) }
    var snap by remember { mutableStateOf(DetectorSnapshot()) }

    var showManualDialog by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var manualNote by remember { mutableStateOf("") }

    // Live workout timer
    LaunchedEffect(hasCameraPerm, isResting) {
        while (hasCameraPerm && !isResting) {
            delay(1000L)
            elapsedSec++
        }
    }

    // Rest timer countdown
    LaunchedEffect(isResting) {
        while (isResting && restSeconds > 0) {
            delay(1000L)
            restSeconds--
            if (restSeconds == 0) isResting = false
        }
    }

    if (!hasCameraPerm) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBlack).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            BeastGlassCard {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text("CAMERA ACCESS REQUIRED", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Text(
                    "BEAST MODE uses on-device MediaPipe Pose Landmarker to track ${exercise.name}. Video is processed locally and never uploaded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelLight
                )
                Spacer(Modifier.height(16.dp))
                BeastPrimaryButton(
                    text = "Grant Camera Permission",
                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                    testTag = "camera_permission_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("GO BACK", color = SteelMuted)
                }
            }
        }
        return
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember(exercise.detectorKey) {
        MediaPipePoseAnalyzer(
            context = context,
            isFrontCamera = { isFrontCamera },
            onResult = { pts, ts ->
                landmarks = pts
                snap = detector.processLandmarks(pts, ts)
            },
            onError = { err -> poseError = err }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.close()
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        // Real CameraX PreviewView
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            update = { previewView ->
                val providerFuture = ProcessCameraProvider.getInstance(context)
                providerFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderSafe(providerFuture) ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                            .build()
                            .also { it.setAnalyzer(analysisExecutor, analyzer) }

                        val selector = if (isFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    } catch (e: Exception) {
                        poseError = "Camera binding error: ${e.localizedMessage}"
                    }
                }, ContextCompat.getMainExecutor(context))
            },
            modifier = Modifier.fillMaxSize()
        )

        // Live MediaPipe skeleton overlay
        PoseOverlayCanvas(
            landmarks = landmarks,
            formGood = snap.formGood,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(ObsidianBlack.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(exercise.name.uppercase(), style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text(
                        GpsFilter.formatDuration(elapsedSec.toLong()),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonOrange
                    )
                }
                IconButton(
                    onClick = { isFrontCamera = !isFrontCamera },
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(ObsidianBlack.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = PureWhite)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Confidence & Frame Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = poseError ?: snap.feedback,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (snap.inFrame && snap.formGood) PureWhite else ElectricRed
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { snap.confidence.coerceIn(0f, 1f) },
                        color = if (snap.confidence >= 0.5f) SuccessGreen else ElectricRed,
                        trackColor = SteelMuted.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text("${(snap.confidence * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
            }
        }

        // Bottom Rep HUD & Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
        ) {
            BeastGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (exercise.timeBased) "HOLD SEC" else "VERIFIED REPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonOrange
                        )
                        Text(
                            text = if (exercise.timeBased) "${snap.holdSeconds}" else "${snap.reps}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                            color = PureWhite
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BeastBadgePill("PHASE: ${snap.phase.name}", NeonOrange)
                        if (snap.rejectedReps > 0) {
                            BeastBadgePill("REJECTED: ${snap.rejectedReps}", ElectricRed)
                        }
                        if (snap.manuallyCorrected) {
                            BeastBadgePill("MANUAL EDIT", SteelLight)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { restSeconds = 30; isResting = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("REST", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            manualInput = (if (exercise.timeBased) snap.holdSeconds else snap.reps).toString()
                            showManualDialog = true
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("CORRECT", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                    }
                    BeastPrimaryButton(
                        text = "Finish",
                        onClick = {
                            val finalCount = if (exercise.timeBased) snap.holdSeconds else snap.reps
                            onFinishWorkout(
                                finalCount, snap.rejectedReps, elapsedSec,
                                snap.averageConfidence, snap.manuallyCorrected, manualNote
                            )
                        },
                        testTag = "finish_workout_button",
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }

        // Rest timer overlay
        if (isResting) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBlack.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                BeastGlassCard {
                    Text("RECOVERY REST", style = MaterialTheme.typography.headlineMedium, color = NeonOrange)
                    Spacer(Modifier.height(8.dp))
                    Text("${restSeconds}s", style = MaterialTheme.typography.displayLarge, color = PureWhite)
                    Spacer(Modifier.height(14.dp))
                    BeastPrimaryButton(text = "Skip Rest", onClick = { isResting = false; restSeconds = 0 })
                }
            }
        }

        if (showManualDialog) {
            AlertDialog(
                onDismissRequest = { showManualDialog = false },
                title = { Text("Manual Count Correction") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Corrected sessions are saved with a 'Manually Corrected' badge for ranking integrity.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                        OutlinedTextField(
                            value = manualInput,
                            onValueChange = { manualInput = it.filter(Char::isDigit) },
                            label = { Text("Corrected Count") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = manualNote,
                            onValueChange = { manualNote = it },
                            label = { Text("Reason (optional)") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val n = manualInput.toIntOrNull()
                        if (n != null) snap = detector.applyManualCorrection(n)
                        showManualDialog = false
                    }) { Text("APPLY", color = NeonOrange) }
                },
                dismissButton = {
                    TextButton(onClick = { showManualDialog = false }) { Text("CANCEL") }
                }
            )
        }
    }
}

private fun cameraProviderSafe(future: com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider>): ProcessCameraProvider? =
    try { future.get() } catch (_: Exception) { null }
