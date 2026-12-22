package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.service.BeastMusicService
import com.example.service.MusicController
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.BeastViewModel
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MusicPlayerScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val musicState by MusicController.state.collectAsStateWithLifecycle()
    val track = musicState.currentTrack

    val inf = rememberInfiniteTransition(label = "wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )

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
            Text("BEAST AUDIO PLAYER", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BeastGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_music_cover_1797953410628),
                        contentDescription = "Album art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(track?.title ?: "Select a Track", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Text("${track?.artist ?: "BEAST AUDIO"} • ${track?.playlist ?: "Mix"}", style = MaterialTheme.typography.bodyMedium, color = NeonOrange)
                    Spacer(Modifier.height(12.dp))

                    // Animated equalizer waveform
                    Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                        val bars = 28
                        val gap = 6.dp.toPx()
                        val w = (size.width - gap * (bars - 1)) / bars
                        for (i in 0 until bars) {
                            val amp = if (musicState.playing) abs(sin(phase + i * 0.45f)) else 0.16f
                            val h = (amp * size.height).coerceAtLeast(6f)
                            drawRoundRect(
                                color = if (i % 2 == 0) NeonOrange else ElectricRed,
                                topLeft = Offset(i * (w + gap), (size.height - h) / 2f),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { BeastMusicService.sendCommand(context, BeastMusicService.ACTION_PREV) }) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = PureWhite, modifier = Modifier.size(34.dp))
                        }
                        Box(
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(NeonOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = {
                                    BeastMusicService.sendCommand(
                                        context,
                                        if (musicState.playing) BeastMusicService.ACTION_PAUSE else BeastMusicService.ACTION_PLAY
                                    )
                                }
                            ) {
                                Icon(
                                    if (musicState.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (musicState.playing) "Pause" else "Play",
                                    tint = PureWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        IconButton(onClick = { BeastMusicService.sendCommand(context, BeastMusicService.ACTION_NEXT) }) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = PureWhite, modifier = Modifier.size(34.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SteelMuted, modifier = Modifier.size(20.dp))
                        Slider(
                            value = musicState.volume,
                            onValueChange = { v ->
                                BeastMusicService.sendCommand(context, BeastMusicService.ACTION_VOLUME, v)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = NeonOrange,
                                activeTrackColor = NeonOrange,
                                inactiveTrackColor = CharcoalElevated
                            ),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                    }
                    Text(musicState.statusNote, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                }
            }

            item { Text("AUTHORIZED PLAYLIST", style = MaterialTheme.typography.titleLarge, color = PureWhite) }
            itemsIndexed(musicState.tracks, key = { idx, t -> t.id.ifBlank { "t_$idx" } }) { idx, tr ->
                val isCurrent = idx == musicState.currentIndex
                BeastCard(
                    borderColor = if (isCurrent) NeonOrange else CharcoalElevated,
                    onClick = {
                        MusicController.update { it.copy(currentIndex = idx) }
                        BeastMusicService.sendCommand(context, BeastMusicService.ACTION_PLAY)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = if (isCurrent) NeonOrange else SteelMuted)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${tr.artist} • ${tr.playlist}", style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                        }
                        BeastBadgePill("${tr.bpm} BPM", if (isCurrent) NeonOrange else SteelMuted)
                    }
                }
            }
        }
    }
}
