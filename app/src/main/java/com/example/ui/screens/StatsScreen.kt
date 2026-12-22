package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SessionSource
import com.example.data.StudyCatalog
import com.example.data.StudySession
import com.example.data.UiState
import com.example.ui.components.WeeklyProgressCard
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import com.example.viewmodel.MonthlySummary
import com.example.viewmodel.StreakStats
import com.example.viewmodel.WeeklySummary

@Composable
fun StatsScreen(
    selectedMonthKey: String,
    dailyTargetMinutes: Int,
    weeklySummary: WeeklySummary,
    monthlySummary: MonthlySummary,
    streakStats: StreakStats,
    monthSessionsState: UiState<List<StudySession>>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDeleteSession: (StudySession) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDay by remember(selectedMonthKey) { mutableStateOf<Int?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "মাসিক পরিসংখ্যান",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "পড়ার নিয়মিততা, সময় ও বিষয়ভিত্তিক বিশ্লেষণ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Month Selector Bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("stats_prev_month_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের মাস")
                        }
                        Text(
                            text = DateUtils.formatMonthTitleBn(selectedMonthKey),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("stats_next_month_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের মাস")
                        }
                    }
                }
            }

            // 2x2 Summary KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiCard(
                            icon = Icons.Rounded.Schedule,
                            accent = MaterialTheme.colorScheme.primary,
                            label = "মোট পড়াশোনা",
                            value = DateUtils.formatDurationCompactBn(monthlySummary.totalMinutes),
                            subtext = "সর্বোচ্চ একদিনে ${DateUtils.formatDurationCompactBn(monthlySummary.bestDayMinutes)}",
                            modifier = Modifier.weight(1f),
                        )
                        KpiCard(
                            icon = Icons.Rounded.TrendingUp,
                            accent = MaterialTheme.colorScheme.secondary,
                            label = "নিয়মিততার হার",
                            value = "${DateUtils.toBengaliDigits(monthlySummary.consistencyPercent)}%",
                            subtext = "${DateUtils.toBengaliDigits(monthlySummary.activeDays)} দিন সক্রিয়",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KpiCard(
                            icon = Icons.Rounded.WorkspacePremium,
                            accent = MaterialTheme.colorScheme.tertiary,
                            label = "লক্ষ্য পূরণ",
                            value = "${DateUtils.toBengaliDigits(monthlySummary.goalMetDays)} দিন",
                            subtext = "দৈনিক লক্ষ্য ${DateUtils.formatDurationCompactBn(dailyTargetMinutes)}",
                            modifier = Modifier.weight(1f),
                        )
                        KpiCard(
                            icon = Icons.Rounded.CheckCircle,
                            accent = MaterialTheme.colorScheme.primary,
                            label = "দৈনিক গড়",
                            value = DateUtils.formatDurationCompactBn(monthlySummary.averageDailyMinutes),
                            subtext = "টানা ${DateUtils.toBengaliDigits(streakStats.currentStreakDays)} দিনের ধারা",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Weekly Target Hours Progress Card
            item {
                WeeklyProgressCard(summary = weeklySummary)
            }

            // Monthly Calendar Heatmap
            item {
                MonthlyHeatmapCard(
                    monthKey = selectedMonthKey,
                    dailyTargetMinutes = dailyTargetMinutes,
                    summary = monthlySummary,
                    selectedDay = selectedDay,
                    onSelectDay = { day ->
                        selectedDay = if (selectedDay == day) null else day
                    },
                )
            }

            // Daily Bar Chart
            item {
                DailyBarChartCard(
                    monthKey = selectedMonthKey,
                    dailyTargetMinutes = dailyTargetMinutes,
                    summary = monthlySummary,
                )
            }

            // Subject Breakdown
            item {
                SubjectBreakdownCard(summary = monthlySummary)
            }

            // Recent Study Sessions Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "এই মাসের পড়ার সেশন",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            when (monthSessionsState) {
                is UiState.Loading -> {
                    item {
                        EmptyHintCard(
                            icon = Icons.Rounded.Analytics,
                            title = "সেশন লোড হচ্ছে...",
                            subtitle = "অনুগ্রহ করে একটু অপেক্ষা করুন।",
                        )
                    }
                }

                is UiState.Error -> {
                    item { ErrorBannerCard(monthSessionsState.message) }
                }

                is UiState.Success -> {
                    if (monthSessionsState.data.isEmpty()) {
                        item {
                            EmptyHintCard(
                                icon = Icons.Rounded.Analytics,
                                title = "এই মাসে এখনো কোনো সেশন লগ হয়নি",
                                subtitle = "আজকের রুটিন সম্পন্ন করুন বা ফোকাস টাইমার ব্যবহার করে পড়া শুরু করুন।",
                            )
                        }
                    } else {
                        items(monthSessionsState.data.take(15), key = { "sess_${it.id}" }) { session ->
                            SessionHistoryCard(
                                session = session,
                                onDelete = { onDeleteSession(session) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MonthlyHeatmapCard(
    monthKey: String,
    dailyTargetMinutes: Int,
    summary: MonthlySummary,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
) {
    val daysCount = DateUtils.daysInMonth(monthKey)
    val leadingOffset = DateUtils.firstDayOfMonthOffsetMonStart(monthKey)
    val totalCells = leadingOffset + daysCount
    val rowCount = (totalCells + 6) / 7
    val todayKey = DateUtils.todayDateKey()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ক্যালেন্ডার হিটম্যাপ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${DateUtils.toBengaliDigits(summary.activeDays)}/${DateUtils.toBengaliDigits(daysCount)} দিন",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Weekday Header Row
            Row(modifier = Modifier.fillMaxWidth()) {
                DateUtils.bengaliWeekDaysShort.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Calendar Grid
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (row in 0 until rowCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (col in 0 until 7) {
                            val cellIdx = row * 7 + col
                            val dayNum = cellIdx - leadingOffset + 1
                            if (dayNum < 1 || dayNum > daysCount) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val log = summary.daysMap[dayNum]
                                val mins = log?.totalMinutes ?: 0
                                val dayTarget = (log?.targetMinutes ?: dailyTargetMinutes).coerceAtLeast(15)
                                val ratio = mins.toFloat() / dayTarget.toFloat()
                                val dateKey = DateUtils.dateKeyForDayInMonth(monthKey, dayNum)
                                val isToday = dateKey == todayKey
                                val isSelected = selectedDay == dayNum

                                val cellColor = when {
                                    mins <= 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ratio < 0.5f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                    ratio < 1.0f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                val textColor = if (ratio >= 0.6f) Color.White else MaterialTheme.colorScheme.onSurface

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cellColor)
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(8.dp))
                                                isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                                else -> Modifier
                                            },
                                        )
                                        .clickable { onSelectDay(dayNum) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = DateUtils.toBengaliDigits(dayNum),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor,
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Legend
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("কম", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                listOf(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
                    MaterialTheme.colorScheme.primary,
                ).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text("লক্ষ্য পূরণ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Selected Day Details Pill
            if (selectedDay != null) {
                val log = summary.daysMap[selectedDay]
                val dayKey = DateUtils.dateKeyForDayInMonth(monthKey, selectedDay)
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = DateUtils.formatDateKeyShortBn(dayKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = if (log != null && log.totalTargetsCount > 0) {
                                    "টার্গেট সম্পন্ন: ${DateUtils.toBengaliDigits(log.completedTargetsCount)}/${DateUtils.toBengaliDigits(log.totalTargetsCount)}"
                                } else {
                                    "রুটিন সম্পন্ন: ${DateUtils.toBengaliDigits(log?.completedRoutineIds?.size ?: 0)}টি"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Text(
                            text = DateUtils.formatDurationBn(log?.totalMinutes ?: 0),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyBarChartCard(
    monthKey: String,
    dailyTargetMinutes: Int,
    summary: MonthlySummary,
) {
    val daysCount = DateUtils.daysInMonth(monthKey)
    val maxVal = maxOf(dailyTargetMinutes, summary.bestDayMinutes, 60).toFloat()
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = MaterialTheme.colorScheme.secondary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("দৈনিক পড়ার গ্রাফ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "ড্যাশ লাইন: লক্ষ্য ${DateUtils.formatDurationCompactBn(dailyTargetMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
            ) {
                val barSlot = size.width / daysCount.toFloat()
                val barWidth = (barSlot * 0.62f).coerceAtLeast(3.dp.toPx())
                val chartHeight = size.height - 6.dp.toPx()

                // Bars
                for (day in 1..daysCount) {
                    val mins = summary.daysMap[day]?.totalMinutes ?: 0
                    val ratio = (mins.toFloat() / maxVal).coerceIn(0f, 1f)
                    val barH = if (mins > 0) (chartHeight * ratio).coerceAtLeast(6.dp.toPx()) else 3.dp.toPx()
                    val left = (day - 1) * barSlot + (barSlot - barWidth) / 2f
                    val top = chartHeight - barH
                    val color = when {
                        mins <= 0 -> emptyColor
                        mins >= dailyTargetMinutes -> primaryColor
                        else -> primaryColor.copy(alpha = 0.5f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }

                // Target Line
                val targetRatio = (dailyTargetMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
                val targetY = chartHeight * (1f - targetRatio)
                drawLine(
                    color = amberColor,
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(1, 10, 20, daysCount).forEach { d ->
                    Text(
                        text = "${DateUtils.toBengaliDigits(d)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectBreakdownCard(summary: MonthlySummary) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("বিষয়ভিত্তিক সময় বিশ্লেষণ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            if (summary.subjectBreakdown.isEmpty()) {
                Text(
                    text = "পড়ার সেশন লগ করলে এখানে বিষয়ভিত্তিক অগ্রগতি দেখা যাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    summary.subjectBreakdown.forEach { item ->
                        val color = subjectAccentColor(StudyCatalog.colorKeyForSubject(item.subject))
                        val pct = (item.share * 100f).toInt().coerceIn(1, 100)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(item.subject, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = "${DateUtils.formatDurationCompactBn(item.minutes)} (${DateUtils.toBengaliDigits(pct)}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.share.coerceIn(0.03f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(color),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: StudySession,
    onDelete: () -> Unit,
) {
    val accent = subjectAccentColor(StudyCatalog.colorKeyForSubject(session.subject))
    val source = SessionSource.safeValueOf(session.source)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (session.topic.isNotBlank()) session.topic else session.subject,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${session.subject} • ${DateUtils.formatDateKeyShortBn(session.dateKey)} • ${source.labelBn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = DateUtils.formatDurationCompactBn(session.durationMinutes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "সেশন মুছুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
