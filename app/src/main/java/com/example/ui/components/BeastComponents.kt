package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BeastAccentGradient
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted

@Composable
fun BeastCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CharcoalBorder,
    backgroundColor: Color = CharcoalCard,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun BeastGlassCard(
    modifier: Modifier = Modifier,
    accentGlow: Color = NeonOrange.copy(alpha = 0.35f),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(CharcoalElevated.copy(alpha = 0.88f), CharcoalCard.copy(alpha = 0.92f))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(accentGlow, CharcoalBorder)),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

@Composable
fun BeastPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = CharcoalElevated,
            contentColor = PureWhite,
            disabledContentColor = SteelMuted
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    if (enabled) BeastAccentGradient
                    else Brush.linearGradient(listOf(CharcoalElevated, CharcoalElevated))
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (enabled) PureWhite else SteelMuted)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
                    color = if (enabled) PureWhite else SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BeastMetricTile(
    label: String,
    value: String,
    accent: Color = NeonOrange,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    BeastCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        borderColor = accent.copy(alpha = 0.28f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BeastBadgePill(
    text: String,
    color: Color = NeonOrange,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun XpProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(CharcoalElevated)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(BeastAccentGradient)
        )
    }
}

@Composable
fun BeastEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    BeastCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(24.dp),
        borderColor = CharcoalBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(NeonOrange.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
        }
    }
}

/**
 * Custom vector GPS Route Map Canvas — works 100% offline with zero Maps API key failures.
 */
@Composable
fun RouteMapCanvas(
    points: List<Pair<Double, Double>>,
    modifier: Modifier = Modifier,
    isLive: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBlack)
            .border(1.dp, CharcoalBorder, RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Subtle dark tactical grid
            val step = 42.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color(0xFF17171E), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0xFF17171E), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            if (points.size >= 2) {
                val minLat = points.minOf { it.first }
                val maxLat = points.maxOf { it.first }
                val minLng = points.minOf { it.second }
                val maxLng = points.maxOf { it.second }
                val latSpan = (maxLat - minLat).coerceAtLeast(0.0005)
                val lngSpan = (maxLng - minLng).coerceAtLeast(0.0005)
                val pad = 34.dp.toPx()
                val drawW = (size.width - pad * 2).coerceAtLeast(10f)
                val drawH = (size.height - pad * 2).coerceAtLeast(10f)

                fun project(pt: Pair<Double, Double>): Offset {
                    val nx = ((pt.second - minLng) / lngSpan).toFloat()
                    val ny = 1f - ((pt.first - minLat) / latSpan).toFloat()
                    return Offset(pad + nx * drawW, pad + ny * drawH)
                }

                val path = Path().apply {
                    val first = project(points.first())
                    moveTo(first.x, first.y)
                    points.drop(1).forEach {
                        val p = project(it)
                        lineTo(p.x, p.y)
                    }
                }
                // Glow halo
                drawPath(
                    path = path,
                    color = NeonOrange.copy(alpha = 0.30f),
                    style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Sharp route stroke
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(NeonOrange, ElectricRed)),
                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Start marker (green)
                val start = project(points.first())
                drawCircle(Color(0xFF00E676), radius = 10f, center = start)
                drawCircle(ObsidianBlack, radius = 4f, center = start)
                // End / live marker
                val end = project(points.last())
                if (isLive) {
                    drawCircle(NeonOrange.copy(alpha = 0.32f), radius = 24f, center = end)
                }
                drawCircle(ElectricRed, radius = 11f, center = end)
                drawCircle(PureWhite, radius = 4.5f, center = end)
            }
        }
        if (points.size < 2) {
            Text(
                text = if (isLive) "ACQUIRING REAL GPS ROUTE POINTS..." else "NO GPS ROUTE RECORDED",
                style = MaterialTheme.typography.labelMedium,
                color = SteelMuted,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

val beastBottomTabs = listOf(
    BottomTabItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomTabItem("workout", "Workout", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workout"),
    BottomTabItem("run", "Run", Icons.AutoMirrored.Filled.DirectionsRun, Icons.AutoMirrored.Filled.DirectionsRun, "nav_run"),
    BottomTabItem("ranking", "Ranking", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_ranking"),
    BottomTabItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
)

@Composable
fun BeastBottomBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
) {
    Surface(
        color = DeepCharcoal.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, CharcoalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            beastBottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) NeonOrange.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelectRoute(tab.route) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) NeonOrange else SteelMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 9.sp
                            ),
                            color = if (selected) NeonOrange else SteelMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
