package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LeaderboardEntry
import com.example.data.model.UiState
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastEmptyState
import com.example.ui.theme.BronzeRank
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.GoldRank
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverRank
import com.example.ui.theme.SteelLight
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun LeaderboardScreen(
    viewModel: BeastViewModel,
    onOpenChallenges: () -> Unit,
) {
    val lbUi by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val entries = (lbUi as? UiState.Success)?.data.orEmpty()

    val tabs = listOf("All-Time", "Daily", "Weekly", "Monthly", "Running", "Strength")
    var selectedTab by remember { mutableStateOf("All-Time") }

    val sorted = remember(entries, selectedTab) {
        when (selectedTab) {
            "Daily" -> entries.sortedByDescending { it.dailyXp }
            "Weekly" -> entries.sortedByDescending { it.weeklyXp }
            "Monthly" -> entries.sortedByDescending { it.monthlyXp }
            "Running" -> entries.sortedByDescending { it.totalRunDistanceM }
            "Strength" -> entries.sortedByDescending { it.totalWorkouts }
            else -> entries.sortedByDescending { it.totalXp }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GLOBAL ARENA", style = MaterialTheme.typography.labelSmall, color = GoldRank)
                    Text("LEADERBOARD", style = MaterialTheme.typography.displayMedium, color = PureWhite)
                }
                BeastBadgePill("MISSIONS", NeonOrange, modifier = Modifier.clip(RoundedCornerShape(8.dp)))
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.uppercase(), style = MaterialTheme.typography.labelSmall) },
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

        // Top-3 Podium
        if (sorted.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    PodiumColumn(sorted.getOrNull(1), 2, SilverRank, 118.dp, selectedTab, Modifier.weight(1f))
                    PodiumColumn(sorted.getOrNull(0), 1, GoldRank, 148.dp, selectedTab, Modifier.weight(1.1f))
                    PodiumColumn(sorted.getOrNull(2), 3, BronzeRank, 102.dp, selectedTab, Modifier.weight(1f))
                }
            }
        } else {
            item {
                BeastEmptyState(
                    icon = Icons.Filled.EmojiEvents,
                    title = "No Public Rankings Yet",
                    subtitle = "Complete a workout or run with Public Profile enabled to claim #1."
                )
            }
        }

        // Full rankings list
        itemsIndexed(sorted, key = { idx, e -> e.userId.ifBlank { "row_$idx" } }) { idx, entry ->
            val isMe = entry.userId == viewModel.currentUserId
            val metricLabel = when (selectedTab) {
                "Daily" -> "${entry.dailyXp} XP"
                "Weekly" -> "${entry.weeklyXp} XP"
                "Monthly" -> "${entry.monthlyXp} XP"
                "Running" -> "%.2f km".format(entry.totalRunDistanceM / 1000.0)
                "Strength" -> "${entry.totalWorkouts} WKs"
                else -> "${entry.totalXp} XP"
            }
            BeastCard(
                borderColor = if (isMe) NeonOrange else CharcoalCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "#${idx + 1}",
                        style = MaterialTheme.typography.titleLarge,
                        color = when (idx) {
                            0 -> GoldRank; 1 -> SilverRank; 2 -> BronzeRank; else -> SteelMuted
                        },
                        modifier = Modifier.width(38.dp)
                    )
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(NeonOrange.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            entry.username.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonOrange
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isMe) "${entry.username} (YOU)" else entry.username,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(entry.level.uppercase(), style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                    }
                    Text(metricLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (selectedTab == "Running") ElectricRed else NeonOrange)
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: LeaderboardEntry?,
    rank: Int,
    medalColor: Color,
    barHeight: androidx.compose.ui.unit.Dp,
    tab: String,
    modifier: Modifier = Modifier,
) {
    val stat = if (entry == null) "--" else when (tab) {
        "Daily" -> "${entry.dailyXp}"
        "Weekly" -> "${entry.weeklyXp}"
        "Monthly" -> "${entry.monthlyXp}"
        "Running" -> "%.1fkm".format(entry.totalRunDistanceM / 1000.0)
        "Strength" -> "${entry.totalWorkouts}"
        else -> "${entry.totalXp}"
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = medalColor, modifier = Modifier.size(if (rank == 1) 30.dp else 24.dp))
        Text(
            text = entry?.username ?: "---",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(medalColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("#$rank", style = MaterialTheme.typography.displayMedium, color = medalColor)
                Text(stat, style = MaterialTheme.typography.labelMedium, color = PureWhite)
            }
        }
    }
}
