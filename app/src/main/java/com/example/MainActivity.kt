package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.NEED_PLAN_ID
import com.example.data.SessionSource
import com.example.data.StudyRepository
import com.example.data.StudyRoutine
import com.example.data.SubjectTimer
import com.example.data.UiState
import com.example.reminders.StudyReminderScheduler
import com.example.timer.FocusTimer
import com.example.ui.components.AddEditRoutineDialog
import com.example.ui.components.AddTargetDialog
import com.example.ui.components.EditTimerDialog
import com.example.ui.components.FocusTimerBottomSheet
import com.example.ui.components.ProfileSettingsDialog
import com.example.ui.components.QuickLogStudyDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ProstutiTheme
import com.example.util.DateUtils
import com.example.viewmodel.StudyViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TODAY(R.string.nav_today, Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday, "nav_today"),
    ROUTINE(R.string.nav_routine, Icons.Rounded.Schedule, Icons.Outlined.Schedule, "nav_routine"),
    TIMER(R.string.nav_timer, Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_timer"),
    STATS(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    REMINDERS(R.string.nav_reminders, Icons.Rounded.Notifications, Icons.Outlined.Notifications, "nav_reminders"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        StudyReminderScheduler.ensureNotificationChannel(this)
        setContent {
            ProstutiTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    if (!isFirebaseReady) {
        FirebaseConfigMissingScreen()
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            ProstutiAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun FirebaseConfigMissingScreen() {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "ফায়ারবেস কনফিগারেশন অনুপস্থিত",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Firebase কনফিগারেশন পাওয়া যায়নি",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "এই APK-তে app/google-services.json ফাইলটি যুক্ত করা হয়নি। GitHub-এ ফাইলটি যোগ করে অথবা GOOGLE_SERVICES_JSON Secret সেট করে পুনরায় APK বিল্ড করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProstutiAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var activeDateKey by remember { mutableStateOf(DateUtils.todayDateKey()) }
    val viewModel: StudyViewModel = viewModel(
        key = "$currentUserId-$activeDateKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudyViewModel(
                    repository = StudyRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    focusTimer = FocusTimer.get(app).apply { bindUser(currentUserId) },
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()
    val targetsState by viewModel.todayTargetsState.collectAsStateWithLifecycle()
    val todayLog by viewModel.todayLog.collectAsStateWithLifecycle()
    val dailyTargetMinutes by viewModel.dailyTargetMinutes.collectAsStateWithLifecycle()
    val streakStats by viewModel.streakStats.collectAsStateWithLifecycle()
    val weeklySummary by viewModel.weeklySummary.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val monthSessionsState by viewModel.monthSessionsState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val timersState by viewModel.timersState.collectAsStateWithLifecycle()
    val subjectMinutes by viewModel.todaySubjectMinutes.collectAsStateWithLifecycle()
    val plan90Summary by viewModel.plan90Summary.collectAsStateWithLifecycle()
    val needPlanSummary by viewModel.needPlanSummary.collectAsStateWithLifecycle()

    // If the app was left open overnight, move on to the new day (and its plan day) when it returns
    LifecycleResumeEffect(viewModel) {
        activeDateKey = DateUtils.todayDateKey()
        onPauseOrDispose { }
    }

    val profile = (profileState as? UiState.Success)?.data

    var currentTab by remember {
        mutableStateOf(if (viewModel.timerState.value.isIdle) AppTab.TODAY else AppTab.TIMER)
    }
    var editingTimer by remember { mutableStateOf<SubjectTimer?>(null) }
    var showAddRoutineDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<StudyRoutine?>(null) }
    var showAddTargetDialog by remember { mutableStateOf(false) }
    var showQuickLogDialog by remember { mutableStateOf(false) }
    var showFocusTimer by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    // Back button returns to Today tab from secondary tabs
    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    // Listen to one-shot snackbar feedback
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Log a finished countdown, including one that ended while the app was closed
    LaunchedEffect(viewModel) { viewModel.watchTimer() }

    // Keep Android AlarmManager daily reminders synced with user profile settings
    LaunchedEffect(
        profile?.reminderEnabled,
        profile?.reminderHour,
        profile?.reminderMinute,
        profile?.eveningReminderEnabled,
        profile?.eveningReminderHour,
        profile?.eveningReminderMinute,
    ) {
        profile?.let { p ->
            StudyReminderScheduler.syncDailyReminders(
                context = context,
                morningEnabled = p.reminderEnabled,
                morningHour = p.reminderHour,
                morningMinute = p.reminderMinute,
                eveningEnabled = p.eveningReminderEnabled,
                eveningHour = p.eveningReminderHour,
                eveningMinute = p.eveningReminderMinute,
            )
        }
    }

    // Keep per-routine notifications synced with Firestore routines
    LaunchedEffect(routinesState) {
        val routines = (routinesState as? UiState.Success)?.data ?: return@LaunchedEffect
        StudyReminderScheduler.syncRoutineReminders(context, routines)
    }

    // Dialogs & Sheets
    if (showAddRoutineDialog || editingRoutine != null) {
        val target = editingRoutine
        AddEditRoutineDialog(
            existing = target,
            onDismiss = {
                showAddRoutineDialog = false
                editingRoutine = null
            },
            onSave = { subject, topic, startHour, startMinute, durationMinutes, days, remEnabled, colorKey ->
                if (target == null) {
                    viewModel.addRoutine(subject, topic, startHour, startMinute, durationMinutes, days, remEnabled, colorKey)
                } else {
                    viewModel.updateRoutine(target.id, subject, topic, startHour, startMinute, durationMinutes, days, remEnabled, colorKey, target.active)
                }
                showAddRoutineDialog = false
                editingRoutine = null
            },
        )
    }

    if (showAddTargetDialog) {
        AddTargetDialog(
            onDismiss = { showAddTargetDialog = false },
            onAdd = { title, subject, minutes, priority ->
                viewModel.addTarget(title, subject, minutes, priority)
                showAddTargetDialog = false
            },
        )
    }

    if (showQuickLogDialog) {
        QuickLogStudyDialog(
            onDismiss = { showQuickLogDialog = false },
            onLog = { subject, topic, minutes ->
                viewModel.logManualStudy(subject, topic, minutes, SessionSource.MANUAL)
                showQuickLogDialog = false
            },
        )
    }

    if (showFocusTimer) {
        FocusTimerBottomSheet(
            timerState = timerState,
            onDismiss = { showFocusTimer = false },
            onConfigure = { mode, minutes -> viewModel.configureTimer(mode, minutes) },
            onToggleRunning = { viewModel.toggleTimerRunning() },
            onReset = { viewModel.resetTimer() },
            onFinish = {
                viewModel.finishAndLogTimer()
                showFocusTimer = false
            },
        )
    }

    editingTimer?.let { timer ->
        EditTimerDialog(
            timer = timer,
            onDismiss = { editingTimer = null },
            onSave = {
                viewModel.saveTimer(it)
                editingTimer = null
            },
        )
    }

    if (showProfileDialog) {
        ProfileSettingsDialog(
            profile = profile,
            email = userEmail,
            onDismiss = { showProfileDialog = false },
            onSave = { name, goal, dailyMins ->
                viewModel.updateProfile(name, goal, dailyMins)
                showProfileDialog = false
            },
            onSignOut = {
                showProfileDialog = false
                StudyReminderScheduler.cancelAllReminders(context)
                FocusTimer.get(context).clear()
                signOutUser(credentialManager, scope)
            },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("profile_settings_button"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "প্রোফাইল ও সেটিংস",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(4.dp),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val fab: Triple<String, String, () -> Unit>? = when (currentTab) {
                    AppTab.TODAY -> Triple("fab_add_target", "নতুন টার্গেট যোগ করুন") { showAddTargetDialog = true }
                    AppTab.ROUTINE -> Triple("fab_add_routine", "নতুন রুটিন যোগ করুন") { showAddRoutineDialog = true }
                    AppTab.TIMER -> Triple("fab_add_timer", "নতুন টাইমার যোগ করুন") { editingTimer = SubjectTimer() }
                    else -> null
                }
                fab?.let { (tag, label, onClick) ->
                    FloatingActionButton(
                        onClick = onClick,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag(tag),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = label)
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.TODAY -> TodayScreen(
                        profile = profile,
                        routinesState = routinesState,
                        targetsState = targetsState,
                        todayLog = todayLog,
                        streakStats = streakStats,
                        weeklySummary = weeklySummary,
                        monthlySummary = monthlySummary,
                        plan90Summary = plan90Summary,
                        onOpenTimer = { currentTab = AppTab.TIMER },
                        onOpenQuickLog = { showQuickLogDialog = true },
                        onOpenAddTarget = { showAddTargetDialog = true },
                        onToggleRoutineDone = { viewModel.toggleRoutineDoneToday(it) },
                        onToggleTargetDone = { viewModel.toggleTargetCompleted(it) },
                        onDeleteTarget = { viewModel.deleteTarget(it) },
                        onTogglePlanTask = { viewModel.togglePlan90Item(it) },
                        onCompleteAllTodayPlan = { viewModel.completeAllTasksForDay(it) },
                        onNavigateToRoutine = { currentTab = AppTab.ROUTINE },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.ROUTINE -> RoutineScreen(
                        routinesState = routinesState,
                        plan90Summary = plan90Summary,
                        needPlanSummary = needPlanSummary,
                        onEditRoutine = { editingRoutine = it },
                        onDeleteRoutine = { viewModel.deleteRoutine(it.id) },
                        onToggleReminder = { routine, enabled -> viewModel.toggleRoutineReminder(routine, enabled) },
                        onSeedStarters = { viewModel.seedStarterRoutines() },
                        onAddRoutine = { showAddRoutineDialog = true },
                        onTogglePlanTask = { viewModel.togglePlan90Item(it) },
                        onCompleteAllPlanDay = { viewModel.completeAllTasksForDay(it) },
                        onPushPlanDayToTargets = { viewModel.pushDayPlanToTargets(it) },
                        onSetCurrentPlanDay = { viewModel.setCurrentPlanDay(it) },
                        onSeedNtrcaRoutines = { viewModel.seedNtrcaDailyRoutines() },
                        onToggleNeedTask = { viewModel.togglePlan90Item(it, NEED_PLAN_ID) },
                        onCompleteAllNeedDay = { viewModel.completeAllTasksForDay(it, NEED_PLAN_ID) },
                        onSetCurrentNeedDay = { viewModel.setCurrentPlanDay(it, NEED_PLAN_ID) },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.TIMER -> TimerScreen(
                        timersState = timersState,
                        timerState = timerState,
                        subjectMinutes = subjectMinutes,
                        onOpen = {
                            viewModel.selectTimer(it)
                            showFocusTimer = true
                        },
                        onResumeActive = { showFocusTimer = true },
                        onEdit = { editingTimer = it },
                        onMove = { timer, step -> viewModel.moveTimer(timer, step) },
                        onSetHidden = { timer, hidden -> viewModel.setTimerHidden(timer, hidden) },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.STATS -> StatsScreen(
                        selectedMonthKey = selectedMonthKey,
                        dailyTargetMinutes = dailyTargetMinutes,
                        weeklySummary = weeklySummary,
                        monthlySummary = monthlySummary,
                        streakStats = streakStats,
                        monthSessionsState = monthSessionsState,
                        onPrevMonth = { viewModel.shiftMonth(-1) },
                        onNextMonth = { viewModel.shiftMonth(1) },
                        onDeleteSession = { viewModel.deleteSession(it) },
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.REMINDERS -> RemindersScreen(
                        profile = profile,
                        routinesState = routinesState,
                        onUpdateDailyReminders = { mEn, mH, mM, eEn, eH, eM ->
                            viewModel.updateReminders(mEn, mH, mM, eEn, eH, eM)
                        },
                        onToggleRoutineReminder = { routine, enabled ->
                            viewModel.toggleRoutineReminder(routine, enabled)
                        },
                        onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
