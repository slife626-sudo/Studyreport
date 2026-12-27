package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlanDay
import com.example.data.PlanTaskItem
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import com.example.viewmodel.Plan90Summary
import kotlinx.coroutines.launch

private enum class PlanFilter(val labelBn: String, val testTag: String) {
    ALL("সব (৯০)", "plan_filter_all"),
    CURRENT_WEEK("চলতি সপ্তাহ", "plan_filter_week"),
    PENDING("বাকি", "plan_filter_pending"),
    COMPLETED("সম্পন্ন", "plan_filter_done"),
    REVISION("রিভিশন ডে", "plan_filter_revision"),
}

@Composable
fun Plan90BrowserContent(
    summary: Plan90Summary,
    allDays: List<PlanDay>,
    badge: String,
    title: String,
    source: String,
    onToggleTask: (PlanTaskItem) -> Unit,
    onCompleteAllDay: (PlanDay) -> Unit,
    onPushDayToTargets: (PlanDay) -> Unit,
    onSetCurrentDay: (Int) -> Unit,
    onSeedNtrcaRoutines: (() -> Unit)?,
    headerContent: LazyListScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(PlanFilter.ALL) }
    var showDaySetterDialog by remember { mutableStateOf(false) }
    val expandedDays = remember(summary.currentDayNumber) {
        mutableStateMapOf(summary.currentDayNumber to true)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filteredDays = remember(selectedFilter, summary.completedKeys, summary.currentDayNumber) {
        val weekStart = (((summary.currentDayNumber - 1) / 7) * 7) + 1
        val weekEnd = (weekStart + 6).coerceAtMost(90)
        allDays.filter { day ->
            val allDone = day.tasks.isNotEmpty() && day.tasks.all { summary.completedKeys.contains(it.key) }
            when (selectedFilter) {
                PlanFilter.ALL -> true
                PlanFilter.CURRENT_WEEK -> day.dayNumber in weekStart..weekEnd
                PlanFilter.PENDING -> !allDone
                PlanFilter.COMPLETED -> allDone
                PlanFilter.REVISION -> day.isRevisionDay
            }
        }
    }

    if (showDaySetterDialog) {
        SetCurrentPlanDayDialog(
            currentDayNumber = summary.currentDayNumber,
            onDismiss = { showDaySetterDialog = false },
            onConfirmDay = { chosenDay ->
                onSetCurrentDay(chosenDay)
                expandedDays[chosenDay] = true
                showDaySetterDialog = false
            },
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            headerContent()

            // Hero Summary Card
            item(key = "plan90_hero") {
                Plan90HeroCard(
                    summary = summary,
                    badge = badge,
                    title = title,
                    source = source,
                    onJumpToToday = {
                        selectedFilter = PlanFilter.ALL
                        expandedDays[summary.currentDayNumber] = true
                        scope.launch {
                            // Offset accounts for header + segmented toggle + hero + filter row
                            val targetIndex = (summary.currentDayNumber + 2).coerceAtLeast(0)
                            listState.animateScrollToItem(targetIndex)
                        }
                    },
                    onOpenDaySetter = { showDaySetterDialog = true },
                    onSeedRoutines = onSeedNtrcaRoutines,
                )
            }

            // Filter Strip
            item(key = "plan90_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlanFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.labelBn) },
                            modifier = Modifier.testTag(filter.testTag),
                        )
                    }
                }
            }

            if (filteredDays.isEmpty()) {
                item(key = "plan90_empty") {
                    EmptyHintCard(
                        icon = Icons.Rounded.MenuBook,
                        title = "এই ফিল্টারে কোনো দিন নেই",
                        subtitle = "অন্য ফিল্টার বেছে নিন অথবা 'সব (৯০)' ট্যাবে ফিরে যান।",
                    )
                }
            } else {
                items(filteredDays, key = { "plan90_day_${it.dayNumber}" }) { planDay ->
                    val isToday = planDay.dayNumber == summary.currentDayNumber
                    // Today's copy carries the minutes shared out from the daily goal
                    val day = if (isToday) summary.todayPlanDay else planDay
                    val isExpanded = expandedDays[day.dayNumber] == true
                    PlanDayCard(
                        day = day,
                        isToday = isToday,
                        isExpanded = isExpanded,
                        completedKeys = summary.completedKeys,
                        onToggleExpand = { expandedDays[day.dayNumber] = !isExpanded },
                        onToggleTask = onToggleTask,
                        onCompleteAll = { onCompleteAllDay(day) },
                        onPushToTargets = { onPushDayToTargets(day) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun Plan90HeroCard(
    summary: Plan90Summary,
    badge: String,
    title: String,
    source: String,
    onJumpToToday: () -> Unit,
    onOpenDaySetter: () -> Unit,
    onSeedRoutines: (() -> Unit)?,
) {
    val progressFraction = if (summary.totalTasksCount > 0) {
        (summary.completedTasksCount.toFloat() / summary.totalTasksCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A423C),
                            Color(0xFF0E5A52),
                            Color(0xFF157469),
                        ),
                    ),
                )
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE5B4),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$source • শুরু: ${DateUtils.formatDateKeyShortBn(summary.startDateKey)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF2B64E),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "ডে ${DateUtils.toBengaliDigits(summary.currentDayNumber)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF2B1900),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "/ ৯০",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF472C00),
                            )
                        }
                    }
                }

                // Overall Progress
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "টপিক সম্পন্ন: ${DateUtils.toBengaliDigits(summary.completedTasksCount)}/${DateUtils.toBengaliDigits(summary.totalTasksCount)} (${DateUtils.toBengaliDigits(summary.progressPercent)}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "${DateUtils.toBengaliDigits(summary.completedDaysCount)}/৯০ দিন",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFE5B4),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color(0xFFF2B64E),
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeCap = StrokeCap.Round,
                    )
                }

                // Compact Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onJumpToToday,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF2B64E),
                            contentColor = Color(0xFF2B1900),
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("plan90_jump_today_button"),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("আজকের ডে", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenDaySetter,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("plan90_set_day_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ডে পরিবর্তন", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                if (onSeedRoutines != null) {
                    FilledTonalButton(
                        onClick = onSeedRoutines,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("plan90_seed_routines_button"),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "প্ল্যান অনুযায়ী ৬টি দৈনিক রিমাইন্ডার স্লট সেট করুন",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanDayCard(
    day: PlanDay,
    isToday: Boolean,
    isExpanded: Boolean,
    completedKeys: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleTask: (PlanTaskItem) -> Unit,
    onCompleteAll: () -> Unit,
    onPushToTargets: () -> Unit,
) {
    val total = day.tasks.size
    val done = day.tasks.count { completedKeys.contains(it.key) }
    val allDone = total > 0 && done == total

    val borderColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        allDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        day.isRevisionDay -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = when {
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        allDone -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(if (isToday) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header (min 48dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("plan90_day_header_${day.dayNumber}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                allDone -> MaterialTheme.colorScheme.primary
                                day.isRevisionDay -> MaterialTheme.colorScheme.secondaryContainer
                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (allDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "সম্পন্ন",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text(
                            text = DateUtils.toBengaliDigits(day.dayNumber),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                day.isRevisionDay -> MaterialTheme.colorScheme.onSecondaryContainer
                                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "ডে-${DateUtils.toBengaliDigits(day.dayNumber)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isToday) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = "আজ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (day.isRevisionDay) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "রিভিশন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val previewSubjects = day.tasks.map { it.subject }.distinct().joinToString(" • ")
                    Text(
                        text = previewSubjects,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (allDone) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                    Text(
                        text = "${DateUtils.toBengaliDigits(done)}/${DateUtils.toBengaliDigits(total)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    day.tasks.forEach { task ->
                        val isDone = completedKeys.contains(task.key)
                        PlanTaskRow(
                            task = task,
                            isCompleted = isDone,
                            onToggle = { onToggleTask(task) },
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onPushToTargets,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("plan90_push_targets_${day.dayNumber}"),
                        ) {
                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("আজকের টার্গেটে যোগ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (!allDone) {
                            Button(
                                onClick = onCompleteAll,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(48.dp)
                                    .testTag("plan90_complete_all_${day.dayNumber}"),
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("সব সম্পন্ন", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlanTaskRow(
    task: PlanTaskItem,
    isCompleted: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = subjectAccentColor(task.colorKey)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCompleted) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(start = 2.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("plan_task_toggle_${task.key}"),
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isCompleted) "সম্পন্ন হয়েছে" else "সম্পন্ন হিসেবে চিহ্নিত করুন",
                    tint = if (isCompleted) MaterialTheme.colorScheme.primary else accent,
                    modifier = Modifier.size(23.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = task.subject,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (task.pages.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "পৃ. ${task.pages}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "~${DateUtils.formatDurationCompactBn(task.estimatedMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                )
            }
        }
    }
}

@Composable
private fun SetCurrentPlanDayDialog(
    currentDayNumber: Int,
    onDismiss: () -> Unit,
    onConfirmDay: (Int) -> Unit,
) {
    var selectedDay by remember { mutableIntStateOf(currentDayNumber) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.Flag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("আজকের ডে নির্ধারণ করুন") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "আপনি এখন ৯০ দিনের প্ল্যানের কততম দিনে আছেন তা বেছে নিন। সেই অনুযায়ী শুরুর তারিখ আপডেট হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = { if (selectedDay > 1) selectedDay-- },
                        modifier = Modifier.testTag("plan_day_minus_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "এক দিন কমান")
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ডে ${DateUtils.toBengaliDigits(selectedDay)}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        val newStart = DateUtils.shiftDateKey(DateUtils.todayDateKey(), -(selectedDay - 1))
                        Text(
                            text = "শুরু: ${DateUtils.formatDateKeyShortBn(newStart)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { if (selectedDay < 90) selectedDay++ },
                        modifier = Modifier.testTag("plan_day_plus_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "এক দিন বাড়ান")
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedDay == 1,
                        onClick = { selectedDay = 1 },
                        label = { Text("ডে ১ (নতুন শুরু)") },
                    )
                    FilterChip(
                        selected = selectedDay == 7,
                        onClick = { selectedDay = 7 },
                        label = { Text("ডে ৭") },
                    )
                    FilterChip(
                        selected = selectedDay == 30,
                        onClick = { selectedDay = 30 },
                        label = { Text("ডে ৩০") },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDay(selectedDay) },
                modifier = Modifier.testTag("confirm_plan_day_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
    )
}
