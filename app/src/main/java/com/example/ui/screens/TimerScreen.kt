package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SubjectTimer
import com.example.data.UiState
import com.example.data.mergeSubjectTimers
import com.example.timer.FocusTimerState
import com.example.ui.components.rememberTimerClock
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils

@Composable
fun TimerScreen(
    timersState: UiState<List<SubjectTimer>>,
    timerState: FocusTimerState,
    subjectMinutes: Map<String, Int>,
    onOpen: (SubjectTimer) -> Unit,
    onResumeActive: () -> Unit,
    onEdit: (SubjectTimer) -> Unit,
    onMove: (SubjectTimer, step: Int) -> Unit,
    onSetHidden: (SubjectTimer, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (timersState is UiState.Loading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    // The built-in subjects stay usable even when the saved list cannot be read
    val timers = (timersState as? UiState.Success)?.data ?: mergeSubjectTimers(emptyList())
    val visible = timers.filter { !it.hidden }
    val hidden = timers.filter { it.hidden }
    var showHidden by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                Text("বিষয়ভিত্তিক টাইমার", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = if (timersState is UiState.Error) {
                        "আপনার সাজানো তালিকা লোড করা যায়নি, তাই মূল বিষয়গুলো দেখানো হচ্ছে।"
                    } else {
                        "যে বিষয় পড়বেন সেটিতে চাপুন।"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!timerState.isIdle) {
            item { ActiveTimerCard(timerState, onClick = onResumeActive) }
        }

        items(visible, key = { it.id }) { timer ->
            TimerRow(
                timer = timer,
                minutesToday = subjectMinutes[timer.title] ?: 0,
                canMoveUp = timer.id != visible.first().id,
                canMoveDown = timer.id != visible.last().id,
                onClick = { onOpen(timer) },
                onEdit = { onEdit(timer) },
                onMove = { step -> onMove(timer, step) },
                onHide = { onSetHidden(timer, true) },
            )
        }

        if (hidden.isNotEmpty()) {
            item {
                TextButton(onClick = { showHidden = !showHidden }) {
                    Text(
                        if (showHidden) "লুকানো তালিকা বন্ধ করুন" else "লুকানো টাইমার দেখুন (${DateUtils.toBengaliDigits(hidden.size)})",
                    )
                }
            }
            if (showHidden) {
                items(hidden, key = { "hidden_${it.id}" }) { timer ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ColorDot(subjectAccentColor(timer.colorKey))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = timer.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onSetHidden(timer, false) }) { Text("ফিরিয়ে আনুন") }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun ActiveTimerCard(state: FocusTimerState, onClick: () -> Unit) {
    val now = rememberTimerClock(state.isRunning)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_timer_card"),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.subject,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = if (state.isRunning) "পড়া চলছে" else "বিরতিতে আছে",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = DateUtils.formatTimerMmSsBn(state.displaySeconds(now)),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun TimerRow(
    timer: SubjectTimer,
    minutesToday: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
    onHide: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = "টাইমার খুলুন", onClick = onClick)
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(subjectAccentColor(timer.colorKey)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timer.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "আজ ${DateUtils.formatDurationBn(minutesToday)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "${timer.title} টাইমারের মেনু",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    val item: @Composable (String, ImageVector, () -> Unit) -> Unit = { label, icon, action ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                action()
                            },
                        )
                    }
                    item("নাম ও রং বদলান", Icons.Rounded.Edit, onEdit)
                    if (canMoveUp) item("উপরে নিন", Icons.Rounded.ArrowUpward) { onMove(-1) }
                    if (canMoveDown) item("নিচে নিন", Icons.Rounded.ArrowDownward) { onMove(1) }
                    item("লুকান", Icons.Rounded.VisibilityOff, onHide)
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color),
    )
}
