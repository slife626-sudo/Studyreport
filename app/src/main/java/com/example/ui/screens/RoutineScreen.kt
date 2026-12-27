package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NeedEnglishPlan90
import com.example.data.NtrcaStudyPlan90
import com.example.data.PlanDay
import com.example.data.PlanTaskItem
import com.example.data.StudyRoutine
import com.example.data.UiState
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import com.example.viewmodel.Plan90Summary

@Composable
fun RoutineScreen(
    routinesState: UiState<List<StudyRoutine>>,
    plan90Summary: Plan90Summary,
    needPlanSummary: Plan90Summary,
    onEditRoutine: (StudyRoutine) -> Unit,
    onDeleteRoutine: (StudyRoutine) -> Unit,
    onToggleReminder: (StudyRoutine, Boolean) -> Unit,
    onSeedStarters: () -> Unit,
    onAddRoutine: () -> Unit,
    onTogglePlanTask: (PlanTaskItem) -> Unit,
    onCompleteAllPlanDay: (PlanDay) -> Unit,
    onPushPlanDayToTargets: (PlanDay) -> Unit,
    onSetCurrentPlanDay: (Int) -> Unit,
    onSeedNtrcaRoutines: () -> Unit,
    onToggleNeedTask: (PlanTaskItem) -> Unit,
    onCompleteAllNeedDay: (PlanDay) -> Unit,
    onSetCurrentNeedDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 0 = 90-Day Plan (default), 1 = Daily Time Slots, 2 = NEED English plan
    var selectedMode by remember { mutableIntStateOf(0) }
    // 0 = All days, 1..7 = Mon..Sun
    var selectedDayFilter by remember { mutableIntStateOf(0) }

    if (selectedMode == 0) {
        Plan90BrowserContent(
            summary = plan90Summary,
            allDays = NtrcaStudyPlan90.allDays,
            badge = "১৯তম শিক্ষক নিবন্ধন Analysis",
            title = "৯০ দিনের পূর্ণাঙ্গ স্টাডি প্ল্যান",
            source = "গাজী মিজানুর রহমান",
            onToggleTask = onTogglePlanTask,
            onCompleteAllDay = onCompleteAllPlanDay,
            onPushDayToTargets = onPushPlanDayToTargets,
            onSetCurrentDay = onSetCurrentPlanDay,
            onSeedNtrcaRoutines = onSeedNtrcaRoutines,
            headerContent = {
                item(key = "routine_header_plan") {
                    RoutineModeHeader(
                        selectedMode = selectedMode,
                        onSelectMode = { selectedMode = it },
                    )
                }
            },
            modifier = modifier,
        )
    } else if (selectedMode == 2) {
        Plan90BrowserContent(
            summary = needPlanSummary,
            allDays = NeedEnglishPlan90.allDays,
            badge = "ইংরেজি বেসিক টু অ্যাডভান্সড",
            title = "NEED বই দিয়ে ৯০ দিনের ইংরেজি",
            source = "NEED, এম. রফিক",
            onToggleTask = onToggleNeedTask,
            onCompleteAllDay = onCompleteAllNeedDay,
            onPushDayToTargets = onPushPlanDayToTargets,
            onSetCurrentDay = onSetCurrentNeedDay,
            onSeedNtrcaRoutines = null,
            headerContent = {
                item(key = "routine_header_need") {
                    RoutineModeHeader(
                        selectedMode = selectedMode,
                        onSelectMode = { selectedMode = it },
                    )
                }
            },
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    RoutineModeHeader(
                        selectedMode = selectedMode,
                        onSelectMode = { selectedMode = it },
                    )
                }

                // Summary Card
                item {
                    val allRoutines = (routinesState as? UiState.Success)?.data.orEmpty()
                    val activeRoutines = allRoutines.filter { it.active }
                    val todayDow = DateUtils.dayOfWeekMonToSun()
                    val filteredMinutes = activeRoutines
                        .filter { if (selectedDayFilter == 0) it.daysOfWeek.contains(todayDow) else it.daysOfWeek.contains(selectedDayFilter) }
                        .sumOf { it.durationMinutes }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedDayFilter == 0) "আজকের নির্ধারিত সময়" else "${DateUtils.bengaliWeekDaysFull[selectedDayFilter - 1]}র সময়সূচি",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = DateUtils.formatDurationBn(filteredMinutes),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = DateUtils.toBengaliDigits(activeRoutines.size),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "মোট স্লট",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Day Filter Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedDayFilter == 0,
                            onClick = { selectedDayFilter = 0 },
                            label = { Text("সব দিন") },
                        )
                        DateUtils.bengaliWeekDaysShort.forEachIndexed { idx, label ->
                            val dayNum = idx + 1
                            FilterChip(
                                selected = selectedDayFilter == dayNum,
                                onClick = { selectedDayFilter = dayNum },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                when (routinesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item { ErrorBannerCard(routinesState.message) }
                    }

                    is UiState.Success -> {
                        val filtered = if (selectedDayFilter == 0) {
                            routinesState.data
                        } else {
                            routinesState.data.filter { it.daysOfWeek.contains(selectedDayFilter) }
                        }

                        if (routinesState.data.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp),
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text("এখনো কোনো রুটিন তৈরি হয়নি", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            "৯০ দিনের প্ল্যান অনুযায়ী ৬টি রুটিন স্লট যোগ করুন অথবা নিজে তৈরি করুন।",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = onSeedNtrcaRoutines,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("প্ল্যান স্লট সেট")
                                            }
                                            Button(
                                                onClick = onAddRoutine,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("empty_add_routine_button"),
                                            ) {
                                                Text("নতুন যোগ")
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (filtered.isEmpty()) {
                            item {
                                EmptyHintCard(
                                    icon = Icons.Rounded.Schedule,
                                    title = "এই দিনে কোনো রুটিন নেই",
                                    subtitle = "অন্য দিন নির্বাচন করুন অথবা নতুন পড়ার স্লট যুক্ত করুন।",
                                )
                            }
                        } else {
                            items(filtered, key = { "manage_r_${it.id}" }) { routine ->
                                ManageRoutineCard(
                                    routine = routine,
                                    onEdit = { onEditRoutine(routine) },
                                    onDelete = { onDeleteRoutine(routine) },
                                    onToggleReminder = { onToggleReminder(routine, !routine.reminderEnabled) },
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun RoutineModeHeader(
    selectedMode: Int,
    onSelectMode: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                text = "পড়ার রুটিন",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = when (selectedMode) {
                    0 -> "১৯তম শিক্ষক নিবন্ধন ৯০ দিনের সম্পূর্ণ সিলেবাস ও পৃষ্ঠা নম্বর"
                    2 -> "প্রতিদিন ১ ঘণ্টা ইংরেজি, NEED বইয়ের পৃষ্ঠা নম্বরসহ"
                    else -> "প্রতিদিনের বিষয়ভিত্তিক সময়সূচি ও রিমাইন্ডার স্লট"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedMode == 0,
                onClick = { onSelectMode(0) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("routine_mode_plan90"),
            ) {
                Text("৯০ দিন", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedMode == 2,
                onClick = { onSelectMode(2) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("routine_mode_need"),
            ) {
                Text("ইংরেজি", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedMode == 1,
                onClick = { onSelectMode(1) },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("routine_mode_slots"),
            ) {
                Text("সময়সূচি", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ManageRoutineCard(
    routine: StudyRoutine,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleReminder: () -> Unit,
) {
    val accent = subjectAccentColor(routine.colorKey)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = routine.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = DateUtils.formatDaysSummaryBn(routine.daysOfWeek),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = routine.topic,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${DateUtils.formatTime12hBn(routine.startHour, routine.startMinute)} • ${DateUtils.formatDurationBn(routine.durationMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleReminder) {
                    Icon(
                        imageVector = if (routine.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = if (routine.reminderEnabled) "রিমাইন্ডার বন্ধ করুন" else "রিমাইন্ডার চালু করুন",
                        tint = if (routine.reminderEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "রুটিন সম্পাদনা",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "রুটিন মুছুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
