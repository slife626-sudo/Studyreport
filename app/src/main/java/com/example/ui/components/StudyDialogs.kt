package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StudyCatalog
import com.example.data.StudyRoutine
import com.example.data.TargetPriority
import com.example.data.UserProfile
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import com.example.viewmodel.FocusTimerState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("নিশ্চিত করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditRoutineDialog(
    existing: StudyRoutine? = null,
    onDismiss: () -> Unit,
    onSave: (
        subject: String,
        topic: String,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        daysOfWeek: List<Int>,
        reminderEnabled: Boolean,
        colorKey: String,
    ) -> Unit,
) {
    var subject by remember { mutableStateOf(existing?.subject ?: StudyCatalog.subjects.first().name) }
    var topic by remember { mutableStateOf(existing?.topic ?: "") }
    var startHour by remember { mutableIntStateOf(existing?.startHour ?: 7) }
    var startMinute by remember { mutableIntStateOf(existing?.startMinute ?: 0) }
    var durationMinutes by remember { mutableIntStateOf(existing?.durationMinutes ?: 60) }
    var selectedDays by remember { mutableStateOf(existing?.daysOfWeek?.toSet() ?: setOf(1, 2, 3, 4, 5, 6, 7)) }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: true) }
    var colorKey by remember { mutableStateOf(existing?.colorKey ?: StudyCatalog.colorKeyForSubject(subject)) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        StudyTimePickerDialog(
            initialHour = startHour,
            initialMinute = startMinute,
            title = "শুরুর সময় নির্বাচন করুন",
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                showTimePicker = false
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (existing == null) "নতুন রুটিন যোগ করুন" else "রুটিন সম্পাদনা",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("বিষয়", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyCatalog.subjects.forEach { meta ->
                        val selected = subject == meta.name
                        FilterChip(
                            selected = selected,
                            onClick = {
                                subject = meta.name
                                colorKey = meta.colorKey
                            },
                            label = { Text(meta.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = subjectAccentColor(meta.colorKey).copy(alpha = 0.18f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 120) topic = it },
                    label = { Text("টপিক / অধ্যায়") },
                    placeholder = { Text("যেমন: ব্যাকরণ ও সাহিত্য রিভিশন") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("routine_topic_input"),
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("শুরুর সময় ও স্থায়িত্ব", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(DateUtils.formatTime12hBn(startHour, startMinute))
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.height(50.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            IconButton(
                                onClick = { durationMinutes = (durationMinutes - 15).coerceAtLeast(15) },
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "সময় কমান")
                            }
                            Text(
                                text = DateUtils.formatDurationCompactBn(durationMinutes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = { durationMinutes = (durationMinutes + 15).coerceAtMost(240) },
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "সময় বাড়ান")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("পড়ার দিনসমূহ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DateUtils.bengaliWeekDaysShort.forEachIndexed { idx, label ->
                        val dayNum = idx + 1
                        val checked = selectedDays.contains(dayNum)
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedDays = if (checked && selectedDays.size > 1) {
                                    selectedDays - dayNum
                                } else {
                                    selectedDays + dayNum
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("রঙ নির্বাচন", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("teal", "amber", "indigo", "coral", "sage", "plum").forEach { key ->
                        val color = subjectAccentColor(key)
                        val isSelected = colorKey == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { colorKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "নির্বাচিত রঙ",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("নোটিফিকেশন রিমাইন্ডার", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "নির্ধারিত সময়ে প্রতিদিন মনে করিয়ে দেবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            if (topic.isNotBlank()) {
                                onSave(
                                    subject,
                                    topic.trim(),
                                    startHour,
                                    startMinute,
                                    durationMinutes,
                                    selectedDays.sorted(),
                                    reminderEnabled,
                                    colorKey,
                                )
                            }
                        },
                        enabled = topic.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_routine_button"),
                    ) {
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun AddTargetDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, subject: String, targetMinutes: Int, priority: TargetPriority) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(StudyCatalog.subjects.first().name) }
    var targetMinutes by remember { mutableIntStateOf(45) }
    var priority by remember { mutableStateOf(TargetPriority.HIGH) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("আজকের নতুন টার্গেট", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("টার্গেটের বিবরণ") },
                    placeholder = { Text("যেমন: শতকরা ও লাভ-ক্ষতির ২০টি অঙ্ক") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_title_input"),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("বিষয়", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyCatalog.subjects.forEach { meta ->
                        FilterChip(
                            selected = subject == meta.name,
                            onClick = { subject = meta.name },
                            label = { Text(meta.name) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("সময় ও গুরুত্ব", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(30, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = targetMinutes == mins,
                            onClick = { targetMinutes = mins },
                            label = { Text(DateUtils.formatDurationCompactBn(mins)) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.labelBn) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = { if (title.isNotBlank()) onAdd(title.trim(), subject, targetMinutes, priority) },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_target_button"),
                    ) {
                        Text("যোগ করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun QuickLogStudyDialog(
    onDismiss: () -> Unit,
    onLog: (subject: String, topic: String, minutes: Int) -> Unit,
) {
    var subject by remember { mutableStateOf(StudyCatalog.subjects.first().name) }
    var topic by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(45) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("পড়ার সময় লগ করুন", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("বিষয়", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyCatalog.subjects.forEach { meta ->
                        FilterChip(
                            selected = subject == meta.name,
                            onClick = { subject = meta.name },
                            label = { Text(meta.name) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { if (it.length <= 120) topic = it },
                    label = { Text("কী পড়েছেন? (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: বিগত ১০ বছরের প্রশ্ন সমাধান") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("কত সময় পড়েছেন?", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            IconButton(onClick = { minutes = (minutes - 15).coerceAtLeast(5) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "সময় কমান")
                            }
                            Text(
                                text = DateUtils.formatDurationBn(minutes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            IconButton(onClick = { minutes = (minutes + 15).coerceAtMost(360) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "সময় বাড়ান")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    listOf(25, 45, 60, 90, 120).forEach { preset ->
                        FilterChip(
                            selected = minutes == preset,
                            onClick = { minutes = preset },
                            label = { Text(DateUtils.formatDurationCompactBn(preset)) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { onLog(subject, topic.trim(), minutes) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_quick_log_button"),
                ) {
                    Text("আজকের অগ্রগতিতে যোগ করুন")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerBottomSheet(
    timerState: FocusTimerState,
    onDismiss: () -> Unit,
    onConfigure: (minutes: Int, subject: String, topic: String) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onFinishEarly: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSubject by remember(timerState.subject) { mutableStateOf(timerState.subject) }
    val progress = if (timerState.totalSeconds > 0) {
        1f - (timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat())
    } else 0f
    val elapsedMinutes = (timerState.totalSeconds - timerState.remainingSeconds) / 60
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("ফোকাস স্টাডি টাইমার", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Subject chips (editable when stopped)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudyCatalog.subjects.forEach { meta ->
                    FilterChip(
                        selected = selectedSubject == meta.name,
                        enabled = !timerState.isRunning,
                        onClick = {
                            selectedSubject = meta.name
                            onConfigure((timerState.totalSeconds / 60).coerceAtLeast(5), meta.name, timerState.topic)
                        },
                        label = { Text(meta.name) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Circular Timer Canvas
            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = (progress.coerceIn(0f, 1f) * 360f).coerceAtLeast(2f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateUtils.formatTimerMmSsBn(timerState.remainingSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = selectedSubject,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Preset Durations
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    val isSelected = timerState.totalSeconds == mins * 60
                    FilterChip(
                        selected = isSelected,
                        enabled = !timerState.isRunning,
                        onClick = { onConfigure(mins, selectedSubject, timerState.topic) },
                        label = { Text("${DateUtils.toBengaliDigits(mins)} মি.") },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "রিসেট", modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("রিসেট")
                }

                Button(
                    onClick = onToggleRunning,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("timer_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (timerState.isRunning) "বিরতি" else "শুরু করুন",
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (timerState.isRunning) "বিরতি" else "শুরু করুন")
                }
            }

            if (elapsedMinutes >= 1) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onFinishEarly) {
                    Text("${DateUtils.toBengaliDigits(elapsedMinutes)} মিনিট লগ করে শেষ করুন")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsDialog(
    profile: UserProfile?,
    email: String?,
    onDismiss: () -> Unit,
    onSave: (displayName: String, examGoal: String, dailyTargetMinutes: Int) -> Unit,
    onSignOut: () -> Unit,
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty().ifBlank { "শিক্ষার্থী" }) }
    var examGoal by remember(profile) { mutableStateOf(profile?.examGoal.orEmpty().ifBlank { "বিসিএস (BCS)" }) }
    var dailyTarget by remember(profile) { mutableIntStateOf(profile?.dailyTargetMinutes ?: 240) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("প্রোফাইল ও লক্ষ্য", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }
                if (!email.isNullOrBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 80) displayName = it },
                    label = { Text("আপনার নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("পরীক্ষার লক্ষ্য", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudyCatalog.examGoals.forEach { goal ->
                        FilterChip(
                            selected = examGoal == goal,
                            onClick = { examGoal = goal },
                            label = { Text(goal) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("দৈনিক পড়ার টার্গেট", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(120, 180, 240, 300, 360, 420, 480, 600).forEach { mins ->
                        FilterChip(
                            selected = dailyTarget == mins,
                            onClick = { dailyTarget = mins },
                            label = { Text(DateUtils.formatDurationCompactBn(mins)) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "সাপ্তাহিক টার্গেট: ${DateUtils.formatDurationBn(dailyTarget * 7)} (দৈনিক × ৭ দিন)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { onSave(displayName.trim(), examGoal.trim(), dailyTarget) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_profile_button"),
                ) {
                    Text("লক্ষ্য সংরক্ষণ করুন")
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("সাইন আউট")
                }
            }
        }
    }
}
