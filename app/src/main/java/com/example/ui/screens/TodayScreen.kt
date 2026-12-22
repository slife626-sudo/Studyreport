package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyStudyLog
import com.example.data.PlanDay
import com.example.data.PlanTaskItem
import com.example.data.StudyRoutine
import com.example.data.StudyTarget
import com.example.data.TargetPriority
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.WeeklyProgressCard
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import com.example.viewmodel.MonthlySummary
import com.example.viewmodel.Plan90Summary
import com.example.viewmodel.StreakStats
import com.example.viewmodel.WeeklySummary

@Composable
fun TodayScreen(
    profile: UserProfile?,
    routinesState: UiState<List<StudyRoutine>>,
    targetsState: UiState<List<StudyTarget>>,
    todayLog: DailyStudyLog?,
    streakStats: StreakStats,
    weeklySummary: WeeklySummary,
    monthlySummary: MonthlySummary,
    plan90Summary: Plan90Summary,
    onOpenTimer: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenAddTarget: () -> Unit,
    onOpenAddRoutine: () -> Unit,
    onSeedStarterRoutines: () -> Unit,
    onToggleRoutineDone: (StudyRoutine) -> Unit,
    onToggleTargetDone: (StudyTarget) -> Unit,
    onDeleteTarget: (StudyTarget) -> Unit,
    onTogglePlanTask: (PlanTaskItem) -> Unit,
    onCompleteAllTodayPlan: (PlanDay) -> Unit,
    onNavigateToRoutine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetMinutes = profile?.dailyTargetMinutes ?: 240
    val studiedMinutes = todayLog?.totalMinutes ?: 0
    val completedRoutineIds = todayLog?.completedRoutineIds.orEmpty().toSet()
    val todayDow = DateUtils.dayOfWeekMonToSun()
    val todayRoutines = (routinesState as? UiState.Success)?.data
        ?.filter { it.active && it.daysOfWeek.contains(todayDow) }
        .orEmpty()
    val allRoutinesEmpty = (routinesState as? UiState.Success)?.data?.isEmpty() == true
    val targets = (targetsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Greeting & Exam Goal Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateUtils.greetingBn()}, ${profile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী"}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = DateUtils.formatTodayReadableBn(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "পড়ার ধারাবাহিকতা",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${DateUtils.toBengaliDigits(streakStats.currentStreakDays)} দিন",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Hero Progress Card with Atmospheric Banner Art
            item {
                HeroProgressCard(
                    examGoal = profile?.examGoal ?: "বিসিএস (BCS)",
                    studiedMinutes = studiedMinutes,
                    targetMinutes = targetMinutes,
                    onOpenTimer = onOpenTimer,
                    onOpenQuickLog = onOpenQuickLog,
                )
            }

            // Compact Metric Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniStatTile(
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = MaterialTheme.colorScheme.secondary,
                        value = "${DateUtils.toBengaliDigits(streakStats.longestStreakDays)} দিন",
                        label = "সর্বোচ্চ স্ট্রিক",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatTile(
                        icon = Icons.Rounded.TrackChanges,
                        accent = MaterialTheme.colorScheme.primary,
                        value = "${DateUtils.toBengaliDigits(streakStats.activeDaysLast7)}/৭ দিন",
                        label = "গত ৭ দিন",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatTile(
                        icon = Icons.Rounded.CalendarMonth,
                        accent = MaterialTheme.colorScheme.tertiary,
                        value = DateUtils.formatDurationCompactBn(monthlySummary.totalMinutes),
                        label = "এই মাসে",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Weekly Target Hours & 7-day Progress Card
            item {
                WeeklyProgressCard(summary = weeklySummary)
            }

            // Today's 90-Day NTRCA Plan Card
            item(key = "today_plan90_card") {
                TodayPlan90Card(
                    summary = plan90Summary,
                    onToggleTask = onTogglePlanTask,
                    onCompleteAll = { onCompleteAllTodayPlan(plan90Summary.todayPlanDay) },
                    onOpenFullPlan = onNavigateToRoutine,
                )
            }

            // Section Header: Today's Routine
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "আজকের পড়ার রুটিন",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = if (todayRoutines.isEmpty()) onOpenAddRoutine else onNavigateToRoutine,
                    ) {
                        Text(if (todayRoutines.isEmpty()) "+ যোগ করুন" else "সব দেখুন")
                    }
                }
            }

            when (routinesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    item { ErrorBannerCard(routinesState.message) }
                }

                is UiState.Success -> {
                    if (allRoutinesEmpty) {
                        item {
                            StarterRoutineEmptyCard(
                                onSeedStarters = onSeedStarterRoutines,
                                onAddCustom = onOpenAddRoutine,
                            )
                        }
                    } else if (todayRoutines.isEmpty()) {
                        item {
                            EmptyHintCard(
                                icon = Icons.Rounded.Schedule,
                                title = "আজকের জন্য কোনো রুটিন নেই",
                                subtitle = "আজ রিভিশন দিন অথবা নতুন পড়ার স্লট যোগ করুন।",
                            )
                        }
                    } else {
                        items(todayRoutines, key = { "today_r_${it.id}" }) { routine ->
                            val isDone = completedRoutineIds.contains(routine.id)
                            TodayRoutineCard(
                                routine = routine,
                                isCompleted = isDone,
                                onToggleDone = { onToggleRoutineDone(routine) },
                            )
                        }
                    }
                }
            }

            // Section Header: Today's Targets
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val doneTargets = targets.count { it.completed }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "আজকের টার্গেট",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (targets.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${DateUtils.toBengaliDigits(doneTargets)}/${DateUtils.toBengaliDigits(targets.size)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = onOpenAddTarget,
                        modifier = Modifier.testTag("add_target_header_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("টার্গেট")
                    }
                }
            }

            when (targetsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    item { ErrorBannerCard(targetsState.message) }
                }

                is UiState.Success -> {
                    if (targets.isEmpty()) {
                        item {
                            EmptyHintCard(
                                icon = Icons.Rounded.TrackChanges,
                                title = "আজকের টার্গেট সেট করুন",
                                subtitle = "যেমন: ব্যাকরণের ৩০টি MCQ, ইংরেজি ২০টি Vocabulary ইত্যাদি।",
                            )
                        }
                    } else {
                        items(targets, key = { "target_${it.id}" }) { target ->
                            TargetItemCard(
                                target = target,
                                onToggleDone = { onToggleTargetDone(target) },
                                onDelete = { onDeleteTarget(target) },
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
private fun HeroProgressCard(
    examGoal: String,
    studiedMinutes: Int,
    targetMinutes: Int,
    onOpenTimer: () -> Unit,
    onOpenQuickLog: () -> Unit,
) {
    val rawProgress = if (targetMinutes > 0) studiedMinutes.toFloat() / targetMinutes.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "today_progress_anim",
    )
    val percent = (rawProgress * 100f).toInt().coerceIn(0, 999)
    val remaining = (targetMinutes - studiedMinutes).coerceAtLeast(0)
    val goalReached = studiedMinutes >= targetMinutes

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_focus_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC0A423C),
                                Color(0xAA0E5A52),
                                Color(0x660E5A52),
                            ),
                        ),
                    ),
            )

            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = examGoal,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFE5B4),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = DateUtils.formatDurationBn(studiedMinutes),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (goalReached) {
                                "অভিনন্দন! আজকের লক্ষ্য পূরণ হয়েছে"
                            } else {
                                "লক্ষ্য ${DateUtils.formatDurationBn(targetMinutes)} • বাকি ${DateUtils.formatDurationCompactBn(remaining)}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Progress Ring
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 9.dp.toPx()
                            drawArc(
                                color = Color.White.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = Color(0xFFF2B64E),
                                startAngle = -90f,
                                sweepAngle = animatedProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${DateUtils.toBengaliDigits(percent)}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onOpenTimer,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF2B64E),
                            contentColor = Color(0xFF2B1900),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_focus_timer_button"),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ফোকাস টাইমার", style = MaterialTheme.typography.labelLarge)
                    }
                    FilledTonalButton(
                        onClick = onOpenQuickLog,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_quick_log_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("সময় লগ করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TodayRoutineCard(
    routine: StudyRoutine,
    isCompleted: Boolean,
    onToggleDone: () -> Unit,
) {
    val accent = subjectAccentColor(routine.colorKey)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleDone),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Color Accent Bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isCompleted) MaterialTheme.colorScheme.primary else accent),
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
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = "${DateUtils.formatTime12hBn(routine.startHour, routine.startMinute)} • ${DateUtils.formatDurationCompactBn(routine.durationMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (routine.reminderEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "রিমাইন্ডার চালু",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = routine.topic,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.testTag("toggle_routine_${routine.id}"),
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isCompleted) "সম্পন্ন হয়েছে" else "সম্পন্ন হিসেবে চিহ্নিত করুন",
                    tint = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun TargetItemCard(
    target: StudyTarget,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    val priority = TargetPriority.safeValueOf(target.priority)
    val priorityColor = when (priority) {
        TargetPriority.HIGH -> Color(0xFFC04E3C)
        TargetPriority.MEDIUM -> MaterialTheme.colorScheme.secondary
        TargetPriority.LOW -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (target.completed) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleDone),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (target.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (target.completed) "টার্গেট সম্পন্ন" else "টার্গেট সম্পন্ন করুন",
                    tint = if (target.completed) MaterialTheme.colorScheme.primary else priorityColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (target.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${target.subject} • ${DateUtils.formatDurationCompactBn(target.targetMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = priority.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = priorityColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "টার্গেট মুছুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun StarterRoutineEmptyCard(
    onSeedStarters: () -> Unit,
    onAddCustom: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "চাকুরী প্রস্তুতির রুটিন শুরু করুন",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "বাংলা, ইংরেজি, গণিত, সাধারণ জ্ঞান ও দৈনিক মডেল টেস্টসহ একটি আদর্শ রুটিন এক ট্যাপেই যুক্ত করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSeedStarters,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("seed_starter_routines_button"),
                ) {
                    Text("আদর্শ রুটিন যোগ")
                }
                FilledTonalButton(
                    onClick = onAddCustom,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("নিজে তৈরি")
                }
            }
        }
    }
}

@Composable
fun EmptyHintCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TodayPlan90Card(
    summary: Plan90Summary,
    onToggleTask: (PlanTaskItem) -> Unit,
    onCompleteAll: () -> Unit,
    onOpenFullPlan: () -> Unit,
) {
    val day = summary.todayPlanDay
    val total = day.tasks.size
    val done = day.tasks.count { summary.completedKeys.contains(it.key) }
    val allDone = total > 0 && done == total

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "ডে ${DateUtils.toBengaliDigits(day.dayNumber)}/৯০",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        if (day.isRevisionDay) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "রিভিশন ডে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "আজকের ৯০ দিনের প্ল্যান",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "মোট অগ্রগতি: ${DateUtils.toBengaliDigits(summary.completedTasksCount)}/${DateUtils.toBengaliDigits(summary.totalTasksCount)} (${DateUtils.toBengaliDigits(summary.progressPercent)}%) • আজ ${DateUtils.toBengaliDigits(done)}/${DateUtils.toBengaliDigits(total)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onOpenFullPlan,
                    modifier = Modifier.testTag("today_open_plan90_button"),
                ) {
                    Text("সব ৯০ দিন")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                day.tasks.forEach { task ->
                    PlanTaskRow(
                        task = task,
                        isCompleted = summary.completedKeys.contains(task.key),
                        onToggle = { onToggleTask(task) },
                    )
                }
            }

            if (!allDone) {
                FilledTonalButton(
                    onClick = onCompleteAll,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("today_plan90_complete_all_button"),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ডে-${DateUtils.toBengaliDigits(day.dayNumber)} এর সব টপিক সম্পন্ন চিহ্নিত করুন")
                }
            }
        }
    }
}

@Composable
fun ErrorBannerCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp),
        )
    }
}
