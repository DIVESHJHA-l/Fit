package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DefaultCatalog
import com.example.data.model.Exercise
import com.example.data.model.UiState
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelLight
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun WorkoutHubScreen(
    viewModel: BeastViewModel,
    onStartExercise: (Exercise) -> Unit,
) {
    val exercisesUi by viewModel.exercisesState.collectAsStateWithLifecycle()
    val exercises = ((exercisesUi as? UiState.Success)?.data ?: DefaultCatalog.defaultExercises)
        .filter { it.active }

    val categories = listOf("All", "Upper Body", "Lower Body", "Core", "Cardio", "Full Body")
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = if (selectedCategory == "All") exercises
    else exercises.filter { it.category.equals(selectedCategory, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AI WORKOUT ENGINE", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
            Text("SELECT EXERCISE", style = MaterialTheme.typography.displayMedium, color = PureWhite)
        }

        item {
            BeastGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(NeonOrange.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = NeonOrange)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("MediaPipe Pose Landmarker Ready", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            "12 verified exercises with live skeleton overlay, rep validation, and incomplete-rep rejection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelLight
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.uppercase(), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonOrange,
                            selectedLabelColor = PureWhite,
                            containerColor = CharcoalCard,
                            labelColor = SteelLight
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id.ifBlank { it.detectorKey } }) { ex ->
            BeastCard(
                onClick = { onStartExercise(ex) },
                borderColor = if (ex.aiSupported) NeonOrange.copy(alpha = 0.35f) else CharcoalCard,
                modifier = Modifier.fillMaxWidth().testTag("exercise_card_${ex.detectorKey}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name.uppercase(), style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Spacer(Modifier.height(4.dp))
                        Text(ex.targetMuscles, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    }
                    Icon(
                        if (ex.timeBased) Icons.Filled.Timer else Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = NeonOrange
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(ex.instructions, style = MaterialTheme.typography.bodyMedium, color = SteelLight, maxLines = 2)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (ex.aiSupported) BeastBadgePill("AI Tracked", SuccessGreen)
                    else BeastBadgePill("Manual", SteelMuted)
                    BeastBadgePill(ex.difficulty, InfoCyan)
                    BeastBadgePill("+${ex.xpPerRep} XP/${if (ex.timeBased) "s" else "rep"}", NeonOrange)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tip: ${ex.cameraPositionTip}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted
                )
            }
        }
    }
}
