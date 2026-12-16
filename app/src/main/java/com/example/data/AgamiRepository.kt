package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlinx.coroutines.tasks.await

class AgamiRepository(private val db: FirebaseFirestore) : AgamiDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    override fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val ref = userDoc(uid)
        val path = ref.path
        emitAll(
            ref.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logAndRethrowStreamError(error, OperationType.GET, path, uid)
                }
        )
    }

    override fun observeTasks(): Flow<List<TaskItem>> = observeCollection(
        collectionName = "tasks",
        clazz = TaskItem::class.java
    )

    override fun observeNotes(): Flow<List<NoteItem>> = observeCollection(
        collectionName = "notes",
        clazz = NoteItem::class.java
    )

    override fun observeRoutines(): Flow<List<RoutineItem>> = observeCollection(
        collectionName = "routines",
        clazz = RoutineItem::class.java
    )

    override fun observeOccasions(): Flow<List<OccasionItem>> = observeCollection(
        collectionName = "occasions",
        clazz = OccasionItem::class.java
    )

    override fun observeBudgets(): Flow<List<MonthlyBudget>> = observeCollection(
        collectionName = "budgets",
        clazz = MonthlyBudget::class.java
    )

    override fun observeGroceries(): Flow<List<GroceryItem>> = observeCollection(
        collectionName = "groceries",
        clazz = GroceryItem::class.java
    )

    private fun <T> observeCollection(collectionName: String, clazz: Class<T>): Flow<List<T>> = flow {
        val uid = requireUserId()
        val ref = userDoc(uid).collection(collectionName)
        val path = ref.path
        emitAll(
            ref.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logAndRethrowStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun logAndRethrowStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    override suspend fun seedStarterDataIfNeeded(displayName: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            path = profileRef.path
            val existing = profileRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }

            val cleanName = displayName.trim().ifBlank { "Ayan" }.take(80)
            val now = FieldValue.serverTimestamp()
            val batch = db.batch()

            batch.set(
                profileRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "liquidGlassEnabled" to true,
                    "alertsEnabled" to true,
                    "hapticsEnabled" to true,
                    "focusMinutesToday" to 45,
                    "focusSessionsToday" to 2,
                    "streakDays" to 12,
                    "dockTabs" to listOf("NOTE", "PLANNER", "FOCUS", "BUDGET"),
                    "seeded" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            val tasksRef = profileRef.collection("tasks")
            starterTasks().forEach { (docId, data) ->
                batch.set(tasksRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
            }

            val notesRef = profileRef.collection("notes")
            starterNotes().forEach { (docId, data) ->
                batch.set(notesRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
            }

            val routinesRef = profileRef.collection("routines")
            starterRoutines().forEach { (docId, data) ->
                batch.set(routinesRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
            }

            val occasionsRef = profileRef.collection("occasions")
            starterOccasions().forEach { (docId, data) ->
                batch.set(occasionsRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
            }

            val budgetsRef = profileRef.collection("budgets")
            starterBudgets().forEach { (docId, data) ->
                batch.set(budgetsRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
            }

            val groceriesRef = profileRef.collection("groceries")
            starterGroceries().forEach { (docId, data) ->
                batch.set(groceriesRef.document(docId), data + mapOf("createdAt" to now, "updatedAt" to now))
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

    // ---- TASKS ----

    override suspend fun addTask(
        title: String,
        quadrant: TaskQuadrant,
        dueDateLabel: String,
        timeLabel: String,
        remindMe: Boolean,
        repeatDaily: Boolean,
        noteText: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val docRef = userDoc(uid).collection("tasks").document()
            path = docRef.path
            val now = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "quadrant" to quadrant.code,
                    "dueDateLabel" to dueDateLabel.trim().take(50),
                    "timeLabel" to timeLabel.trim().take(20),
                    "status" to TaskStatus.TODO.code,
                    "completed" to false,
                    "remindMe" to remindMe,
                    "repeatDaily" to repeatDaily,
                    "noteText" to noteText.trim().take(500),
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val docRef = userDoc(uid).collection("tasks").document(taskId)
            path = docRef.path
            val newStatus = if (completed) TaskStatus.DONE.code else TaskStatus.TODO.code
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val docRef = userDoc(uid).collection("tasks").document(taskId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to (status == TaskStatus.DONE),
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun completeAllTodayTasks(todayTaskIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            if (todayTaskIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()
            val col = userDoc(uid).collection("tasks")
            path = col.path
            todayTaskIds.forEach { taskId ->
                if (taskId.isNotBlank()) {
                    batch.update(
                        col.document(taskId),
                        mapOf("completed" to true, "status" to TaskStatus.DONE.code, "updatedAt" to now)
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = userDoc(uid).collection("tasks").document(taskId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- NOTES ----

    override suspend fun saveNote(
        noteId: String?,
        title: String,
        body: String,
        mode: NoteMode,
        color: NoteColorTint,
        tag: String,
        pinned: Boolean,
        checklistItems: List<ChecklistEntry>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Untitled note" }.take(200)
            val cleanBody = body.trim().take(4000)
            val cleanTag = tag.trim().ifBlank {
                when (mode) {
                    NoteMode.CHECKLIST -> "Checklist"
                    NoteMode.IDEA -> "Ideas"
                    NoteMode.NOTE -> "Note"
                }
            }.take(40)
            val cleanChecklist = checklistItems
                .filter { it.text.isNotBlank() }
                .take(30)
                .map { mapOf("text" to it.text.trim(), "done" to it.done) }
            val now = FieldValue.serverTimestamp()
            val col = userDoc(uid).collection("notes")

            if (noteId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "mode" to mode.code,
                        "color" to color.code,
                        "tag" to cleanTag,
                        "dateLabel" to "Today",
                        "pinned" to pinned,
                        "checklistItems" to cleanChecklist,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                ).await()
            } else {
                val docRef = col.document(noteId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "mode" to mode.code,
                        "color" to color.code,
                        "tag" to cleanTag,
                        "dateLabel" to "Today",
                        "pinned" to pinned,
                        "checklistItems" to cleanChecklist,
                        "updatedAt" to now
                    )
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

    override suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = userDoc(uid).collection("notes").document(noteId)
            path = docRef.path
            docRef.update(
                mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleNoteChecklistItem(note: NoteItem, itemIndex: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/${note.id}"
        return try {
            val uid = requireUserId()
            require(note.id.isNotBlank() && itemIndex in note.checklistItems.indices)
            val updated = note.checklistItems.mapIndexed { idx, entry ->
                val done = if (idx == itemIndex) !entry.done else entry.done
                mapOf("text" to entry.text, "done" to done)
            }
            val docRef = userDoc(uid).collection("notes").document(note.id)
            path = docRef.path
            docRef.update(
                mapOf("checklistItems" to updated, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteNote(noteId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = userDoc(uid).collection("notes").document(noteId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- ROUTINES ----

    override suspend fun toggleRoutine(routine: RoutineItem): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/${routine.id}"
        return try {
            val uid = requireUserId()
            require(routine.id.isNotBlank())
            val nextDone = !routine.doneToday
            val nextStreak = if (nextDone) {
                (routine.streakDays + 1).coerceAtMost(10000)
            } else {
                (routine.streakDays - 1).coerceAtLeast(0)
            }
            val docRef = userDoc(uid).collection("routines").document(routine.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "doneToday" to nextDone,
                    "streakDays" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addRoutine(title: String, timeLabel: String, kind: RoutineKind): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Routine title cannot be empty" }
            val docRef = userDoc(uid).collection("routines").document()
            path = docRef.path
            val now = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "timeLabel" to timeLabel.trim().ifBlank { "09:00" }.take(20),
                    "kind" to kind.code,
                    "doneToday" to false,
                    "streakDays" to 0,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- OCCASIONS ----

    override suspend fun toggleOccasionPrep(occasion: OccasionItem, prepIndex: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/occasions/${occasion.id}"
        return try {
            val uid = requireUserId()
            require(occasion.id.isNotBlank() && prepIndex in occasion.prepItems.indices)
            val updatedPrep = occasion.prepItems.mapIndexed { idx, entry ->
                val done = if (idx == prepIndex) !entry.done else entry.done
                mapOf("label" to entry.label, "done" to done)
            }
            val docRef = userDoc(uid).collection("occasions").document(occasion.id)
            path = docRef.path
            docRef.update(
                mapOf("prepItems" to updatedPrep, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addOccasion(
        title: String,
        category: OccasionCategory,
        dateLabel: String,
        daysAway: Int,
        reminderNote: String,
        prepLabels: List<String>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/occasions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Occasion title cannot be empty" }
            val cleanDate = dateLabel.trim().ifBlank { "Upcoming" }.take(40)
            val boundedDays = daysAway.coerceIn(0, 3660)
            val cleanPrep = prepLabels
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(15)
                .map { mapOf("label" to it, "done" to false) }
            val docRef = userDoc(uid).collection("occasions").document()
            path = docRef.path
            val now = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.code,
                    "dateLabel" to cleanDate,
                    "daysAway" to boundedDays,
                    "reminderNote" to reminderNote.trim().ifBlank { "Reminder 1 day before" }.take(200),
                    "prepItems" to cleanPrep,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- BUDGET & GROCERIES ----

    override suspend fun logQuickExpense(
        monthKey: String,
        currentBudget: MonthlyBudget,
        amount: Int,
        categoryId: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/$monthKey"
        return try {
            val uid = requireUserId()
            require(monthKey.isNotBlank() && amount in 1..10000000)
            val newSpent = (currentBudget.spent + amount).coerceIn(0, 100000000)
            val targetCatId = categoryId ?: currentBudget.categories.firstOrNull { it.id == "groceries" }?.id
                ?: currentBudget.categories.firstOrNull()?.id
            val updatedCategories = currentBudget.categories.map { cat ->
                val catSpent = if (cat.id == targetCatId) (cat.spent + amount).coerceIn(0, 100000000) else cat.spent
                val diff = cat.limit - catSpent
                val subtitle = if (cat.id == "rent") cat.subtitle
                else if (diff >= 0) "₹${formatInr(diff)} left"
                else "₹${formatInr(-diff)} over plan"
                mapOf(
                    "id" to cat.id,
                    "name" to cat.name,
                    "subtitle" to subtitle,
                    "spent" to catSpent,
                    "limit" to cat.limit,
                    "iconKey" to cat.iconKey
                )
            }
            val docRef = userDoc(uid).collection("budgets").document(monthKey)
            path = docRef.path
            docRef.update(
                mapOf(
                    "spent" to newSpent,
                    "categories" to updatedCategories,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMonthlyBudget(
        monthKey: String,
        monthLabel: String,
        monthOrder: Int,
        takeHome: Int,
        spent: Int,
        saved: Int,
        categories: List<BudgetCategoryEntry>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/$monthKey"
        return try {
            val uid = requireUserId()
            require(monthKey.isNotBlank())
            val docRef = userDoc(uid).collection("budgets").document(monthKey)
            path = docRef.path
            val catMaps = categories.take(20).map { cat ->
                mapOf(
                    "id" to cat.id,
                    "name" to cat.name,
                    "subtitle" to cat.subtitle,
                    "spent" to cat.spent.coerceIn(0, 100000000),
                    "limit" to cat.limit.coerceIn(0, 100000000),
                    "iconKey" to cat.iconKey
                )
            }
            docRef.update(
                mapOf(
                    "monthLabel" to monthLabel.take(40),
                    "monthOrder" to monthOrder.coerceIn(200001, 210012),
                    "takeHome" to takeHome.coerceIn(0, 100000000),
                    "spent" to spent.coerceIn(0, 100000000),
                    "saved" to saved.coerceIn(0, 100000000),
                    "categories" to catMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addGrocery(name: String, unit: String, price: Int, store: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/groceries"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Item name cannot be empty" }
            val docRef = userDoc(uid).collection("groceries").document()
            path = docRef.path
            val now = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "unit" to unit.trim().ifBlank { "1 pc" }.take(40),
                    "price" to price.coerceIn(0, 1000000),
                    "store" to store.trim().take(80),
                    "createdAt" to now,
                    "updatedAt" to now
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteGrocery(groceryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/groceries/$groceryId"
        return try {
            val uid = requireUserId()
            require(groceryId.isNotBlank())
            val docRef = userDoc(uid).collection("groceries").document(groceryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- PROFILE / FOCUS / SETTINGS / DOCK ----

    override suspend fun recordFocusSession(
        minutesCompleted: Int,
        currentMinutesToday: Int,
        currentSessionsToday: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "focusMinutesToday" to (currentMinutesToday + minutesCompleted).coerceIn(0, 1440),
                    "focusSessionsToday" to (currentSessionsToday + 1).coerceIn(0, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveDockTabs(tabs: List<DockTabId>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "dockTabs" to tabs.take(4).map { it.code },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateSettings(
        displayName: String,
        liquidGlassEnabled: Boolean,
        alertsEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Ayan" }.take(80),
                    "liquidGlassEnabled" to liquidGlassEnabled,
                    "alertsEnabled" to alertsEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- STARTER FIXTURES ----

    private fun starterTasks(): List<Pair<String, Map<String, Any>>> = listOf(
        "task_1" to mapOf(
            "title" to "Finalize Q4 budget",
            "quadrant" to "Q1",
            "dueDateLabel" to "Today",
            "timeLabel" to "17:00",
            "status" to "TODO",
            "completed" to false,
            "remindMe" to true,
            "repeatDaily" to false,
            "noteText" to ""
        ),
        "task_2" to mapOf(
            "title" to "Confirm dentist slot",
            "quadrant" to "Q1",
            "dueDateLabel" to "Today",
            "timeLabel" to "14:30",
            "status" to "IN_PROGRESS",
            "completed" to false,
            "remindMe" to true,
            "repeatDaily" to false,
            "noteText" to ""
        ),
        "task_3" to mapOf(
            "title" to "Pick up locker parcel",
            "quadrant" to "Q2",
            "dueDateLabel" to "Today",
            "timeLabel" to "19:00",
            "status" to "TODO",
            "completed" to false,
            "remindMe" to false,
            "repeatDaily" to false,
            "noteText" to ""
        ),
        "task_4" to mapOf(
            "title" to "Weekend trip packing",
            "quadrant" to "Q3",
            "dueDateLabel" to "Thu",
            "timeLabel" to "",
            "status" to "TODO",
            "completed" to false,
            "remindMe" to false,
            "repeatDaily" to false,
            "noteText" to ""
        ),
        "task_5" to mapOf(
            "title" to "Review reading notes",
            "quadrant" to "Q3",
            "dueDateLabel" to "Sat",
            "timeLabel" to "",
            "status" to "TODO",
            "completed" to false,
            "remindMe" to false,
            "repeatDaily" to false,
            "noteText" to ""
        ),
        "task_6" to mapOf(
            "title" to "Organize studio cables",
            "quadrant" to "Q4",
            "dueDateLabel" to "Anytime",
            "timeLabel" to "",
            "status" to "TODO",
            "completed" to false,
            "remindMe" to false,
            "repeatDaily" to false,
            "noteText" to ""
        )
    )

    private fun starterNotes(): List<Pair<String, Map<String, Any>>> = listOf(
        "note_1" to mapOf(
            "title" to "Weekend Trip",
            "body" to "",
            "mode" to "CHECKLIST",
            "color" to "SKY",
            "tag" to "Travel",
            "dateLabel" to "Today",
            "pinned" to true,
            "checklistItems" to listOf(
                mapOf("text" to "Passport & ID", "done" to true),
                mapOf("text" to "Phone charger", "done" to true),
                mapOf("text" to "Rain jacket", "done" to false),
                mapOf("text" to "Sunglasses", "done" to false)
            )
        ),
        "note_2" to mapOf(
            "title" to "Reading List",
            "body" to "The Design of Everyday Things, Four Thousand Weeks, Deep Work.",
            "mode" to "IDEA",
            "color" to "PEACH",
            "tag" to "Ideas",
            "dateLabel" to "Today",
            "pinned" to true,
            "checklistItems" to emptyList<Map<String, Any>>()
        ),
        "note_3" to mapOf(
            "title" to "Studio Notes",
            "body" to "Frosted glass cards over pastel gradients keep focus calm and airy.",
            "mode" to "NOTE",
            "color" to "LAVENDER",
            "tag" to "Work",
            "dateLabel" to "12 Dec",
            "pinned" to false,
            "checklistItems" to emptyList<Map<String, Any>>()
        ),
        "note_4" to mapOf(
            "title" to "Masala Chai",
            "body" to "Crushed cardamom, fresh ginger, Assam tea leaves, oat milk.",
            "mode" to "NOTE",
            "color" to "MINT",
            "tag" to "Recipe",
            "dateLabel" to "10 Dec",
            "pinned" to false,
            "checklistItems" to emptyList<Map<String, Any>>()
        ),
        "note_5" to mapOf(
            "title" to "Gift Ideas",
            "body" to "",
            "mode" to "CHECKLIST",
            "color" to "SAND",
            "tag" to "Gifts",
            "dateLabel" to "9 Dec",
            "pinned" to false,
            "checklistItems" to listOf(
                mapOf("text" to "Pour-over kettle", "done" to false),
                mapOf("text" to "Linen journal", "done" to true)
            )
        ),
        "note_6" to mapOf(
            "title" to "Dentist Call",
            "body" to "Confirm cleaning slot for next week.",
            "mode" to "NOTE",
            "color" to "NEUTRAL",
            "tag" to "Mon, 09:30",
            "dateLabel" to "Mon, 09:30",
            "pinned" to false,
            "checklistItems" to emptyList<Map<String, Any>>()
        )
    )

    private fun starterRoutines(): List<Pair<String, Map<String, Any>>> = listOf(
        "routine_1" to mapOf(
            "title" to "Hydration",
            "timeLabel" to "08:00",
            "kind" to "HABIT",
            "doneToday" to true,
            "streakDays" to 12
        ),
        "routine_2" to mapOf(
            "title" to "Vitamin D3",
            "timeLabel" to "13:00",
            "kind" to "MEDICINE",
            "doneToday" to false,
            "streakDays" to 7
        )
    )

    private fun starterOccasions(): List<Pair<String, Map<String, Any>>> = listOf(
        "occ_1" to mapOf(
            "title" to "Mom's Birthday",
            "category" to "BIRTHDAY",
            "dateLabel" to "20 Dec",
            "daysAway" to 3,
            "reminderNote" to "Birthday · Yearly · Reminder 1 day before",
            "prepItems" to listOf(
                mapOf("label" to "Gift", "done" to true),
                mapOf("label" to "Card", "done" to false),
                mapOf("label" to "Cake", "done" to false)
            )
        ),
        "occ_2" to mapOf(
            "title" to "Dad's Retirement Dinner",
            "category" to "BIRTHDAY",
            "dateLabel" to "28 Dec",
            "daysAway" to 13,
            "reminderNote" to "Family celebration · Reminder 2 days before",
            "prepItems" to listOf(mapOf("label" to "RSVP", "done" to false))
        ),
        "occ_3" to mapOf(
            "title" to "New Year's Eve",
            "category" to "HOLIDAY",
            "dateLabel" to "31 Dec",
            "daysAway" to 16,
            "reminderNote" to "Holiday · Reminder 1 day before",
            "prepItems" to listOf(mapOf("label" to "Plans", "done" to false))
        ),
        "occ_4" to mapOf(
            "title" to "Priya & Rohan Anniversary",
            "category" to "ANNIVERSARY",
            "dateLabel" to "14 Jan",
            "daysAway" to 30,
            "reminderNote" to "Yearly · Reminder 3 days before",
            "prepItems" to listOf(mapOf("label" to "Gift", "done" to true))
        )
    )

    private fun starterBudgets(): List<Pair<String, Map<String, Any>>> = listOf(
        "2026-11" to mapOf(
            "monthLabel" to "November 2026",
            "monthOrder" to 202611,
            "takeHome" to 65000,
            "spent" to 42600,
            "saved" to 10000,
            "categories" to listOf(
                mapOf("id" to "rent", "name" to "Rent / Home EMI", "subtitle" to "Paid on 5th", "spent" to 18000, "limit" to 18000, "iconKey" to "HOME"),
                mapOf("id" to "groceries", "name" to "Groceries", "subtitle" to "₹1,200 left", "spent" to 6800, "limit" to 8000, "iconKey" to "GROCERIES"),
                mapOf("id" to "transport", "name" to "Transport", "subtitle" to "₹200 left", "spent" to 2800, "limit" to 3000, "iconKey" to "TRANSPORT"),
                mapOf("id" to "utilities", "name" to "Utilities & phone", "subtitle" to "₹800 left", "spent" to 2200, "limit" to 3000, "iconKey" to "UTILITIES")
            )
        ),
        "2026-12" to mapOf(
            "monthLabel" to "December 2026",
            "monthOrder" to 202612,
            "takeHome" to 65000,
            "spent" to 28500,
            "saved" to 10000,
            "categories" to listOf(
                mapOf("id" to "rent", "name" to "Rent / Home EMI", "subtitle" to "Paid on 5th", "spent" to 18000, "limit" to 18000, "iconKey" to "HOME"),
                mapOf("id" to "groceries", "name" to "Groceries", "subtitle" to "₹2,800 left", "spent" to 5200, "limit" to 8000, "iconKey" to "GROCERIES"),
                mapOf("id" to "transport", "name" to "Transport", "subtitle" to "₹500 over plan", "spent" to 3500, "limit" to 3000, "iconKey" to "TRANSPORT"),
                mapOf("id" to "utilities", "name" to "Utilities & phone", "subtitle" to "₹1,200 left", "spent" to 1800, "limit" to 3000, "iconKey" to "UTILITIES")
            )
        ),
        "2027-01" to mapOf(
            "monthLabel" to "January 2027",
            "monthOrder" to 202701,
            "takeHome" to 65000,
            "spent" to 0,
            "saved" to 10000,
            "categories" to listOf(
                mapOf("id" to "rent", "name" to "Rent / Home EMI", "subtitle" to "Upcoming on 5th", "spent" to 0, "limit" to 18000, "iconKey" to "HOME"),
                mapOf("id" to "groceries", "name" to "Groceries", "subtitle" to "₹8,000 left", "spent" to 0, "limit" to 8000, "iconKey" to "GROCERIES"),
                mapOf("id" to "transport", "name" to "Transport", "subtitle" to "₹3,000 left", "spent" to 0, "limit" to 3000, "iconKey" to "TRANSPORT"),
                mapOf("id" to "utilities", "name" to "Utilities & phone", "subtitle" to "₹3,000 left", "spent" to 0, "limit" to 3000, "iconKey" to "UTILITIES")
            )
        )
    )

    private fun starterGroceries(): List<Pair<String, Map<String, Any>>> = listOf(
        "groc_1" to mapOf("name" to "Oat Milk", "unit" to "1 L", "price" to 240, "store" to "Nature's Basket"),
        "groc_2" to mapOf("name" to "Assam Tea Leaves", "unit" to "250 g", "price" to 320, "store" to "Local Roaster"),
        "groc_3" to mapOf("name" to "Greek Yogurt", "unit" to "400 g", "price" to 185, "store" to "FreshMart"),
        "groc_4" to mapOf("name" to "Avocados", "unit" to "2 pcs", "price" to 260, "store" to "FreshMart")
    )
}

fun formatInr(amount: Int): String {
    val neg = amount < 0
    val digits = kotlin.math.abs(amount).toString()
    val formatted = if (digits.length <= 3) {
        digits
    } else {
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        "$grouped,$last3"
    }
    return if (neg) "-$formatted" else formatted
}

fun formatCompactInr(amount: Int): String {
    return if (amount >= 1000) {
        val k = amount / 1000.0
        if (k % 1.0 == 0.0) "₹${k.toInt()}k" else "₹${"%.1f".format(k)}k"
    } else {
        "₹${formatInr(amount)}"
    }
}
