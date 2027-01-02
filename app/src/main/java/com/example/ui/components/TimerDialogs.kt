package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.StudyCatalog
import com.example.data.SubjectTimer
import com.example.timer.FocusTimerState
import com.example.timer.TimerMode
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils
import kotlinx.coroutines.delay

/** The current time, refreshed a few times a second while [running]. */
@Composable
fun rememberTimerClock(running: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(running) {
        now = System.currentTimeMillis()
        while (running) {
            delay(250L)
            now = System.currentTimeMillis()
        }
    }
    return now
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerBottomSheet(
    timerState: FocusTimerState,
    onDismiss: () -> Unit,
    onConfigure: (mode: TimerMode, minutes: Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onFinish: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        FocusTimerContent(timerState, onConfigure, onToggleRunning, onReset, onFinish)
    }
}

@Composable
fun FocusTimerContent(
    timerState: FocusTimerState,
    onConfigure: (mode: TimerMode, minutes: Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    // The timer starts either way; permission only decides whether the phone can announce its end
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onToggleRunning()
    }
    val onStartOrPause = {
        val needsPermission = !timerState.isRunning &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else onToggleRunning()
    }

    val now = rememberTimerClock(timerState.isRunning)
    val elapsedMs = timerState.elapsedMs(now)
    val isCountdown = timerState.mode == TimerMode.COUNTDOWN
    // A countdown fills up once; the stopwatch ring goes round every hour
    val ringMs = if (isCountdown) timerState.totalSeconds * 1000L else 3_600_000L
    val progress = if (isCountdown) elapsedMs.toFloat() / ringMs else (elapsedMs % ringMs).toFloat() / ringMs
    val elapsedMinutes = (elapsedMs / 60_000L).toInt()
    val accent = subjectAccentColor(timerState.colorKey)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val totalMinutes = timerState.totalSeconds / 60

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(timerState.subject, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = isCountdown,
                enabled = timerState.isIdle,
                onClick = { onConfigure(TimerMode.COUNTDOWN, totalMinutes) },
                label = { Text("টাইমার") },
            )
            FilterChip(
                selected = !isCountdown,
                enabled = timerState.isIdle,
                onClick = { onConfigure(TimerMode.STOPWATCH, totalMinutes) },
                label = { Text("স্টপওয়াচ") },
                modifier = Modifier.testTag("stopwatch_chip"),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                drawArc(trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                if (progress > 0f) {
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = progress.coerceIn(0f, 1f) * 360f,
                        useCenter = false,
                        style = stroke,
                    )
                }
            }
            Text(
                text = DateUtils.formatTimerMmSsBn(timerState.displaySeconds(now)),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (isCountdown) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    FilterChip(
                        selected = totalMinutes == mins,
                        enabled = timerState.isIdle,
                        onClick = { onConfigure(TimerMode.COUNTDOWN, mins) },
                        label = { Text("${DateUtils.toBengaliDigits(mins)} মি.") },
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onReset,
                enabled = !timerState.isIdle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(50.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("রিসেট")
            }
            Button(
                onClick = onStartOrPause,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("timer_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (timerState.isRunning) "বিরতি" else if (timerState.isIdle) "শুরু করুন" else "আবার শুরু")
            }
        }

        if (elapsedMinutes >= 1) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onFinish, modifier = Modifier.testTag("timer_finish_button")) {
                Text("${DateUtils.formatDurationBn(elapsedMinutes)} লগ করে শেষ করুন")
            }
        }
    }
}

private val colorNames = mapOf(
    "teal" to "সবুজাভ নীল",
    "amber" to "কমলা",
    "indigo" to "নীল",
    "coral" to "লাল",
    "sage" to "সবুজ",
    "plum" to "বেগুনি",
)

@Composable
fun EditTimerDialog(
    timer: SubjectTimer,
    onDismiss: () -> Unit,
    onSave: (SubjectTimer) -> Unit,
) {
    var title by remember { mutableStateOf(timer.title) }
    var colorKey by remember { mutableStateOf(timer.colorKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (timer.id.isBlank()) "নতুন টাইমার" else "টাইমার বদলান") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("বিষয়ের নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timer_title_field"),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("রং", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StudyCatalog.colorKeys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(subjectAccentColor(key))
                                .selectable(selected = colorKey == key, role = Role.RadioButton) { colorKey = key }
                                .semantics { contentDescription = colorNames[key].orEmpty() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (colorKey == key) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(timer.copy(title = title.trim(), colorKey = colorKey)) },
            ) { Text("সেভ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
    )
}
