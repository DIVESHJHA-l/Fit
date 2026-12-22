package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelLight
import kotlinx.coroutines.launch

private data class OnboardSlide(
    val imageRes: Int,
    val eyebrow: String,
    val title: String,
    val body: String,
)

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val slides = listOf(
        OnboardSlide(
            R.drawable.img_onboarding_ai_1797953407939,
            "AI CAMERA TRACKING",
            "EVERY REP VERIFIED",
            "Real-time MediaPipe pose landmarker tracks 12 exercises, renders live skeletal telemetry, and rejects incomplete reps automatically."
        ),
        OnboardSlide(
            R.drawable.img_run_banner_1797953410409,
            "BEAST RUN GPS",
            "OWN EVERY KILOMETER",
            "Foreground GPS route tracking filters drift and jumps, logs pace and calories, and saves offline runs seamlessly."
        ),
        OnboardSlide(
            R.drawable.img_hero_athlete_1797953408683,
            "GLOBAL DISCIPLINE",
            "RISE TO LEGEND",
            "Earn XP, ignite daily streaks, climb live rankings, unlock badges, and train with your personal AI Fitness Coach."
        ),
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val s = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = s.imageRes),
                    contentDescription = s.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.30f),
                                    ObsidianBlack.copy(alpha = 0.55f),
                                    ObsidianBlack.copy(alpha = 0.96f),
                                    ObsidianBlack
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 120.dp)
                ) {
                    Text(
                        text = s.eyebrow,
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonOrange
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = s.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = PureWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SteelLight
                    )
                }
            }
        }

        // Top skip button
        TextButton(
            onClick = onComplete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .testTag("onboarding_skip_button")
        ) {
            Text("SKIP", color = SteelLight, style = MaterialTheme.typography.labelLarge)
        }

        // Bottom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 18.dp)
            ) {
                repeat(slides.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 28.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (active) NeonOrange else CharcoalBorder)
                    )
                }
            }
            val isLast = pagerState.currentPage == slides.lastIndex
            BeastPrimaryButton(
                text = if (isLast) "Enter Beast Mode" else "Next",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                testTag = "onboarding_next_button",
                onClick = {
                    if (isLast) onComplete()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
