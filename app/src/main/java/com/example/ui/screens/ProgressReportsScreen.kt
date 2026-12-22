package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ProgressPhoto
import com.example.data.model.RunningSession
import com.example.data.model.UiState
import com.example.data.model.WorkoutSession
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastEmptyState
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ProgressReportsScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val runsState by viewModel.runsState.collectAsStateWithLifecycle()
    val photosState by viewModel.progressPhotosState.collectAsStateWithLifecycle()

    val workouts = (workoutsState as? UiState.Success)?.data ?: emptyList<WorkoutSession>()
    val runs = (runsState as? UiState.Success)?.data ?: emptyList<RunningSession>()
    val photos = (photosState as? UiState.Success)?.data ?: emptyList<ProgressPhoto>()

    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingPhotoUri by remember { mutableStateOf<String?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var compareSplit by remember { mutableFloatStateOf(0.5f) }

    // Zero-permission Android Photo Picker (Google Play compliant — no READ_MEDIA_IMAGES)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToPrivateStorage(context, uri)
            if (savedPath != null) {
                pendingPhotoUri = savedPath
                noteDraft = ""
            } else {
                viewModel.showMessage("Could not import selected photo.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("PROGRESS & JOURNAL", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = PureWhite)
                Text("Performance analytics & private transformation photos", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
            }
        }

        // Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Analytics", "Private Photos (${photos.size})").forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) NeonOrange.copy(alpha = 0.2f) else CharcoalCard,
                    border = BorderStroke(1.dp, if (selected) NeonOrange else CharcoalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { selectedTab = idx }
                        .testTag("reports_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) NeonOrange else SteelMuted
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (selectedTab == 0) {
            ReportsAnalyticsTab(workouts = workouts, runs = runs)
        } else {
            PrivatePhotoJournalTab(
                photos = photos,
                compareSplit = compareSplit,
                onCompareSplitChange = { compareSplit = it },
                onAddPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDeletePhoto = { photo ->
                    runCatching {
                        val file = File(photo.localUri)
                        if (file.exists()) file.delete()
                    }
                    viewModel.deleteProgressPhoto(photo.id)
                }
            )
        }
    }

    if (pendingPhotoUri != null) {
        val path = pendingPhotoUri!!
        AlertDialog(
            onDismissRequest = {
                runCatching { File(path).delete() }
                pendingPhotoUri = null
            },
            containerColor = CharcoalElevated,
            title = { Text("Save Private Check-in", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Selected progress photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(300) },
                        label = { Text("Optional private note (weight, mood, PR)") },
                        modifier = Modifier.fillMaxWidth().testTag("photo_note_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stored privately on this device. Never shared publicly.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val now = Date()
                        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(now)
                        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(now)
                        viewModel.addProgressPhoto(path, monthKey, dateLabel, noteDraft.trim())
                        pendingPhotoUri = null
                    },
                    modifier = Modifier.testTag("save_photo_button")
                ) { Text("SAVE PRIVATELY", color = NeonOrange) }
            },
            dismissButton = {
                TextButton(onClick = {
                    runCatching { File(path).delete() }
                    pendingPhotoUri = null
                }) { Text("CANCEL", color = SteelMuted) }
            }
        )
    }
}

@Composable
private fun ReportsAnalyticsTab(
    workouts: List<WorkoutSession>,
    runs: List<RunningSession>,
) {
    val totalReps = workouts.sumOf { it.reps }
    val totalWorkoutXp = workouts.sumOf { it.xpEarned }
    val totalRunKm = runs.sumOf { it.distanceMeters } / 1000.0
    val totalCal = workouts.sumOf { it.calories } + runs.sumOf { it.calories }
    val byExercise = workouts.groupBy { it.exerciseName }
        .mapValues { (_, list) -> list.sumOf { it.reps } }
        .entries.sortedByDescending { it.value }.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Total Reps", "$totalReps", NeonOrange, modifier = Modifier.weight(1f))
                BeastMetricTile("Run Dist", "%.2f km".format(totalRunKm), ElectricRed, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Strength XP", "$totalWorkoutXp", SuccessGreen, modifier = Modifier.weight(1f))
                BeastMetricTile("Est. kcal", "%.0f".format(totalCal), Color(0xFFFFD600), modifier = Modifier.weight(1f))
            }
        }

        item {
            BeastCard {
                Text("RECENT WORKOUT XP TREND", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(12.dp))
                val points = workouts.take(10).reversed().map { it.xpEarned.toFloat() }
                if (points.isEmpty()) {
                    Text("Complete AI workouts to populate your XP chart.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                } else {
                    BeastBarChart(values = points, barColorStart = NeonOrange, barColorEnd = ElectricRed)
                }
            }
        }

        item {
            BeastCard {
                Text("RECENT RUNNING DISTANCE (KM)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(12.dp))
                val runValues = runs.take(10).reversed().map { (it.distanceMeters / 1000.0).toFloat() }
                if (runValues.isEmpty()) {
                    Text("Track runs on Beast Run to plot your endurance progress.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                } else {
                    BeastBarChart(values = runValues, barColorStart = SuccessGreen, barColorEnd = NeonOrange)
                }
            }
        }

        item {
            BeastCard {
                Text("VOLUME BY EXERCISE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(10.dp))
                if (byExercise.isEmpty()) {
                    Text("No exercise breakdown yet.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                } else {
                    val maxReps = byExercise.maxOf { it.value }.coerceAtLeast(1L)
                    byExercise.forEach { (name, reps) ->
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Text("$reps reps", style = MaterialTheme.typography.labelMedium, color = NeonOrange)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(CharcoalElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((reps.toFloat() / maxReps.toFloat()).coerceIn(0.05f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(NeonOrange, ElectricRed)))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeastBarChart(
    values: List<Float>,
    barColorStart: Color,
    barColorEnd: Color,
) {
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        val count = values.size
        val gap = 10.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
        // Baseline
        drawLine(
            color = CharcoalBorder,
            start = Offset(0f, size.height - 2f),
            end = Offset(size.width, size.height - 2f),
            strokeWidth = 2f
        )
        values.forEachIndexed { i, v ->
            val h = ((v / maxVal) * (size.height - 16.dp.toPx())).coerceAtLeast(6.dp.toPx())
            val left = i * (barWidth + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(barColorStart, barColorEnd)),
                topLeft = Offset(left, size.height - h - 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}

@Composable
private fun PrivatePhotoJournalTab(
    photos: List<ProgressPhoto>,
    compareSplit: Float,
    onCompareSplitChange: (Float) -> Unit,
    onAddPhoto: () -> Unit,
    onDeletePhoto: (ProgressPhoto) -> Unit,
) {
    val grouped = remember(photos) { photos.groupBy { it.monthKey } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BeastCard(borderColor = SuccessGreen.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PRIVATE VAULT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("Photos stay strictly local in app storage. Zero public sharing.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                BeastPrimaryButton(
                    text = "Add Progress Photo",
                    icon = Icons.Filled.AddAPhoto,
                    onClick = onAddPhoto,
                    testTag = "add_progress_photo_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (photos.size >= 2) {
            val oldest = photos.last()
            val newest = photos.first()
            item {
                BeastCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Compare, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("BEFORE / AFTER COMPARISON", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, CharcoalBorder, RoundedCornerShape(14.dp))
                    ) {
                        // After (full background)
                        AsyncImage(
                            model = File(newest.localUri),
                            contentDescription = "Latest progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Before (clipped horizontally)
                        AsyncImage(
                            model = File(oldest.localUri),
                            contentDescription = "Earliest progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    clipRect(right = size.width * compareSplit) {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawLine(
                                        color = NeonOrange,
                                        start = Offset(size.width * compareSplit, 0f),
                                        end = Offset(size.width * compareSplit, size.height),
                                        strokeWidth = 4f
                                    )
                                }
                        )
                        BeastBadgePill(
                            text = "BEFORE: ${oldest.dateLabel}",
                            color = SteelMuted,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        )
                        BeastBadgePill(
                            text = "NOW: ${newest.dateLabel}",
                            color = NeonOrange,
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        )
                    }
                    Slider(
                        value = compareSplit,
                        onValueChange = onCompareSplitChange,
                        colors = SliderDefaults.colors(thumbColor = NeonOrange, activeTrackColor = NeonOrange),
                        modifier = Modifier.testTag("before_after_slider")
                    )
                }
            }
        }

        if (photos.isEmpty()) {
            item {
                BeastEmptyState(
                    icon = Icons.Filled.PhotoLibrary,
                    title = "No Check-in Photos Yet",
                    subtitle = "Add your Day 1 photo with the system Photo Picker to track your transformation privately."
                )
            }
        } else {
            grouped.forEach { (month, list) ->
                item {
                    Text(
                        text = "MONTH • $month",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonOrange,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(list, key = { it.id }) { photo ->
                    BeastCard(contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = File(photo.localUri),
                                contentDescription = "Progress photo ${photo.dateLabel}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CharcoalElevated)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(photo.dateLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                Text(
                                    text = photo.note.ifBlank { "Private check-in" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SteelMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeletePhoto(photo) },
                                modifier = Modifier.testTag("delete_photo_${photo.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete photo", tint = ElectricRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyImageToPrivateStorage(context: Context, uri: Uri): String? = try {
    val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
    val dest = File(dir, "pp_${UUID.randomUUID().toString().take(12)}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    }
    if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
} catch (_: Exception) {
    null
}
