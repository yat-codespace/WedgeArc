package com.kookyphantom.wedgearc.ui.stats

import com.kookyphantom.wedgearc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.data.local.FocusSessionEntity
import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StatsScreenContent(
        uiState = uiState,
        modifier = modifier,
    )
}

@Composable
fun StatsScreenContent(
    uiState: StatsUiState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.stats_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryMetricCard(
                    label = stringResource(R.string.stats_total_focus),
                    value = "${uiState.totalFocusMinutes}",
                    unit = stringResource(R.string.stats_minutes),
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f),
                )
                SummaryMetricCard(
                    label = stringResource(R.string.stats_sessions),
                    value = "${uiState.sessionsCompleted}",
                    unit = stringResource(R.string.stats_completed),
                    icon = Icons.Rounded.CheckCircleOutline,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            WeeklyFocusChartCard(days = uiState.last7Days)
        }

        item {
            Text(
                text = stringResource(R.string.stats_recent),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (uiState.recentSessions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = stringResource(R.string.stats_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(
                items = uiState.recentSessions,
                key = { it.id },
            ) { session ->
                RecentSessionRow(session = session)
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = unit,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeeklyFocusChartCard(
    days: List<DailyFocusMinutes>,
) {
    val weekTotal = days.sumOf { it.minutes }
    val maxMinutes = (days.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val barColorPast = MaterialTheme.colorScheme.secondary
    val barColorToday = MaterialTheme.colorScheme.primary
    val guideLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.stats_last_7_days),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.stats_min_short, weekTotal),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Minute labels above bars
            Row(
                modifier = Modifier.fillMaxWidth(),
            ) {
                days.forEach { day ->
                    if (day.minutes > 0) {
                        Text(
                            text = "${day.minutes}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (day.isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .semantics {
                        contentDescription = "Seven-day focus bar chart totaling $weekTotal minutes"
                    },
            ) {
                val count = days.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.44f).coerceAtMost(28.dp.toPx())
                val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                val chartHeight = size.height

                // Midpoint & baseline subtle guides
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                drawLine(
                    color = guideLineColor,
                    start = Offset(0f, chartHeight * 0.5f),
                    end = Offset(size.width, chartHeight * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = guideLineColor,
                    start = Offset(0f, chartHeight - 1.dp.toPx()),
                    end = Offset(size.width, chartHeight - 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )

                days.forEachIndexed { index, day ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f

                    // Calm full-height background pill track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = cornerRadius,
                    )

                    if (day.minutes > 0) {
                        val fraction = (day.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                        val barHeight = (chartHeight * fraction).coerceAtLeast(10.dp.toPx())
                        drawRoundRect(
                            color = if (day.isToday) barColorToday else barColorPast,
                            topLeft = Offset(left, chartHeight - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = cornerRadius,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
            ) {
                days.forEach { day ->
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (day.isToday) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (day.isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: FocusSessionEntity,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = session.taskName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatSessionTimestamp(LocalContext.current, session.completedAtMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "${session.durationMinutes}m",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

private fun formatSessionTimestamp(context: android.content.Context, epochMillis: Long): String {
    val zoneId = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
    val date = dateTime.toLocalDate()
    val today = LocalDate.now(zoneId)
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    return when (date) {
        today -> context.getString(R.string.stats_today, dateTime.format(timeFormatter))
        today.minusDays(1) -> context.getString(R.string.stats_yesterday, dateTime.format(timeFormatter))
        else -> dateTime.format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.getDefault()))
    }
}

@Preview(name = "Stats Light", showBackground = true)
@Composable
private fun StatsScreenPreview() {
    val now = System.currentTimeMillis()
    val sampleState = StatsUiState(
        totalFocusMinutes = 185,
        sessionsCompleted = 9,
        last7Days = listOf(
            DailyFocusMinutes("Sun", 15),
            DailyFocusMinutes("Mon", 45),
            DailyFocusMinutes("Tue", 0),
            DailyFocusMinutes("Wed", 30),
            DailyFocusMinutes("Thu", 25),
            DailyFocusMinutes("Fri", 20),
            DailyFocusMinutes("Today", 50, isToday = true),
        ),
        recentSessions = listOf(
            FocusSessionEntity(1L, "Deep Focus", 25, now - 1_800_000L, true),
            FocusSessionEntity(2L, "Brain Dump", 5, now - 3_600_000L, true),
            FocusSessionEntity(3L, "Quick Win", 15, now - 86_400_000L, true),
        ),
    )

    WedgeArcTheme {
        Scaffold { innerPadding ->
            StatsScreenContent(
                uiState = sampleState,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(
    name = "Stats Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
private fun StatsScreenDarkPreview() {
    StatsScreenPreview()
}
