package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.StudyRoutine
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.reminders.StudyReminderScheduler
import com.example.ui.components.StudyTimePickerDialog
import com.example.ui.theme.subjectAccentColor
import com.example.util.DateUtils

@Composable
fun RemindersScreen(
    profile: UserProfile?,
    routinesState: UiState<List<StudyRoutine>>,
    onUpdateDailyReminders: (
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        eveningEnabled: Boolean,
        eveningHour: Int,
        eveningMinute: Int,
    ) -> Unit,
    onToggleRoutineReminder: (StudyRoutine, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onShowMessage("নোটিফিকেশন অনুমতি সফলভাবে চালু হয়েছে!")
        } else {
            onShowMessage("রিমাইন্ডার পেতে ফোনের সেটিংস থেকে নোটিফিকেশন চালু করুন।")
        }
    }

    val morningEnabled = profile?.reminderEnabled ?: true
    val morningHour = profile?.reminderHour ?: 7
    val morningMinute = profile?.reminderMinute ?: 0
    val eveningEnabled = profile?.eveningReminderEnabled ?: true
    val eveningHour = profile?.eveningReminderHour ?: 21
    val eveningMinute = profile?.eveningReminderMinute ?: 0

    var showMorningPicker by remember { mutableStateOf(false) }
    var showEveningPicker by remember { mutableStateOf(false) }

    if (showMorningPicker) {
        StudyTimePickerDialog(
            initialHour = morningHour,
            initialMinute = morningMinute,
            title = "সকালের রিমাইন্ডারের সময়",
            onDismiss = { showMorningPicker = false },
            onConfirm = { h, m ->
                showMorningPicker = false
                onUpdateDailyReminders(true, h, m, eveningEnabled, eveningHour, eveningMinute)
            },
        )
    }

    if (showEveningPicker) {
        StudyTimePickerDialog(
            initialHour = eveningHour,
            initialMinute = eveningMinute,
            title = "রাতের রিভিউ রিমাইন্ডারের সময়",
            onDismiss = { showEveningPicker = false },
            onConfirm = { h, m ->
                showEveningPicker = false
                onUpdateDailyReminders(morningEnabled, morningHour, morningMinute, true, h, m)
            },
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "রিমাইন্ডার ও অভ্যাস",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "নিয়মিত পড়ার অভ্যাস গড়তে সময়মতো নোটিফিকেশন চালু রাখুন",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Permission Banner (Android 13+)
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "নোটিফিকেশন অনুমতি প্রয়োজন",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "পড়ার রুটিন ও টার্গেট মনে করিয়ে দিতে নোটিফিকেশন অনুমতি দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_notification_permission_button"),
                            ) {
                                Text("অনুমতি দিন")
                            }
                        }
                    }
                }
            }

            // Morning Habit Reminder Card
            item {
                DailyReminderCard(
                    icon = Icons.Rounded.WbSunny,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = "সকালের পড়ার রিমাইন্ডার",
                    subtitle = "দিনের শুরুতে পড়া শুরু করার উৎসাহ বার্তা",
                    enabled = morningEnabled,
                    hour = morningHour,
                    minute = morningMinute,
                    onToggle = { enabled ->
                        if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateDailyReminders(enabled, morningHour, morningMinute, eveningEnabled, eveningHour, eveningMinute)
                    },
                    onPickTime = { showMorningPicker = true },
                )
            }

            // Evening Review Reminder Card
            item {
                DailyReminderCard(
                    icon = Icons.Rounded.NightsStay,
                    accent = MaterialTheme.colorScheme.tertiary,
                    title = "রাতের টার্গেট রিভিউ",
                    subtitle = "ঘুমানোর আগে বাকি টার্গেট ও অগ্রগতি দেখুন",
                    enabled = eveningEnabled,
                    hour = eveningHour,
                    minute = eveningMinute,
                    onToggle = { enabled ->
                        if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateDailyReminders(morningEnabled, morningHour, morningMinute, enabled, eveningHour, eveningMinute)
                    },
                    onPickTime = { showEveningPicker = true },
                )
            }

            // Send Test Notification Button
            item {
                OutlinedButton(
                    onClick = {
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val sent = StudyReminderScheduler.sendTestNotification(context)
                            if (sent) {
                                onShowMessage("টেস্ট নোটিফিকেশন পাঠানো হয়েছে!")
                            } else {
                                onShowMessage("নোটিফিকেশন পাঠানো যায়নি। অনুমতি যাচাই করুন।")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_test_notification_button"),
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("টেস্ট নোটিফিকেশন পাঠান")
                }
            }

            // Per-routine reminders
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "রুটিনভিত্তিক রিমাইন্ডার",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            val routines = (routinesState as? UiState.Success)?.data.orEmpty()
            if (routines.isEmpty()) {
                item {
                    EmptyHintCard(
                        icon = Icons.Rounded.Schedule,
                        title = "কোনো রুটিন পাওয়া যায়নি",
                        subtitle = "রুটিন ট্যাবে পড়ার সময়সূচি যোগ করলে এখানে তার রিমাইন্ডার নিয়ন্ত্রণ করতে পারবেন।",
                    )
                }
            } else {
                items(routines, key = { "rem_r_${it.id}" }) { routine ->
                    val accent = subjectAccentColor(routine.colorKey)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${routine.subject} • ${DateUtils.formatTime12hBn(routine.startHour, routine.startMinute)}",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = routine.topic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            Switch(
                                checked = routine.reminderEnabled,
                                onCheckedChange = { enabled -> onToggleRoutineReminder(routine, enabled) },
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
private fun DailyReminderCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPickTime,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("সময়: ${DateUtils.formatTime12hBn(hour, minute)}  (পরিবর্তন করুন)")
            }
        }
    }
}
