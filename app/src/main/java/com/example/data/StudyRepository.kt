package com.example.data

import com.example.util.DateUtils
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    // Ticks and logs read a document, then write it back. Running them one at a time keeps two
    // quick taps from both starting at the same old value and losing one of the changes.
    private val progressMutex = Mutex()

    /**
     * Runs [prepareWrite] alone, then waits for the server outside the lock. The local cache already
     * holds the write once it is started, so the next caller sees it, and being offline (when the
     * server never answers) does not block later changes.
     */
    private suspend fun writeProgress(prepareWrite: suspend () -> Task<Void>?) {
        progressMutex.withLock { prepareWrite() }?.await()
    }

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারীকে অবশ্যই Google দিয়ে সাইন ইন করতে হবে।")
        check(uid == expectedUserId) { "সাইন ইন করা অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
        return uid
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)

    private fun routinesCol(userId: String) = userDoc(userId).collection("routines")

    private fun targetsCol(userId: String) = userDoc(userId).collection("targets")

    private fun logsCol(userId: String) = userDoc(userId).collection("logs")

    private fun sessionsCol(userId: String) = userDoc(userId).collection("sessions")

    private fun timersCol(userId: String) = userDoc(userId).collection("timers")

    private fun studyPlansCol(userId: String) = userDoc(userId).collection("study_plans")

    // --- Real-time Streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, userId) },
        )
    }

    fun observeRoutines(userId: String): Flow<List<StudyRoutine>> = flow {
        val path = "users/$userId/routines"
        emitAll(
            routinesCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyRoutine::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy({ it.startHour }, { it.startMinute }))
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observeTargetsForDate(userId: String, dateKey: String): Flow<List<StudyTarget>> = flow {
        val path = "users/$userId/targets"
        emitAll(
            targetsCol(userId)
                .whereEqualTo("dateKey", dateKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyTarget::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareBy<StudyTarget> { it.completed }
                            .thenBy { priorityOrder(it.priority) },
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observeAllLogs(userId: String): Flow<List<DailyStudyLog>> = flow {
        val path = "users/$userId/logs"
        emitAll(
            logsCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyStudyLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.dateKey }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observeSessionsForMonth(userId: String, monthKey: String): Flow<List<StudySession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            sessionsCol(userId)
                .whereEqualTo("monthKey", monthKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observeSessionsForDate(userId: String, dateKey: String): Flow<List<StudySession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            sessionsCol(userId)
                .whereEqualTo("dateKey", dateKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observeTimers(userId: String): Flow<List<SubjectTimer>> = flow {
        val path = "users/$userId/timers"
        emitAll(
            timersCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SubjectTimer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, userId) },
        )
    }

    fun observePlan90(userId: String, planId: String = NTRCA_PLAN_ID): Flow<StudyPlanProgress?> = flow {
        val path = "users/$userId/study_plans/$planId"
        emitAll(
            studyPlansCol(userId).document(planId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudyPlanProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, userId) },
        )
    }

    private fun logFlowErrorAndRethrow(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUserId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUserId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    private fun priorityOrder(priority: String): Int = when (priority) {
        TargetPriority.HIGH.name -> 0
        TargetPriority.MEDIUM.name -> 1
        else -> 2
    }

    // --- Profile Mutations ---

    suspend fun ensureProfile(userId: String, rawDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = rawDisplayName.trim().ifBlank { "প্রস্তুতি শিক্ষার্থী" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "examGoal" to "বিসিএস (BCS)",
                    "dailyTargetMinutes" to 240,
                    "reminderEnabled" to true,
                    "reminderHour" to 7,
                    "reminderMinute" to 0,
                    "eveningReminderEnabled" to true,
                    "eveningReminderHour" to 21,
                    "eveningReminderMinute" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileGoalAndTarget(
        userId: String,
        displayName: String,
        examGoal: String,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifBlank { "শিক্ষার্থী" }.take(80)
            val safeGoal = examGoal.trim().take(80)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            userDoc(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "examGoal" to safeGoal,
                    "dailyTargetMinutes" to safeTarget,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReminderSettings(
        userId: String,
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        eveningEnabled: Boolean,
        eveningHour: Int,
        eveningMinute: Int,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).update(
                mapOf(
                    "reminderEnabled" to morningEnabled,
                    "reminderHour" to morningHour.coerceIn(0, 23),
                    "reminderMinute" to morningMinute.coerceIn(0, 59),
                    "eveningReminderEnabled" to eveningEnabled,
                    "eveningReminderHour" to eveningHour.coerceIn(0, 23),
                    "eveningReminderMinute" to eveningMinute.coerceIn(0, 59),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Routine Mutations ---

    suspend fun addRoutine(
        userId: String,
        subject: String,
        topic: String,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        daysOfWeek: List<Int>,
        reminderEnabled: Boolean,
        colorKey: String,
    ): Result<Unit> {
        var path = "users/$userId/routines"
        return try {
            val uid = requireUserId(userId)
            val cleanSubject = subject.trim().take(60)
            val cleanTopic = topic.trim().take(120)
            require(cleanSubject.isNotEmpty()) { "বিষয় নির্বাচন করুন।" }
            require(cleanTopic.isNotEmpty()) { "পড়ার টপিক লিখুন।" }
            val safeDays = daysOfWeek.filter { it in 1..7 }.distinct().sorted().ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
            val safeColor = if (colorKey in listOf("teal", "amber", "indigo", "coral", "sage", "plum")) colorKey else "teal"
            val docRef = routinesCol(uid).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to cleanSubject,
                    "topic" to cleanTopic,
                    "startHour" to startHour.coerceIn(0, 23),
                    "startMinute" to startMinute.coerceIn(0, 59),
                    "durationMinutes" to durationMinutes.coerceIn(10, 480),
                    "daysOfWeek" to safeDays,
                    "reminderEnabled" to reminderEnabled,
                    "colorKey" to safeColor,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoutine(
        userId: String,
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
    ): Result<Unit> {
        val path = "users/$userId/routines/$routineId"
        return try {
            val uid = requireUserId(userId)
            require(routineId.isNotBlank())
            val cleanSubject = subject.trim().take(60)
            val cleanTopic = topic.trim().take(120)
            require(cleanSubject.isNotEmpty() && cleanTopic.isNotEmpty())
            val safeDays = daysOfWeek.filter { it in 1..7 }.distinct().sorted().ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
            val safeColor = if (colorKey in listOf("teal", "amber", "indigo", "coral", "sage", "plum")) colorKey else "teal"
            routinesCol(uid).document(routineId).update(
                mapOf(
                    "subject" to cleanSubject,
                    "topic" to cleanTopic,
                    "startHour" to startHour.coerceIn(0, 23),
                    "startMinute" to startMinute.coerceIn(0, 59),
                    "durationMinutes" to durationMinutes.coerceIn(10, 480),
                    "daysOfWeek" to safeDays,
                    "reminderEnabled" to reminderEnabled,
                    "colorKey" to safeColor,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineReminder(userId: String, routineId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId/routines/$routineId"
        return try {
            val uid = requireUserId(userId)
            routinesCol(uid).document(routineId).update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(userId: String, routineId: String): Result<Unit> {
        val path = "users/$userId/routines/$routineId"
        return try {
            val uid = requireUserId(userId)
            routinesCol(uid).document(routineId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterRoutines(userId: String): Result<Unit> {
        val path = "users/$userId/routines"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            val starters = listOf(
                Triple("বাংলা", "ব্যাকরণ, সন্ধি ও সাহিত্য রিভিশন", Triple(6, 30, 60)),
                Triple("ইংরেজি", "Vocabulary, Grammar ও Reading", Triple(8, 0, 60)),
                Triple("গণিত", "পাটিগণিত ও শর্টকাট প্র্যাকটিস", Triple(16, 0, 60)),
                Triple("সাধারণ জ্ঞান", "বাংলাদেশ ও আন্তর্জাতিক বিষয়াবলি", Triple(19, 30, 45)),
                Triple("মডেল টেস্ট", "দৈনিক ২৫টি MCQ ও ভুল বিশ্লেষণ", Triple(21, 0, 30)),
            )
            starters.forEach { (subject, topic, timing) ->
                val ref = routinesCol(uid).document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "subject" to subject,
                        "topic" to topic,
                        "startHour" to timing.first,
                        "startMinute" to timing.second,
                        "durationMinutes" to timing.third,
                        "daysOfWeek" to listOf(1, 2, 3, 4, 5, 6, 7),
                        "reminderEnabled" to true,
                        "colorKey" to StudyCatalog.colorKeyForSubject(subject),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Timer Mutations ---

    /** Creates or updates timers together. A blank id is a new timer; no createdAt means not stored yet. */
    suspend fun saveTimers(userId: String, timers: List<SubjectTimer>): Result<Unit> {
        val path = "users/$userId/timers"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            timers.forEach { timer ->
                val title = timer.title.trim().take(60)
                require(title.isNotEmpty()) { "বিষয়ের নাম লিখুন।" }
                val fields = mapOf(
                    "title" to title,
                    "colorKey" to if (timer.colorKey in StudyCatalog.colorKeys) timer.colorKey else "teal",
                    "position" to timer.position.coerceIn(0, 1000),
                    "hidden" to timer.hidden,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val ref = if (timer.id.isBlank()) timersCol(uid).document() else timersCol(uid).document(timer.id)
                if (timer.createdAt == null) {
                    batch.set(ref, fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                } else {
                    batch.update(ref, fields)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Target Mutations ---

    suspend fun addTarget(
        userId: String,
        title: String,
        subject: String,
        dateKey: String,
        targetMinutes: Int,
        priority: TargetPriority,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        var path = "users/$userId/targets"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            val cleanSubject = subject.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "টার্গেটের নাম লিখুন।" }
            require(cleanSubject.isNotEmpty()) { "বিষয় নির্বাচন করুন।" }
            val targetRef = targetsCol(uid).document()
            path = targetRef.path
            targetRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "dateKey" to dateKey,
                    "targetMinutes" to targetMinutes.coerceIn(5, 720),
                    "completedMinutes" to 0,
                    "completed" to false,
                    "priority" to priority.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            syncTargetCountsIntoLog(uid, dateKey, dailyTargetMinutes)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTargetCompleted(
        userId: String,
        target: StudyTarget,
        completed: Boolean,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId/targets/${target.id}"
        return try {
            val uid = requireUserId(userId)
            val completedMins = if (completed) target.targetMinutes.coerceIn(0, 1440) else 0
            targetsCol(uid).document(target.id).update(
                mapOf(
                    "completed" to completed,
                    "completedMinutes" to completedMins,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            syncTargetCountsIntoLog(uid, target.dateKey, dailyTargetMinutes)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTarget(
        userId: String,
        target: StudyTarget,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId/targets/${target.id}"
        return try {
            val uid = requireUserId(userId)
            targetsCol(uid).document(target.id).delete().await()
            syncTargetCountsIntoLog(uid, target.dateKey, dailyTargetMinutes)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Progress Logging & Sessions ---

    suspend fun toggleRoutineCompletedForDate(
        userId: String,
        dateKey: String,
        routine: StudyRoutine,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId/logs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            val monthKey = DateUtils.monthKeyFromDateKey(dateKey)
            val logRef = logsCol(uid).document(dateKey)
            writeProgress {
                val snapshot = logRef.get().await()
                val batch = db.batch()
                // One fixed session per routine and day, so un-ticking can find exactly what was logged.
                val sessionRef = sessionsCol(uid).document("routine_${dateKey}_${routine.id}")
                if (!snapshot.exists()) {
                    val newMinutes = routine.durationMinutes.coerceIn(0, 1440)
                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "totalMinutes" to newMinutes,
                            "targetMinutes" to safeTarget,
                            "completedRoutineIds" to listOf(routine.id),
                            "completedTargetsCount" to 0,
                            "totalTargetsCount" to 0,
                            "goalMet" to (newMinutes >= safeTarget),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    batch.set(
                        sessionRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "subject" to routine.subject.take(60),
                            "topic" to routine.topic.take(120),
                            "durationMinutes" to routine.durationMinutes.coerceIn(1, 600),
                            "source" to SessionSource.ROUTINE.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val current = snapshot.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                    val currentIds = current.completedRoutineIds.toMutableList()
                    val isNowCompleted = if (currentIds.contains(routine.id)) {
                        currentIds.remove(routine.id)
                        false
                    } else {
                        if (currentIds.size < 50) currentIds.add(routine.id)
                        true
                    }
                    val updatedMinutes = if (isNowCompleted) {
                        (current.totalMinutes + routine.durationMinutes).coerceIn(0, 1440)
                    } else {
                        // The session may already be deleted from the stats screen, minutes included.
                        val logged = findRoutineSession(uid, dateKey, routine, sessionRef.id)
                        if (logged != null) batch.delete(sessionsCol(uid).document(logged.id))
                        (current.totalMinutes - (logged?.durationMinutes ?: 0)).coerceIn(0, 1440)
                    }
                    batch.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to updatedMinutes,
                            "targetMinutes" to safeTarget,
                            "completedRoutineIds" to currentIds,
                            "goalMet" to (updatedMinutes >= safeTarget),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    if (isNowCompleted) {
                        batch.set(
                            sessionRef,
                            mapOf(
                                "userId" to uid,
                                "dateKey" to dateKey,
                                "monthKey" to monthKey,
                                "subject" to routine.subject.take(60),
                                "topic" to routine.topic.take(120),
                                "durationMinutes" to routine.durationMinutes.coerceIn(1, 600),
                                "source" to SessionSource.ROUTINE.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                }
                batch.commit()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun findRoutineSession(
        userId: String,
        dateKey: String,
        routine: StudyRoutine,
        sessionId: String,
    ): StudySession? {
        val sessions = sessionsCol(userId).whereEqualTo("dateKey", dateKey).get().await()
            .toObjects(StudySession::class.java)
        // Sessions logged by older app versions have random ids, so match those by content.
        return sessions.firstOrNull { it.id == sessionId }
            ?: sessions.firstOrNull {
                it.source == SessionSource.ROUTINE.name &&
                    it.subject == routine.subject.take(60) &&
                    it.topic == routine.topic.take(120)
            }
    }

    suspend fun logStudySession(
        userId: String,
        dateKey: String,
        subject: String,
        topic: String,
        durationMinutes: Int,
        source: SessionSource,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId/sessions"
        return try {
            val uid = requireUserId(userId)
            val cleanSubject = subject.trim().take(60).ifEmpty { "সাধারণ জ্ঞান" }
            val cleanTopic = topic.trim().take(120)
            val safeDuration = durationMinutes.coerceIn(1, 600)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            val monthKey = DateUtils.monthKeyFromDateKey(dateKey)

            val logRef = logsCol(uid).document(dateKey)
            writeProgress {
                val snapshot = logRef.get().await()
                val batch = db.batch()

                val sessionRef = sessionsCol(uid).document()
                batch.set(
                    sessionRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "monthKey" to monthKey,
                        "subject" to cleanSubject,
                        "topic" to cleanTopic,
                        "durationMinutes" to safeDuration,
                        "source" to source.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                if (!snapshot.exists()) {
                    val totalMins = safeDuration.coerceIn(0, 1440)
                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "totalMinutes" to totalMins,
                            "targetMinutes" to safeTarget,
                            "completedRoutineIds" to emptyList<String>(),
                            "completedTargetsCount" to 0,
                            "totalTargetsCount" to 0,
                            "goalMet" to (totalMins >= safeTarget),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val current = snapshot.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                    val updatedTotal = (current.totalMinutes + safeDuration).coerceIn(0, 1440)
                    batch.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to updatedTotal,
                            "targetMinutes" to safeTarget,
                            "goalMet" to (updatedTotal >= safeTarget),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(
        userId: String,
        session: StudySession,
        dailyTargetMinutes: Int,
    ): Result<Unit> {
        val path = "users/$userId/sessions/${session.id}"
        return try {
            val uid = requireUserId(userId)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            val logRef = logsCol(uid).document(session.dateKey)
            writeProgress {
                val logSnap = logRef.get().await()
                val batch = db.batch()
                batch.delete(sessionsCol(uid).document(session.id))
                if (logSnap.exists()) {
                    val current = logSnap.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                    val updatedTotal = (current.totalMinutes - session.durationMinutes).coerceIn(0, 1440)
                    batch.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to updatedTotal,
                            "targetMinutes" to safeTarget,
                            "goalMet" to (updatedTotal >= safeTarget),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncTargetCountsIntoLog(
        userId: String,
        dateKey: String,
        dailyTargetMinutes: Int,
    ) {
        val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
        writeProgress {
            val targetsSnap = targetsCol(userId).whereEqualTo("dateKey", dateKey).get().await()
            val allTargets = targetsSnap.toObjects(StudyTarget::class.java)
            val totalCount = allTargets.size.coerceIn(0, 100)
            val doneCount = allTargets.count { it.completed }.coerceIn(0, 100)
            val logRef = logsCol(userId).document(dateKey)
            val logSnap = logRef.get().await()
            if (!logSnap.exists()) {
                logRef.set(
                    mapOf(
                        "userId" to userId,
                        "dateKey" to dateKey,
                        "monthKey" to DateUtils.monthKeyFromDateKey(dateKey),
                        "totalMinutes" to 0,
                        "targetMinutes" to safeTarget,
                        "completedRoutineIds" to emptyList<String>(),
                        "completedTargetsCount" to doneCount,
                        "totalTargetsCount" to totalCount,
                        "goalMet" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val current = logSnap.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                logRef.update(
                    mapOf(
                        "completedTargetsCount" to doneCount,
                        "totalTargetsCount" to totalCount,
                        "targetMinutes" to safeTarget,
                        "goalMet" to (current.totalMinutes >= safeTarget),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
        }
    }

    // --- 90-Day Structured Study Plan Mutations ---

    suspend fun ensurePlan90(userId: String, startDateKey: String, planId: String = NTRCA_PLAN_ID): Result<Unit> {
        val path = "users/$userId/study_plans/$planId"
        return try {
            val uid = requireUserId(userId)
            val docRef = studyPlansCol(uid).document(planId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "planId" to planId,
                        "active" to true,
                        "startDateKey" to startDateKey,
                        "completedItemKeys" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlan90StartDate(
        userId: String,
        startDateKey: String,
        planId: String = NTRCA_PLAN_ID,
    ): Result<Unit> {
        val path = "users/$userId/study_plans/$planId"
        return try {
            val uid = requireUserId(userId)
            val docRef = studyPlansCol(uid).document(planId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "planId" to planId,
                        "active" to true,
                        "startDateKey" to startDateKey,
                        "completedItemKeys" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "startDateKey" to startDateKey,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePlan90Item(
        userId: String,
        item: PlanTaskItem,
        dateKey: String,
        dailyTargetMinutes: Int,
        planId: String = NTRCA_PLAN_ID,
    ): Result<Boolean> {
        val path = "users/$userId/study_plans/$planId"
        return try {
            val uid = requireUserId(userId)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            val safeMinutes = item.estimatedMinutes.coerceIn(1, 600)
            val monthKey = DateUtils.monthKeyFromDateKey(dateKey)
            val planRef = studyPlansCol(uid).document(planId)
            val logRef = logsCol(uid).document(dateKey)
            var nowCompleted = true
            writeProgress {
                val planSnap = planRef.get().await()
                val logSnap = logRef.get().await()

                val batch = db.batch()
                val topicSummary = buildString {
                    append(item.topic)
                    if (item.pages.isNotBlank()) {
                        append(" (পৃ. ")
                        append(item.pages)
                        append(")")
                    }
                }.take(120)
                // Minutes recorded today for this topic, removed again if it is un-ticked.
                // The daily goal may have changed since, so use what was logged, not the current share.
                var minutesToRemove = 0
                if (!planSnap.exists()) {
                    batch.set(
                        planRef,
                        mapOf(
                            "userId" to uid,
                            "planId" to planId,
                            "active" to true,
                            "startDateKey" to dateKey,
                            "completedItemKeys" to listOf(item.key),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val current = planSnap.toObject(StudyPlanProgress::class.java) ?: StudyPlanProgress()
                    val keys = current.completedItemKeys.toMutableList()
                    nowCompleted = if (keys.contains(item.key)) {
                        keys.remove(item.key)
                        false
                    } else {
                        if (keys.size < 500) keys.add(item.key)
                        true
                    }
                    batch.update(
                        planRef,
                        mapOf(
                            "completedItemKeys" to keys,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                if (!nowCompleted) {
                    val loggedSession = sessionsCol(uid).whereEqualTo("dateKey", dateKey).get().await()
                        .toObjects(StudySession::class.java)
                        .filter {
                            it.source == SessionSource.ROUTINE.name &&
                                it.topic == topicSummary &&
                                it.subject == item.subject.trim().take(60)
                        }
                        .let { matches ->
                            matches.firstOrNull { it.durationMinutes == safeMinutes } ?: matches.firstOrNull()
                        }
                    if (loggedSession != null) {
                        minutesToRemove = loggedSession.durationMinutes
                        batch.delete(sessionsCol(uid).document(loggedSession.id))
                    }
                }

                if (!logSnap.exists()) {
                    val newMinutes = if (nowCompleted) safeMinutes.coerceIn(0, 1440) else 0
                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "totalMinutes" to newMinutes,
                            "targetMinutes" to safeTarget,
                            "completedRoutineIds" to emptyList<String>(),
                            "completedTargetsCount" to 0,
                            "totalTargetsCount" to 0,
                            "goalMet" to (newMinutes >= safeTarget),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val currentLog = logSnap.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                    val updatedMinutes = if (nowCompleted) {
                        (currentLog.totalMinutes + safeMinutes).coerceIn(0, 1440)
                    } else {
                        (currentLog.totalMinutes - minutesToRemove).coerceIn(0, 1440)
                    }
                    batch.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to updatedMinutes,
                            "targetMinutes" to safeTarget,
                            "goalMet" to (updatedMinutes >= safeTarget),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                if (nowCompleted) {
                    val sessionRef = sessionsCol(uid).document()
                    batch.set(
                        sessionRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "subject" to item.subject.trim().take(60).ifEmpty { "সাধারণ জ্ঞান" },
                            "topic" to topicSummary,
                            "durationMinutes" to safeMinutes,
                            "source" to SessionSource.ROUTINE.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                batch.commit()
            }
            Result.success(nowCompleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markPlanDayCompleted(
        userId: String,
        day: PlanDay,
        dateKey: String,
        dailyTargetMinutes: Int,
        planId: String = NTRCA_PLAN_ID,
    ): Result<Int> {
        val path = "users/$userId/study_plans/$planId"
        return try {
            val uid = requireUserId(userId)
            val safeTarget = dailyTargetMinutes.coerceIn(15, 960)
            val monthKey = DateUtils.monthKeyFromDateKey(dateKey)
            val planRef = studyPlansCol(uid).document(planId)
            val logRef = logsCol(uid).document(dateKey)
            var addedCount = 0
            writeProgress {
                val planSnap = planRef.get().await()
                val logSnap = logRef.get().await()

                val existingKeys = if (planSnap.exists()) {
                    (planSnap.toObject(StudyPlanProgress::class.java) ?: StudyPlanProgress()).completedItemKeys.toMutableList()
                } else {
                    mutableListOf()
                }
                val remainingTasks = day.tasks.filterNot { existingKeys.contains(it.key) }
                if (remainingTasks.isEmpty()) return@writeProgress null
                addedCount = remainingTasks.size

                val addedMinutes = remainingTasks.sumOf { it.estimatedMinutes.coerceIn(1, 600) }
                for (t in remainingTasks) {
                    if (existingKeys.size < 500 && !existingKeys.contains(t.key)) {
                        existingKeys.add(t.key)
                    }
                }

                val batch = db.batch()
                if (!planSnap.exists()) {
                    batch.set(
                        planRef,
                        mapOf(
                            "userId" to uid,
                            "planId" to planId,
                            "active" to true,
                            "startDateKey" to dateKey,
                            "completedItemKeys" to existingKeys,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    batch.update(
                        planRef,
                        mapOf(
                            "completedItemKeys" to existingKeys,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                if (!logSnap.exists()) {
                    val totalMins = addedMinutes.coerceIn(0, 1440)
                    batch.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "totalMinutes" to totalMins,
                            "targetMinutes" to safeTarget,
                            "completedRoutineIds" to emptyList<String>(),
                            "completedTargetsCount" to 0,
                            "totalTargetsCount" to 0,
                            "goalMet" to (totalMins >= safeTarget),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val currentLog = logSnap.toObject(DailyStudyLog::class.java) ?: DailyStudyLog()
                    val updatedTotal = (currentLog.totalMinutes + addedMinutes).coerceIn(0, 1440)
                    batch.update(
                        logRef,
                        mapOf(
                            "totalMinutes" to updatedTotal,
                            "targetMinutes" to safeTarget,
                            "goalMet" to (updatedTotal >= safeTarget),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                remainingTasks.forEach { item ->
                    val sessionRef = sessionsCol(uid).document()
                    val topicSummary = buildString {
                        append(item.topic)
                        if (item.pages.isNotBlank()) {
                            append(" (পৃ. ")
                            append(item.pages)
                            append(")")
                        }
                    }.take(120)
                    batch.set(
                        sessionRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "monthKey" to monthKey,
                            "subject" to item.subject.trim().take(60).ifEmpty { "সাধারণ জ্ঞান" },
                            "topic" to topicSummary,
                            "durationMinutes" to item.estimatedMinutes.coerceIn(1, 600),
                            "source" to SessionSource.ROUTINE.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                batch.commit()
            }
            Result.success(addedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedNtrcaDailyRoutines(userId: String): Result<Unit> {
        val path = "users/$userId/routines"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            val ntrcaSlots = listOf(
                Triple("বাংলা", "৯০ দিনের প্ল্যান: ব্যাকরণ ও সাহিত্য", Triple(6, 30, 50)),
                Triple("ইংরেজি", "৯০ দিনের প্ল্যান: Grammar ও Translation", Triple(8, 0, 50)),
                Triple("গণিত", "৯০ দিনের প্ল্যান: পাটিগণিত, বীজগণিত ও জ্যামিতি", Triple(16, 0, 55)),
                Triple("সাধারণ জ্ঞান", "৯০ দিনের প্ল্যান: বাংলাদেশ ও আন্তর্জাতিক বিষয়াবলি", Triple(19, 0, 45)),
                Triple("বিজ্ঞান ও আইসিটি", "৯০ দিনের প্ল্যান: বিজ্ঞান, প্রযুক্তি ও সাম্প্রতিক", Triple(20, 15, 35)),
                Triple("মডেল টেস্ট", "বিগত প্রশ্ন, MCQ Test ও রিভিশন", Triple(21, 15, 30)),
            )
            ntrcaSlots.forEach { (subject, topic, timing) ->
                val ref = routinesCol(uid).document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "subject" to subject,
                        "topic" to topic,
                        "startHour" to timing.first,
                        "startMinute" to timing.second,
                        "durationMinutes" to timing.third,
                        "daysOfWeek" to listOf(1, 2, 3, 4, 5, 6, 7),
                        "reminderEnabled" to true,
                        "colorKey" to StudyCatalog.colorKeyForSubject(subject),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushDayPlanToTargets(
        userId: String,
        day: PlanDay,
        dateKey: String,
        dailyTargetMinutes: Int,
    ): Result<Int> {
        val path = "users/$userId/targets"
        return try {
            val uid = requireUserId(userId)
            val existingSnap = targetsCol(uid).whereEqualTo("dateKey", dateKey).get().await()
            val existingTitles = existingSnap.toObjects(StudyTarget::class.java)
                .map { it.title }
                .toSet()
            val batch = db.batch()
            var addedCount = 0
            day.tasks.forEach { task ->
                val formattedTitle = buildString {
                    append("ডে-")
                    append(DateUtils.toBengaliDigits(day.dayNumber))
                    append(": ")
                    append(task.topic)
                    if (task.pages.isNotBlank()) {
                        append(" (পৃ. ")
                        append(task.pages)
                        append(")")
                    }
                }.take(120)
                if (!existingTitles.contains(formattedTitle)) {
                    val ref = targetsCol(uid).document()
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "title" to formattedTitle,
                            "subject" to task.subject.trim().take(60).ifEmpty { "সাধারণ জ্ঞান" },
                            "dateKey" to dateKey,
                            "targetMinutes" to task.estimatedMinutes.coerceIn(5, 720),
                            "completedMinutes" to 0,
                            "completed" to false,
                            "priority" to if (day.isRevisionDay) TargetPriority.HIGH.name else TargetPriority.MEDIUM.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    addedCount++
                }
            }
            if (addedCount > 0) {
                batch.commit().await()
                syncTargetCountsIntoLog(uid, dateKey, dailyTargetMinutes)
            }
            Result.success(addedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
