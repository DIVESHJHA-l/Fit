package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.BeastViewModel
import com.example.ui.viewmodel.CoachMessage
import com.example.ui.viewmodel.CoachUiState

private val quickPrompts = listOf(
    "Analyze my training stats",
    "Fix my push-up form",
    "20-min bodyweight HIIT",
    "Improve my 5K pace",
    "Recovery & sleep checklist",
)

@Composable
fun AiCoachScreen(
    beastViewModel: BeastViewModel,
    onBack: () -> Unit,
    coachViewModel: AiCoachViewModel = viewModel(),
) {
    BackHandler(onBack = onBack)

    val messages by coachViewModel.messages.collectAsStateWithLifecycle()
    val uiState by coachViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by beastViewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()

    val statsContext = remember(profile) {
        "Level=${profile.level}, TotalXP=${profile.totalXp}, StreakDays=${profile.streakDays}, " +
            "TotalWorkouts=${profile.totalWorkouts}, TotalRuns=${profile.totalRuns}, " +
            "TotalRunDistanceKm=${"%.2f".format(profile.totalRunDistanceM / 1000.0)}"
    }

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("coach_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(NeonOrange.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("AI FITNESS COACH", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = PureWhite)
                Text("Powered by your live XP, workouts & runs", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                CoachBubble(msg)
            }
            if (uiState is CoachUiState.Error) {
                item {
                    val errMsg = (uiState as CoachUiState.Error).message
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ElectricRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ElectricRed)
                            Spacer(Modifier.width(8.dp))
                            Text(errMsg, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                        }
                    }
                }
            }
        }

        // Quick prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CharcoalCard,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(enabled = uiState !is CoachUiState.Loading) {
                            coachViewModel.askCoach(prompt, statsContext)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(prompt, style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                }
            }
        }

        // Disclaimer + Composer
        Text(
            text = "General fitness coaching only — not medical advice.",
            style = MaterialTheme.typography.labelSmall,
            color = SteelMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask your coach anything...", color = SteelMuted) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonOrange,
                    unfocusedBorderColor = CharcoalBorder,
                    focusedContainerColor = CharcoalCard,
                    unfocusedContainerColor = CharcoalCard,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("coach_input_field")
            )
            Spacer(Modifier.width(8.dp))
            val isLoading = uiState is CoachUiState.Loading
            Surface(
                shape = CircleShape,
                color = if (input.isNotBlank() && !isLoading) NeonOrange else CharcoalElevated,
                modifier = Modifier
                    .size(50.dp)
                    .clickable(enabled = input.isNotBlank() && !isLoading) {
                        coachViewModel.askCoach(input, statsContext)
                        input = ""
                    }
                    .testTag("coach_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonOrange, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send prompt",
                            tint = if (input.isNotBlank()) PureWhite else SteelMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachBubble(message: CoachMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 18.dp
            ),
            color = if (message.fromUser) NeonOrange.copy(alpha = 0.22f) else CharcoalCard,
            border = BorderStroke(1.dp, if (message.fromUser) NeonOrange.copy(alpha = 0.55f) else CharcoalBorder),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text.ifBlank { if (message.isStreaming) "Thinking..." else "" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
                if (message.isStreaming) {
                    Spacer(Modifier.height(4.dp))
                    Text("Streaming...", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                }
            }
        }
    }
}
