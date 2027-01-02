package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyStudyLog
import com.example.data.NEED_PLAN_ID
import com.example.data.NTRCA_PLAN_ID
import com.example.data.NeedEnglishPlan90
import com.example.data.NtrcaStudyPlan90
import com.example.data.PlanDay
import com.example.data.PlanTaskItem
import com.example.data.SessionSource
import com.example.data.StudyPlanProgress
import com.example.data.StudyRepository
import com.example.data.StudyRoutine
import com.example.data.StudySession
import com.example.data.StudyTarget
import com.example.data.TargetPriority
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.allocateDailyTarget
import com.example.data.SubjectTimer
import com.example.data.mergeSubjectTimers
import com.example.data.moveSubjectTimer
import com.example.timer.FinishedStudy
import com.example.timer.FocusTimer
import com.example.timer.FocusTimerState
import com.example.timer.TimerMode
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StreakStats(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val activeDaysLast7: Int = 0,
)

data class SubjectBreakdown(
    val subject: String,
    val minutes: Int,
    val share: Float,
)

data class WeeklyDayProgress(
    val dayShortBn: String,
    val dateKey: String,
    val minutes: Int,
    val targetMinutes: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
)

data class WeeklySummary(
    val dateRangeLabel: String = DateUtils.currentWeekRangeLabelBn(),
    val targetMinutes: Int = 240 * 7,
    val completedMinutes: Int = 0,
    val remainingMinutes: Int = 240 * 7,
    val progressPercent: Int = 0,
    val goalMetDays: Int = 0,
    val scheduledRoutineMinutes: Int = 0,
    val days: List<WeeklyDayProgress> = emptyList(),
)

data class MonthlySummary(
    val monthKey: String = DateUtils.currentMonthKey(),
    val totalMinutes: Int = 0,
    val activeDays: Int = 0,
    val goalMetDays: Int = 0,
    val averageDailyMinutes: Int = 0,
    val consistencyPercent: Int = 0,
    val daysMap: Map<Int, DailyStudyLog> = emptyMap(),
    val subjectBreakdown: List<SubjectBreakdown> = emptyList(),
    val bestDayMinutes: Int = 0,
    val totalTargetsCompleted: Int = 0,
)

data class Plan90Summary(
    val startDateKey: String = DateUtils.todayDateKey(),
    val currentDayNumber: Int = 1,
    val completedKeys: Set<String> = emptySet(),
    val completedTasksCount: Int = 0,
    val totalTasksCount: Int = NtrcaStudyPlan90.totalTaskCount,
    val completedDaysCount: Int = 0,
    val progressPercent: Int = 0,
    val todayPlanDay: PlanDay = NtrcaStudyPlan90.allDays.first(),
    val isLoaded: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudyViewModel(
    private val repository: StudyRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val focusTimer: FocusTimer,
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(DateUtils.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    val todayDateKey: String = DateUtils.todayDateKey()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val timerState: StateFlow<FocusTimerState> = focusTimer.state

    init {
        viewModelScope.launch {
            repository.ensureProfile(currentUserId, initialDisplayName).onFailure {
                _snackbarMessage.tryEmit("প্রোফাইল প্রস্তুত করতে সমস্যা হয়েছে।")
            }
        }
        viewModelScope.launch {
            repository.ensurePlan90(currentUserId, todayDateKey).onFailure {
                Log.w(TAG, "Could not ensure 90-day study plan doc")
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiState("প্রোফাইল লোড করা যায়নি।")

    val routinesState: StateFlow<UiState<List<StudyRoutine>>> =
        repository.observeRoutines(currentUserId)
            .toUiState("রুটিন লোড করা যায়নি।")

    val todayTargetsState: StateFlow<UiState<List<StudyTarget>>> =
        repository.observeTargetsForDate(currentUserId, todayDateKey)
            .toUiState("আজকের টার্গেট লোড করা যায়নি।")

    val timersState: StateFlow<UiState<List<SubjectTimer>>> =
        repository.observeTimers(currentUserId)
            .map { mergeSubjectTimers(it) }
            .toUiState("টাইমারের তালিকা লোড করা যায়নি।")

    /** Minutes studied today for each subject name. */
    val todaySubjectMinutes: StateFlow<Map<String, Int>> =
        repository.observeSessionsForDate(currentUserId, todayDateKey)
            .map { sessions ->
                sessions.groupBy { it.subject }.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            }
            .toUiState("আজকের সেশন লোড করা যায়নি।")
            .map { (it as? UiState.Success)?.data.orEmpty() }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyMap(),
            )

    val allLogsState: StateFlow<UiState<List<DailyStudyLog>>> =
        repository.observeAllLogs(currentUserId)
            .toUiState("পড়ার লগ লোড করা যায়নি।")

    val plan90ProgressState: StateFlow<UiState<StudyPlanProgress?>> =
        repository.observePlan90(currentUserId)
            .toUiState("৯০ দিনের প্ল্যান লোড করা যায়নি।")

    val dailyTargetMinutes: StateFlow<Int> = profileState.map { state ->
        (state as? UiState.Success)?.data?.dailyTargetMinutes ?: 240
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = 240,
    )

    // The current plan day doubles as today's routine: its topics share the daily study goal.
    val plan90Summary: StateFlow<Plan90Summary> = combine(
        plan90ProgressState,
        dailyTargetMinutes,
    ) { state, dailyTarget ->
        val summary = buildPlanSummary(state, NtrcaStudyPlan90.allDays)
        val day = summary.todayPlanDay
        summary.copy(todayPlanDay = day.copy(tasks = allocateDailyTarget(day.tasks, dailyTarget)))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = Plan90Summary(startDateKey = todayDateKey),
    )

    // No document exists until the first topic is ticked (or a day is chosen), so the plan
    // waits on day 1 until the user actually starts it.
    val needPlanSummary: StateFlow<Plan90Summary> =
        repository.observePlan90(currentUserId, NEED_PLAN_ID)
            .toUiState("NEED ইংরেজি প্ল্যান লোড করা যায়নি।")
            .map { state -> buildPlanSummary(state, NeedEnglishPlan90.allDays) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = Plan90Summary(
                    startDateKey = todayDateKey,
                    totalTasksCount = NeedEnglishPlan90.totalTaskCount,
                    todayPlanDay = NeedEnglishPlan90.allDays.first(),
                ),
            )

    private fun buildPlanSummary(
        state: UiState<StudyPlanProgress?>,
        allDays: List<PlanDay>,
    ): Plan90Summary {
        val progress = (state as? UiState.Success)?.data
        val startDate = progress?.startDateKey?.takeIf { it.length == 10 } ?: todayDateKey
        val rawDay = DateUtils.daysBetweenDateKeys(startDate, todayDateKey) + 1
        val currentDay = rawDay.coerceIn(1, 90)
        val completedKeys = progress?.completedItemKeys.orEmpty().toSet()
        val totalTasks = allDays.sumOf { it.tasks.size }
        val completedTasks = allDays.sumOf { d -> d.tasks.count { completedKeys.contains(it.key) } }
        val completedDays = allDays.count { d -> d.tasks.isNotEmpty() && d.tasks.all { completedKeys.contains(it.key) } }
        val pct = ((completedTasks.toFloat() / totalTasks.coerceAtLeast(1).toFloat()) * 100f).toInt().coerceIn(0, 100)
        return Plan90Summary(
            startDateKey = startDate,
            currentDayNumber = currentDay,
            completedKeys = completedKeys,
            completedTasksCount = completedTasks,
            totalTasksCount = totalTasks,
            completedDaysCount = completedDays,
            progressPercent = pct,
            todayPlanDay = allDays.firstOrNull { it.dayNumber == currentDay } ?: allDays.first(),
            isLoaded = state is UiState.Success,
        )
    }

    val monthSessionsState: StateFlow<UiState<List<StudySession>>> =
        _selectedMonthKey.flatMapLatest { monthKey ->
            repository.observeSessionsForMonth(currentUserId, monthKey)
                .map<List<StudySession>, UiState<List<StudySession>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Error observing month sessions", root)
                    emit(UiState.Error(root.message ?: "সেশন লোড করা যায়নি।"))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val todayLog: StateFlow<DailyStudyLog?> = allLogsState.map { state ->
        (state as? UiState.Success)?.data?.firstOrNull { it.dateKey == todayDateKey }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null,
    )

    val streakStats: StateFlow<StreakStats> = allLogsState.map { state ->
        val logs = (state as? UiState.Success)?.data ?: return@map StreakStats()
        computeStreakStats(logs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = StreakStats(),
    )

    val weeklySummary: StateFlow<WeeklySummary> = combine(
        allLogsState,
        dailyTargetMinutes,
        routinesState,
    ) { logsState, dailyTarget, rState ->
        val logs = (logsState as? UiState.Success)?.data.orEmpty()
        val routines = (rState as? UiState.Success)?.data.orEmpty()
        computeWeeklySummary(logs, dailyTarget, routines)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = WeeklySummary(),
    )

    val monthlySummary: StateFlow<MonthlySummary> = combine(
        _selectedMonthKey,
        allLogsState,
        monthSessionsState,
        dailyTargetMinutes,
    ) { monthKey, logsState, sessionsState, fallbackTarget ->
        val logs = (logsState as? UiState.Success)?.data.orEmpty()
        val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
        computeMonthlySummary(monthKey, logs, sessions, fallbackTarget)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = MonthlySummary(),
    )

    private fun computeWeeklySummary(
        allLogs: List<DailyStudyLog>,
        dailyTarget: Int,
        routines: List<StudyRoutine>,
    ): WeeklySummary {
        val safeDaily = dailyTarget.coerceIn(15, 960)
        val weeklyTarget = safeDaily * 7
        val weekKeys = DateUtils.currentWeekDateKeysMonToSun()
        val todayKey = DateUtils.todayDateKey()
        val logsByDate = allLogs.associateBy { it.dateKey }

        var completedTotal = 0
        var goalMetDays = 0
        val dayItems = weekKeys.mapIndexed { idx, key ->
            val log = logsByDate[key]
            val mins = log?.totalMinutes ?: 0
            completedTotal += mins
            val targetForDay = (log?.targetMinutes?.takeIf { it >= 15 } ?: safeDaily)
            if (mins >= targetForDay) goalMetDays++
            WeeklyDayProgress(
                dayShortBn = DateUtils.bengaliWeekDaysShort.getOrElse(idx) { "" },
                dateKey = key,
                minutes = mins,
                targetMinutes = targetForDay,
                isToday = key == todayKey,
                isFuture = key > todayKey,
            )
        }

        val scheduledMinutes = routines
            .filter { it.active }
            .sumOf { it.durationMinutes * it.daysOfWeek.distinct().size }

        val pct = if (weeklyTarget > 0) ((completedTotal.toFloat() / weeklyTarget.toFloat()) * 100f).toInt().coerceIn(0, 999) else 0
        return WeeklySummary(
            dateRangeLabel = DateUtils.currentWeekRangeLabelBn(),
            targetMinutes = weeklyTarget,
            completedMinutes = completedTotal,
            remainingMinutes = (weeklyTarget - completedTotal).coerceAtLeast(0),
            progressPercent = pct,
            goalMetDays = goalMetDays,
            scheduledRoutineMinutes = scheduledMinutes,
            days = dayItems,
        )
    }

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, defaultError, root)
                emit(UiState.Error(root.message ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    private fun computeStreakStats(logs: List<DailyStudyLog>): StreakStats {
        val activeKeys = logs.filter { it.totalMinutes > 0 || it.goalMet }.map { it.dateKey }.toSet()
        if (activeKeys.isEmpty()) return StreakStats()

        // Current streak (counts today if active, otherwise starts from yesterday)
        var current = 0
        var offset = if (activeKeys.contains(DateUtils.todayDateKey())) 0 else -1
        while (offset >= -365) {
            val key = DateUtils.dateKeyForOffset(offset)
            if (activeKeys.contains(key)) {
                current++
                offset--
            } else {
                break
            }
        }

        // Last 7 days active count
        var last7 = 0
        for (d in 0 downTo -6) {
            if (activeKeys.contains(DateUtils.dateKeyForOffset(d))) last7++
        }

        // Longest streak across recorded logs
        val sortedDays = activeKeys.sorted()
        var longest = 1
        var run = 1
        val calPrev = java.util.Calendar.getInstance()
        val calCurr = java.util.Calendar.getInstance()
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        for (i in 1 until sortedDays.size) {
            val prevDate = fmt.parse(sortedDays[i - 1])
            val currDate = fmt.parse(sortedDays[i])
            if (prevDate != null && currDate != null) {
                calPrev.time = prevDate
                calCurr.time = currDate
                calPrev.add(java.util.Calendar.DAY_OF_YEAR, 1)
                val sameDay = calPrev.get(java.util.Calendar.YEAR) == calCurr.get(java.util.Calendar.YEAR) &&
                    calPrev.get(java.util.Calendar.DAY_OF_YEAR) == calCurr.get(java.util.Calendar.DAY_OF_YEAR)
                if (sameDay) {
                    run++
                    if (run > longest) longest = run
                } else {
                    run = 1
                }
            }
        }
        return StreakStats(currentStreakDays = current, longestStreakDays = longest, activeDaysLast7 = last7)
    }

    private fun computeMonthlySummary(
        monthKey: String,
        allLogs: List<DailyStudyLog>,
        monthSessions: List<StudySession>,
        fallbackTarget: Int,
    ): MonthlySummary {
        val monthLogs = allLogs.filter { it.monthKey == monthKey }
        val daysInMonth = DateUtils.daysInMonth(monthKey)
        val today = java.util.Calendar.getInstance()
        val currentMonth = DateUtils.currentMonthKey()
        val elapsedDays = when {
            monthKey == currentMonth -> today.get(java.util.Calendar.DAY_OF_MONTH).coerceIn(1, daysInMonth)
            monthKey < currentMonth -> daysInMonth
            else -> 1
        }

        val daysMap = mutableMapOf<Int, DailyStudyLog>()
        for (log in monthLogs) {
            val day = log.dateKey.takeLast(2).toIntOrNull()
            if (day != null && day in 1..daysInMonth) {
                daysMap[day] = log
            }
        }

        val totalMinutes = monthLogs.sumOf { it.totalMinutes }
        val activeDays = monthLogs.count { it.totalMinutes > 0 }
        val goalMetDays = monthLogs.count { it.goalMet || (it.totalMinutes >= (it.targetMinutes.takeIf { t -> t >= 15 } ?: fallbackTarget)) }
        val avgMinutes = if (elapsedDays > 0) totalMinutes / elapsedDays else 0
        val consistency = ((activeDays.toFloat() / elapsedDays.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val bestDay = monthLogs.maxOfOrNull { it.totalMinutes } ?: 0
        val targetsCompleted = monthLogs.sumOf { it.completedTargetsCount }

        val subjectTotals = mutableMapOf<String, Int>()
        monthSessions.forEach { session ->
            subjectTotals[session.subject] = (subjectTotals[session.subject] ?: 0) + session.durationMinutes
        }
        val sessionTotal = subjectTotals.values.sum().coerceAtLeast(1)
        val breakdown = subjectTotals.entries
            .sortedByDescending { it.value }
            .map { (subject, mins) ->
                SubjectBreakdown(
                    subject = subject,
                    minutes = mins,
                    share = mins.toFloat() / sessionTotal.toFloat(),
                )
            }

        return MonthlySummary(
            monthKey = monthKey,
            totalMinutes = totalMinutes,
            activeDays = activeDays,
            goalMetDays = goalMetDays,
            averageDailyMinutes = avgMinutes,
            consistencyPercent = consistency,
            daysMap = daysMap,
            subjectBreakdown = breakdown,
            bestDayMinutes = bestDay,
            totalTargetsCompleted = targetsCompleted,
        )
    }

    // --- Month Selector ---

    fun shiftMonth(delta: Int) {
        _selectedMonthKey.value = DateUtils.shiftMonthKey(_selectedMonthKey.value, delta)
    }

    // --- Profile & Reminder Actions ---

    fun updateProfile(displayName: String, examGoal: String, dailyTargetMinutes: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfileGoalAndTarget(currentUserId, displayName, examGoal, dailyTargetMinutes)
                .onSuccess { _snackbarMessage.tryEmit("প্রোফাইল ও দৈনিক লক্ষ্য আপডেট হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("আপডেট করা যায়নি। আবার চেষ্টা করুন।") }
            _isBusy.value = false
        }
    }

    fun updateReminders(
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        eveningEnabled: Boolean,
        eveningHour: Int,
        eveningMinute: Int,
    ) {
        viewModelScope.launch {
            repository.updateReminderSettings(
                userId = currentUserId,
                morningEnabled = morningEnabled,
                morningHour = morningHour,
                morningMinute = morningMinute,
                eveningEnabled = eveningEnabled,
                eveningHour = eveningHour,
                eveningMinute = eveningMinute,
            ).onSuccess {
                _snackbarMessage.tryEmit("রিমাইন্ডার সেটিংস সংরক্ষিত হয়েছে।")
            }.onFailure {
                _snackbarMessage.tryEmit("রিমাইন্ডার সংরক্ষণ করা যায়নি।")
            }
        }
    }

    // --- Routine Actions ---

    fun addRoutine(
        subject: String,
        topic: String,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        daysOfWeek: List<Int>,
        reminderEnabled: Boolean,
        colorKey: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addRoutine(
                userId = currentUserId,
                subject = subject,
                topic = topic,
                startHour = startHour,
                startMinute = startMinute,
                durationMinutes = durationMinutes,
                daysOfWeek = daysOfWeek,
                reminderEnabled = reminderEnabled,
                colorKey = colorKey,
            ).onSuccess { _snackbarMessage.tryEmit("নতুন পড়ার রুটিন যোগ হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("রুটিন যোগ করা যায়নি।") }
            _isBusy.value = false
        }
    }

    fun updateRoutine(
        routineId: String,
        subject: String,
        topic: String,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        daysOfWeek: List<Int>,
        reminderEnabled: Boolean,
        colorKey: String,
        active: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateRoutine(
                userId = currentUserId,
                routineId = routineId,
                subject = subject,
                topic = topic,
                startHour = startHour,
                startMinute = startMinute,
                durationMinutes = durationMinutes,
                daysOfWeek = daysOfWeek,
                reminderEnabled = reminderEnabled,
                colorKey = colorKey,
                active = active,
            ).onSuccess { _snackbarMessage.tryEmit("রুটিন আপডেট হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("রুটিন আপডেট করা যায়নি।") }
            _isBusy.value = false
        }
    }

    fun toggleRoutineReminder(routine: StudyRoutine, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRoutineReminder(currentUserId, routine.id, enabled)
                .onFailure { _snackbarMessage.tryEmit("রিমাইন্ডার পরিবর্তন করা যায়নি।") }
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            repository.deleteRoutine(currentUserId, routineId)
                .onSuccess { _snackbarMessage.tryEmit("রুটিন মুছে ফেলা হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("রুটিন মোছা যায়নি।") }
        }
    }

    fun seedStarterRoutines() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterRoutines(currentUserId)
                .onSuccess { _snackbarMessage.tryEmit("আদর্শ চাকুরী প্রস্তুতির রুটিন যোগ হয়েছে!") }
                .onFailure { _snackbarMessage.tryEmit("রুটিন তৈরি করা যায়নি।") }
            _isBusy.value = false
        }
    }

    fun toggleRoutineDoneToday(routine: StudyRoutine) {
        viewModelScope.launch {
            repository.toggleRoutineCompletedForDate(
                userId = currentUserId,
                dateKey = todayDateKey,
                routine = routine,
                dailyTargetMinutes = dailyTargetMinutes.value,
            ).onFailure {
                _snackbarMessage.tryEmit("অগ্রগতি সংরক্ষণ করা যায়নি।")
            }
        }
    }

    // --- Target Actions ---

    fun addTarget(title: String, subject: String, targetMinutes: Int, priority: TargetPriority) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addTarget(
                userId = currentUserId,
                title = title,
                subject = subject,
                dateKey = todayDateKey,
                targetMinutes = targetMinutes,
                priority = priority,
                dailyTargetMinutes = dailyTargetMinutes.value,
            ).onSuccess { _snackbarMessage.tryEmit("আজকের নতুন টার্গেট যোগ হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("টার্গেট যোগ করা যায়নি।") }
            _isBusy.value = false
        }
    }

    fun toggleTargetCompleted(target: StudyTarget) {
        viewModelScope.launch {
            repository.toggleTargetCompleted(
                userId = currentUserId,
                target = target,
                completed = !target.completed,
                dailyTargetMinutes = dailyTargetMinutes.value,
            ).onFailure {
                _snackbarMessage.tryEmit("টার্গেট আপডেট করা যায়নি।")
            }
        }
    }

    fun deleteTarget(target: StudyTarget) {
        viewModelScope.launch {
            repository.deleteTarget(currentUserId, target, dailyTargetMinutes.value)
                .onSuccess { _snackbarMessage.tryEmit("টার্গেট মুছে ফেলা হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("টার্গেট মোছা যায়নি।") }
        }
    }

    // --- Session Logging Actions ---

    fun logManualStudy(subject: String, topic: String, durationMinutes: Int, source: SessionSource = SessionSource.MANUAL) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.logStudySession(
                userId = currentUserId,
                dateKey = todayDateKey,
                subject = subject,
                topic = topic,
                durationMinutes = durationMinutes,
                source = source,
                dailyTargetMinutes = dailyTargetMinutes.value,
            ).onSuccess {
                _snackbarMessage.tryEmit("${DateUtils.formatDurationBn(durationMinutes)} পড়া সফলভাবে লগ হয়েছে!")
            }.onFailure {
                _snackbarMessage.tryEmit("পড়ার সময় লগ করা যায়নি।")
            }
            _isBusy.value = false
        }
    }

    fun deleteSession(session: StudySession) {
        viewModelScope.launch {
            repository.deleteSession(currentUserId, session, dailyTargetMinutes.value)
                .onSuccess { _snackbarMessage.tryEmit("সেশনটি মুছে ফেলা হয়েছে।") }
                .onFailure { _snackbarMessage.tryEmit("সেশন মোছা যায়নি।") }
        }
    }

    // --- 90-Day Study Plan Actions ---

    fun togglePlan90Item(item: PlanTaskItem, planId: String = NTRCA_PLAN_ID) {
        viewModelScope.launch {
            repository.togglePlan90Item(
                userId = currentUserId,
                item = item,
                dateKey = todayDateKey,
                dailyTargetMinutes = dailyTargetMinutes.value,
                planId = planId,
            ).onSuccess { completed ->
                val msg = if (completed) {
                    "সম্পন্ন হয়েছে! ${DateUtils.formatDurationCompactBn(item.estimatedMinutes)} যুক্ত হলো।"
                } else {
                    "টপিকটি আবার বাকি তালিকায় নেওয়া হয়েছে।"
                }
                _snackbarMessage.tryEmit(msg)
            }.onFailure {
                _snackbarMessage.tryEmit("৯০ দিনের প্ল্যান আপডেট করা যায়নি।")
            }
        }
    }

    fun completeAllTasksForDay(day: PlanDay, planId: String = NTRCA_PLAN_ID) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.markPlanDayCompleted(
                userId = currentUserId,
                day = day,
                dateKey = todayDateKey,
                dailyTargetMinutes = dailyTargetMinutes.value,
                planId = planId,
            ).onSuccess { added ->
                if (added > 0) {
                    _snackbarMessage.tryEmit("ডে-${DateUtils.toBengaliDigits(day.dayNumber)} এর সব টপিক সম্পন্ন হয়েছে!")
                } else {
                    _snackbarMessage.tryEmit("এই দিনের সব টপিক আগেই সম্পন্ন করা আছে।")
                }
            }.onFailure {
                _snackbarMessage.tryEmit("সম্পন্ন চিহ্নিত করা যায়নি।")
            }
            _isBusy.value = false
        }
    }

    fun setCurrentPlanDay(dayNumber: Int, planId: String = NTRCA_PLAN_ID) {
        val clamped = dayNumber.coerceIn(1, 90)
        val newStartDate = DateUtils.shiftDateKey(todayDateKey, -(clamped - 1))
        updatePlan90StartDate(newStartDate, planId)
    }

    fun updatePlan90StartDate(startDateKey: String, planId: String = NTRCA_PLAN_ID) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePlan90StartDate(currentUserId, startDateKey, planId)
                .onSuccess {
                    _snackbarMessage.tryEmit("৯০ দিনের প্ল্যানের শুরুর তারিখ আপডেট হয়েছে।")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("তারিখ পরিবর্তন করা যায়নি।")
                }
            _isBusy.value = false
        }
    }

    fun seedNtrcaDailyRoutines() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedNtrcaDailyRoutines(currentUserId)
                .onSuccess {
                    _snackbarMessage.tryEmit("৯০ দিনের প্ল্যান অনুযায়ী ৬টি দৈনিক রুটিন স্লট যোগ হয়েছে!")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("রুটিন স্লট যোগ করা যায়নি।")
                }
            _isBusy.value = false
        }
    }

    fun pushDayPlanToTargets(day: PlanDay) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.pushDayPlanToTargets(
                userId = currentUserId,
                day = day,
                dateKey = todayDateKey,
                dailyTargetMinutes = dailyTargetMinutes.value,
            ).onSuccess { count ->
                if (count > 0) {
                    _snackbarMessage.tryEmit("ডে-${DateUtils.toBengaliDigits(day.dayNumber)} এর ${DateUtils.toBengaliDigits(count)}টি টপিক আজকের টার্গেটে যোগ হয়েছে!")
                } else {
                    _snackbarMessage.tryEmit("এই দিনের টপিকগুলো আগেই আজকের টার্গেটে যোগ করা আছে।")
                }
            }.onFailure {
                _snackbarMessage.tryEmit("টার্গেটে যোগ করা যায়নি।")
            }
            _isBusy.value = false
        }
    }

    // --- Subject Timers ---

    fun saveTimer(timer: SubjectTimer) {
        val all = (timersState.value as? UiState.Success)?.data.orEmpty()
        val title = timer.title.trim()
        if (all.any { it.id != timer.id && it.title.equals(title, ignoreCase = true) }) {
            _snackbarMessage.tryEmit("এই নামে একটি টাইমার আগেই আছে (লুকানো তালিকাও দেখুন)।")
            return
        }
        val isNew = timer.id.isBlank()
        val position = if (isNew) (all.maxOfOrNull { it.position } ?: -1) + 1 else timer.position
        saveTimers(
            listOf(timer.copy(title = title, position = position)),
            if (isNew) "নতুন টাইমার যোগ হয়েছে।" else "টাইমার আপডেট হয়েছে।",
        )
    }

    fun setTimerHidden(timer: SubjectTimer, hidden: Boolean) =
        saveTimers(listOf(timer.copy(hidden = hidden)))

    fun moveTimer(timer: SubjectTimer, step: Int) {
        val all = (timersState.value as? UiState.Success)?.data ?: return
        val changed = moveSubjectTimer(all, timer.id, step)
        if (changed.isNotEmpty()) saveTimers(changed)
    }

    private fun saveTimers(timers: List<SubjectTimer>, successMessage: String? = null) {
        viewModelScope.launch {
            repository.saveTimers(currentUserId, timers)
                .onSuccess { successMessage?.let { _snackbarMessage.tryEmit(it) } }
                .onFailure { _snackbarMessage.tryEmit("টাইমার সংরক্ষণ করা যায়নি।") }
        }
    }

    // --- Focus Timer ---

    /** Opens the timer for a subject, unless another subject is still being timed. */
    fun selectTimer(timer: SubjectTimer) {
        val current = timerState.value
        if (current.isIdle) {
            focusTimer.configure(subject = timer.title, colorKey = timer.colorKey)
        } else if (current.subject != timer.title) {
            _snackbarMessage.tryEmit("আগে ${current.subject} এর টাইমারটি শেষ বা রিসেট করুন।")
        }
    }

    fun configureTimer(mode: TimerMode, minutes: Int) = focusTimer.configure(mode = mode, minutes = minutes)

    fun toggleTimerRunning() = if (timerState.value.isRunning) focusTimer.pause() else focusTimer.start()

    fun resetTimer() = focusTimer.reset()

    fun finishAndLogTimer() {
        val done = focusTimer.finish() ?: return
        viewModelScope.launch { logFinishedStudy(done, loadedDailyTarget()) }
    }

    /** Logs a countdown once it runs out, including one that ended while the app was closed. */
    suspend fun watchTimer() {
        timerState.collectLatest { state ->
            val endsAt = state.endsAt ?: return@collectLatest
            // Check the clock every second: delay() stands still while the device sleeps
            while (System.currentTimeMillis() < endsAt) delay(1000L)
            // Wait for the profile first, so the timer is only cleared when it can be logged
            val dailyTarget = loadedDailyTarget()
            val done = focusTimer.takeIfDue() ?: return@collectLatest
            viewModelScope.launch { logFinishedStudy(done, dailyTarget) }
        }
    }

    private suspend fun loadedDailyTarget(): Int {
        val state = profileState.first { it !is UiState.Loading }
        return (state as? UiState.Success)?.data?.dailyTargetMinutes ?: 240
    }

    private suspend fun logFinishedStudy(done: FinishedStudy, dailyTarget: Int) {
        repository.logStudySession(
            userId = currentUserId,
            dateKey = DateUtils.dateKeyOf(done.endedAt),
            subject = done.subject,
            topic = "ফোকাস স্টাডি সেশন",
            durationMinutes = done.minutes,
            source = SessionSource.TIMER,
            dailyTargetMinutes = dailyTarget,
        ).onSuccess {
            _snackbarMessage.tryEmit("${done.subject}: ${DateUtils.formatDurationBn(done.minutes)} পড়া লগ হয়েছে!")
        }.onFailure {
            _snackbarMessage.tryEmit("পড়ার সময় লগ করা যায়নি।")
        }
    }

    private companion object {
        const val TAG = "StudyVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
