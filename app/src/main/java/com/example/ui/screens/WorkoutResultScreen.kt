package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.run.GpsFilter
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.GoldRank
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.WorkoutResultSummary

@Composable
fun WorkoutResultScreen(
    result: WorkoutResultSummary,
    onDone: () -> Unit,
    onTrainAgain: () -> Unit,
) {
    BackHandler(onBack = onDone)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier.size(84.dp).clip(CircleShape).background(NeonOrange.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldRank, modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("SESSION COMPLETE", style = MaterialTheme.typography.displayMedium, color = PureWhite)
            Text(result.exerciseName.uppercase(), style = MaterialTheme.typography.titleLarge, color = NeonOrange)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (result.isNewPr) BeastBadgePill("NEW PERSONAL RECORD", GoldRank)
                if (result.manuallyCorrected) BeastBadgePill("MANUALLY CORRECTED", SteelMuted)
            }
            Spacer(Modifier.height(24.dp))

            BeastGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("+${result.xpEarned} XP EARNED", style = MaterialTheme.typography.headlineLarge, color = SuccessGreen)
                Text("Synced securely to BEAST MODE ranking", style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
            }
            Spacer(Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile(
                    label = if (result.timeBased) "Held Sec" else "Valid Reps",
                    value = "${result.reps}",
                    accent = NeonOrange,
                    modifier = Modifier.weight(1f)
                )
                BeastMetricTile(
                    label = "Rejected",
                    value = "${result.rejectedReps}",
                    accent = ElectricRed,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile(
                    label = "Duration",
                    value = GpsFilter.formatDuration(result.durationSec.toLong()),
                    accent = PureWhite,
                    modifier = Modifier.weight(1f)
                )
                BeastMetricTile(
                    label = "Confidence",
                    value = "${(result.avgConfidence * 100).toInt()}%",
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BeastPrimaryButton(
                text = "Back to Home",
                onClick = onDone,
                testTag = "result_done_button",
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onTrainAgain,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("TRAIN AGAIN", color = PureWhite, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
