package com.example.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgamiDataSource
import com.example.data.BudgetCategoryEntry
import com.example.data.ChecklistEntry
import com.example.data.DockTabId
import com.example.data.GroceryItem
import com.example.data.MonthlyBudget
import com.example.data.NoteColorTint
import com.example.data.NoteItem
import com.example.data.NoteMode
import com.example.data.OccasionCategory
import com.example.data.OccasionItem
import com.example.data.RoutineItem
import com.example.data.RoutineKind
import com.example.data.TaskItem
import com.example.data.TaskQuadrant
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AgamiWorkspaceData(
    val profile: UserProfile = UserProfile(),
    val tasks: List<TaskItem> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val routines: List<RoutineItem> = emptyList(),
    val occasions: List<OccasionItem> = emptyList(),
    val budgets: List<MonthlyBudget> = emptyList(),
    val groceries: List<GroceryItem> = emptyList()
)

enum class FocusMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short break", 5),
    LONG_BREAK("Long break", 15)
}

data class FocusTimerState(
    val mode: FocusMode = FocusMode.FOCUS,
    val selectedMinutes: Int = 25,
    val secondsLeft: Int = 25 * 60,
    val running: Boolean = false,
    val activityTag: String = "Deep work",
    val ambientSound: String = "Rain",
    val linkedTaskIndex: Int = 0
)

class AgamiViewModel(
    private val userId: String,
    private val initialDisplayName: String,
    private val repository: AgamiDataSource
) : ViewModel() {

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _selectedBudgetIndex = MutableStateFlow(1)
    val selectedBudgetIndex: StateFlow<Int> = _selectedBudgetIndex.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _editingNoteId = MutableStateFlow<String?>(null)
    val editingNoteId: StateFlow<String?> = _editingNoteId.asStateFlow()

    private var timerJob: Job? = null

    private val dataStreamsFlow = combine(
        repository.observeProfile(),
        repository.observeTasks(),
        repository.observeNotes(),
        repository.observeRoutines(),
        repository.observeOccasions(),
        repository.observeBudgets(),
        repository.observeGroceries()
    ) { values ->
        val profile = values[0] as? UserProfile ?: UserProfile(userId = userId, displayName = initialDisplayName)
        @Suppress("UNCHECKED_CAST")
        val tasks = (values[1] as? List<TaskItem>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val notes = (values[2] as? List<NoteItem>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val routines = (values[3] as? List<RoutineItem>).orEmpty()
        @Suppress("UNCHECKED_CAST")
        val occasions = (values[4] as? List<OccasionItem>).orEmpty()
            .sortedBy { it.daysAway }
        @Suppress("UNCHECKED_CAST")
        val budgets = (values[5] as? List<MonthlyBudget>).orEmpty()
            .sortedBy { it.monthOrder }
        @Suppress("UNCHECKED_CAST")
        val groceries = (values[6] as? List<GroceryItem>).orEmpty()

        AgamiWorkspaceData(
            profile = profile,
            tasks = tasks,
            notes = notes,
            routines = routines,
            occasions = occasions,
            budgets = budgets,
            groceries = groceries
        )
    }

    val workspaceState: StateFlow<UiState<AgamiWorkspaceData>> = dataStreamsFlow
        .map<AgamiWorkspaceData, UiState<AgamiWorkspaceData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Unable to sync your Agami workspace"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.seedStarterDataIfNeeded(initialDisplayName)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to initialize workspace"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setEditingNote(noteId: String?) {
        _editingNoteId.value = noteId
    }

    // ---- TASKS ----

    fun addTask(
        title: String,
        quadrant: TaskQuadrant,
        dueDateLabel: String,
        timeLabel: String = "",
        remindMe: Boolean = false,
        repeatDaily: Boolean = false,
        noteText: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addTask(title, quadrant, dueDateLabel, timeLabel, remindMe, repeatDaily, noteText)
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save task" }
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.completed)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update task" }
        }
    }

    fun cycleTaskStatus(task: TaskItem) {
        val next = when (TaskStatus.fromCode(task.status)) {
            TaskStatus.TODO -> TaskStatus.IN_PROGRESS
            TaskStatus.IN_PROGRESS -> TaskStatus.DONE
            TaskStatus.DONE -> TaskStatus.TODO
        }
        viewModelScope.launch {
            repository.updateTaskStatus(task.id, next)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update task" }
        }
    }

    fun completeAllTodayTasks(tasks: List<TaskItem>) {
        val ids = tasks.filter { !it.completed && it.dueDateLabel.equals("Today", ignoreCase = true) }
            .map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.completeAllTodayTasks(ids)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not complete tasks" }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete task" }
        }
    }

    // ---- NOTES ----

    fun saveNote(
        noteId: String?,
        title: String,
        body: String,
        mode: NoteMode,
        color: NoteColorTint,
        tag: String,
        pinned: Boolean,
        checklistItems: List<ChecklistEntry>,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveNote(noteId, title, body, mode, color, tag, pinned, checklistItems)
                .onSuccess {
                    _editingNoteId.value = null
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save note" }
        }
    }

    fun toggleNotePinned(note: NoteItem) {
        viewModelScope.launch {
            repository.toggleNotePinned(note.id, !note.pinned)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update note" }
        }
    }

    fun toggleChecklistItem(note: NoteItem, index: Int) {
        viewModelScope.launch {
            repository.toggleNoteChecklistItem(note, index)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update checklist" }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete note" }
        }
    }

    // ---- ROUTINES ----

    fun toggleRoutine(routine: RoutineItem) {
        viewModelScope.launch {
            repository.toggleRoutine(routine)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update routine" }
        }
    }

    fun addRoutine(title: String, timeLabel: String, kind: RoutineKind, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addRoutine(title, timeLabel, kind)
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save routine" }
        }
    }

    // ---- OCCASIONS ----

    fun toggleOccasionPrep(occasion: OccasionItem, index: Int) {
        viewModelScope.launch {
            repository.toggleOccasionPrep(occasion, index)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update prep item" }
        }
    }

    fun addOccasion(
        title: String,
        category: OccasionCategory,
        dateLabel: String,
        daysAway: Int,
        reminderNote: String,
        prepLabels: List<String>,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addOccasion(title, category, dateLabel, daysAway, reminderNote, prepLabels)
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save occasion" }
        }
    }

    // ---- BUDGET & GROCERIES ----

    fun selectPreviousBudgetMonth() {
        _selectedBudgetIndex.update { (it - 1).coerceAtLeast(0) }
    }

    fun selectNextBudgetMonth(maxCount: Int) {
        _selectedBudgetIndex.update { (it + 1).coerceAtMost((maxCount - 1).coerceAtLeast(0)) }
    }

    fun logQuickExpense(budget: MonthlyBudget, amount: Int, categoryId: String? = null) {
        if (budget.id.isBlank()) return
        viewModelScope.launch {
            repository.logQuickExpense(budget.id, budget, amount, categoryId)
                .onSuccess { _snackbarMessage.value = "Logged ₹$amount expense" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not log expense" }
        }
    }

    fun updateBudget(
        budget: MonthlyBudget,
        takeHome: Int,
        spent: Int,
        saved: Int,
        categories: List<BudgetCategoryEntry>,
        onDone: () -> Unit = {}
    ) {
        if (budget.id.isBlank()) return
        viewModelScope.launch {
            repository.updateMonthlyBudget(
                monthKey = budget.id,
                monthLabel = budget.monthLabel,
                monthOrder = budget.monthOrder,
                takeHome = takeHome,
                spent = spent,
                saved = saved,
                categories = categories
            ).onSuccess {
                _snackbarMessage.value = "Budget updated"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not update budget"
            }
        }
    }

    fun addGrocery(name: String, unit: String, price: Int, store: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addGrocery(name, unit, price, store)
                .onSuccess { onDone() }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not add grocery" }
        }
    }

    fun deleteGrocery(groceryId: String) {
        viewModelScope.launch {
            repository.deleteGrocery(groceryId)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete grocery" }
        }
    }

    // ---- PROFILE / DOCK / SETTINGS ----

    fun saveDockTabs(tabs: List<DockTabId>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveDockTabs(tabs)
                .onSuccess {
                    _snackbarMessage.value = "Dock layout saved"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save dock" }
        }
    }

    fun updateSettings(
        profile: UserProfile,
        liquidGlassEnabled: Boolean = profile.liquidGlassEnabled,
        alertsEnabled: Boolean = profile.alertsEnabled,
        hapticsEnabled: Boolean = profile.hapticsEnabled
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                displayName = profile.displayName,
                liquidGlassEnabled = liquidGlassEnabled,
                alertsEnabled = alertsEnabled,
                hapticsEnabled = hapticsEnabled
            ).onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save settings"
            }
        }
    }

    // ---- FOCUS TIMER ----

    fun selectFocusMode(mode: FocusMode) {
        stopTimerLoop()
        _focusTimer.update {
            it.copy(
                mode = mode,
                selectedMinutes = mode.defaultMinutes,
                secondsLeft = mode.defaultMinutes * 60,
                running = false
            )
        }
    }

    fun toggleNotesListView(listView: Boolean) {
        // Local-only toggle: NotesScreen keeps its own state; no persistence layer yet.
    }

    fun setFocusPresetMinutes(minutes: Int) {
        stopTimerLoop()
        val bounded = minutes.coerceIn(5, 60)
        _focusTimer.update {
            it.copy(
                selectedMinutes = bounded,
                secondsLeft = bounded * 60,
                running = false
            )
        }
    }

    fun adjustFocusMinutes(delta: Int) {
        val current = _focusTimer.value
        val nextMinutes = (current.selectedMinutes + delta).coerceIn(5, 60)
        stopTimerLoop()
        _focusTimer.update {
            it.copy(
                selectedMinutes = nextMinutes,
                secondsLeft = nextMinutes * 60,
                running = false
            )
        }
    }

    fun resetFocusTimer() {
        stopTimerLoop()
        _focusTimer.update {
            val mins = it.mode.defaultMinutes
            it.copy(selectedMinutes = mins, secondsLeft = mins * 60, running = false)
        }
    }

    fun cycleActivityTag() {
        val tags = listOf("Deep work", "Study", "Reading", "Design", "Admin")
        _focusTimer.update { state ->
            val nextIdx = (tags.indexOf(state.activityTag) + 1) % tags.size
            state.copy(activityTag = tags[nextIdx])
        }
    }

    fun cycleAmbientSound() {
        val sounds = listOf("Rain", "Lo-fi", "Cafe", "Off")
        _focusTimer.update { state ->
            val nextIdx = (sounds.indexOf(state.ambientSound) + 1) % sounds.size
            state.copy(ambientSound = sounds[nextIdx])
        }
    }

    fun cycleLinkedTask(taskCount: Int) {
        if (taskCount <= 0) return
        _focusTimer.update { state ->
            state.copy(linkedTaskIndex = (state.linkedTaskIndex + 1) % taskCount)
        }
    }

    fun launchFocusForTask(taskIndex: Int, minutes: Int = 25) {
        stopTimerLoop()
        _focusTimer.update {
            it.copy(
                mode = FocusMode.FOCUS,
                selectedMinutes = minutes,
                secondsLeft = minutes * 60,
                running = false,
                linkedTaskIndex = taskIndex
            )
        }
    }

    fun toggleFocusRun(profile: UserProfile) {
        val currentlyRunning = _focusTimer.value.running
        if (currentlyRunning) {
            stopTimerLoop()
            _focusTimer.update { it.copy(running = false) }
        } else {
            _focusTimer.update { it.copy(running = true) }
            timerJob = viewModelScope.launch {
                while (_focusTimer.value.running && _focusTimer.value.secondsLeft > 0) {
                    val startedAt = SystemClock.elapsedRealtime()
                    delay(1000L)
                    // Tick against wall clock, not a 1s-per-iteration assumption: a delayed
                    // resumption (app backgrounded) otherwise makes the countdown drift slow.
                    val elapsedSecs =
                        ((SystemClock.elapsedRealtime() - startedAt) / 1000L).toInt().coerceAtLeast(1)
                    _focusTimer.update { state ->
                        if (state.running && state.secondsLeft > 0) {
                            state.copy(secondsLeft = (state.secondsLeft - elapsedSecs).coerceAtLeast(0))
                        } else state
                    }
                    val now = _focusTimer.value
                    if (now.secondsLeft == 0 && now.running) {
                        val wasFocus = now.mode == FocusMode.FOCUS
                        _focusTimer.update { it.copy(running = false, secondsLeft = it.selectedMinutes * 60) }
                        if (wasFocus) {
                            val profileNow = (workspaceState.value as? UiState.Success)?.data?.profile ?: profile
                            repository.recordFocusSession(
                                minutesCompleted = now.selectedMinutes,
                                currentMinutesToday = profileNow.focusMinutesToday,
                                currentSessionsToday = profileNow.focusSessionsToday
                            )
                            _snackbarMessage.value = "Focus session logged (+${now.selectedMinutes}m)"
                        } else {
                            _snackbarMessage.value = "Break complete"
                        }
                        break
                    }
                }
            }
        }
    }

    fun markFocusTaskDoneAndAdvance(task: TaskItem?, profile: UserProfile) {
        viewModelScope.launch {
            if (task != null && !task.completed) {
                repository.toggleTaskCompleted(task.id, true)
            }
            repository.recordFocusSession(
                minutesCompleted = _focusTimer.value.selectedMinutes,
                currentMinutesToday = profile.focusMinutesToday,
                currentSessionsToday = profile.focusSessionsToday
            )
            _focusTimer.update { it.copy(linkedTaskIndex = it.linkedTaskIndex + 1) }
            _snackbarMessage.value = "Session & task marked done"
        }
    }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }
}
