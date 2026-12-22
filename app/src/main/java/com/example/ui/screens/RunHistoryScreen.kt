package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.engine.run.GpsFilter
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastEmptyState
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.RouteMapCanvas
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.GoldRank
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun RunHistoryScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val runsUi by viewModel.runsState.collectAsStateWithLifecycle()
    val runs = (runsUi as? UiState.Success)?.data.orEmpty()

    val totalKm = runs.sumOf { it.distanceMeters } / 1000.0
    val longestKm = (runs.maxOfOrNull { it.distanceMeters } ?: 0.0) / 1000.0
    val bestPace = runs.filter { it.avgPaceSecPerKm > 0 }.minOfOrNull { it.avgPaceSecPerKm } ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Spacer(Modifier.width(4.dp))
            Text("RUNNING HISTORY", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BeastMetricTile("Total Dist", "%.1f km".format(totalKm), NeonOrange, Modifier.weight(1f))
                    BeastMetricTile("Longest PR", "%.2f km".format(longestKm), GoldRank, Modifier.weight(1f))
                    BeastMetricTile("Best Pace", GpsFilter.formatPace(bestPace), SuccessGreen, Modifier.weight(1f))
                }
            }

            if (runs.isEmpty()) {
                item {
                    BeastEmptyState(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        title = "No Runs Yet",
                        subtitle = "Complete your first GPS Beast Run to build your route log and unlock badges."
                    )
                }
            } else {
                items(runs, key = { it.id.ifBlank { it.createdAt?.toString() ?: it.hashCode().toString() } }) { run ->
                    BeastCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("%.2f km".format(run.distanceMeters / 1000.0), style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                            BeastBadgePill("+${run.xpEarned} XP", SuccessGreen)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Time ${GpsFilter.formatDuration(run.durationSec)}", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                            Text("Pace ${GpsFilter.formatPace(run.avgPaceSecPerKm)}/km", style = MaterialTheme.typography.labelSmall, color = ElectricRed)
                            Text("${run.calories.toInt()} kcal", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        }
                        val decoded = GpsFilter.decodeRoute(run.routeEncoded)
                        if (decoded.size >= 2) {
                            Spacer(Modifier.height(10.dp))
                            RouteMapCanvas(points = decoded, modifier = Modifier.fillMaxWidth().height(120.dp))
                        }
                    }
                }
            }
        }
    }
}
