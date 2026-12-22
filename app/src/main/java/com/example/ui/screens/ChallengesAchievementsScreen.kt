package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DefaultCatalog
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.GoldRank
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun ChallengesAchievementsScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val challengesUi by viewModel.challengesState.collectAsStateWithLifecycle()
    val achUi by viewModel.achievementsState.collectAsStateWithLifecycle()
    val workoutsUi by viewModel.workoutsState.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()

    val challenges = (challengesUi as? UiState.Success)?.data ?: DefaultCatalog.defaultChallenges
    val unlockedKeys = (achUi as? UiState.Success)?.data?.map { it.badgeKey }?.toSet().orEmpty()
    val profile = (profileUi as? UiState.Success)?.data ?: UserProfile()
    val totalReps = (workoutsUi as? UiState.Success)?.data?.sumOf { it.reps } ?: 0L

    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack).windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Text("CHALLENGES & BADGES", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("ACTIVE MISSIONS", style = MaterialTheme.typography.titleLarge, color = NeonOrange) }
            items(challenges, key = { it.id.ifBlank { it.title } }) { ch ->
                val cur = when (ch.metric) {
                    "reps" -> totalReps.toFloat()
                    "distance_m" -> profile.totalRunDistanceM.toFloat()
                    else -> profile.weeklyWorkouts.toFloat()
                }
                val frac = (cur / ch.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                BeastCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(ch.type.uppercase(), style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        }
                        BeastBadgePill("+${ch.xpReward} XP", if (frac >= 1f) SuccessGreen else NeonOrange)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(ch.description, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    Spacer(Modifier.height(10.dp))
                    XpProgressBar(frac, height = 8.dp)
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text("ACHIEVEMENTS (${unlockedKeys.size}/${DefaultCatalog.achievementDefinitions.size})", style = MaterialTheme.typography.titleLarge, color = GoldRank)
            }
            items(DefaultCatalog.achievementDefinitions, key = { it.key }) { def ->
                val unlocked = def.key in unlockedKeys
                BeastCard(
                    borderColor = if (unlocked) GoldRank.copy(alpha = 0.6f) else ObsidianBlack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background((if (unlocked) GoldRank else SteelMuted).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = if (unlocked) GoldRank else SteelMuted)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) PureWhite else SteelMuted)
                            Text(def.description, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                        }
                        BeastBadgePill(if (unlocked) "UNLOCKED" else "+${def.xpBonus} XP", if (unlocked) SuccessGreen else SteelMuted)
                    }
                }
            }
        }
    }
}
