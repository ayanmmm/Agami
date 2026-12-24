package com.example.data

import android.content.Context
import com.example.widgets.WidgetRefresher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalAgamiRepository(context: Context) : AgamiDataSource {

    private val appCtx = context.applicationContext
    private val prefs = appCtx
        .getSharedPreferences("agami_local_workspace_v1", Context.MODE_PRIVATE)

    /** Broadcasts a refresh so home-screen widgets pick up the new data immediately. */
    private fun notifyWidgets() = WidgetRefresher.refreshAll(appCtx)

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    private val _notes = MutableStateFlow<List<NoteItem>>(emptyList())
    private val _routines = MutableStateFlow<List<RoutineItem>>(emptyList())
    private val _occasions = MutableStateFlow<List<OccasionItem>>(emptyList())
    private val _budgets = MutableStateFlow<List<MonthlyBudget>>(emptyList())
    private val _groceries = MutableStateFlow<List<GroceryItem>>(emptyList())

    init {
        loadFromPrefs()
    }

    override fun observeProfile(): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observeTasks(): Flow<List<TaskItem>> = _tasks.asStateFlow()
    override fun observeNotes(): Flow<List<NoteItem>> = _notes.asStateFlow()
    override fun observeRoutines(): Flow<List<RoutineItem>> = _routines.asStateFlow()
    override fun observeOccasions(): Flow<List<OccasionItem>> = _occasions.asStateFlow()
    override fun observeBudgets(): Flow<List<MonthlyBudget>> = _budgets.asStateFlow()
    override fun observeGroceries(): Flow<List<GroceryItem>> = _groceries.asStateFlow()

    override suspend fun seedStarterDataIfNeeded(displayName: String): Result<Unit> {
        if (prefs.getBoolean(KEY_SEEDED, false) && _profile.value != null) {
            return Result.success(Unit)
        }
        val cleanName = displayName.trim().ifBlank { "Ayan" }.take(80)
        val initialProfile = UserProfile(
            id = "local_guest",
            userId = "local_guest",
            displayName = cleanName,
            seeded = true
        )
        _profile.value = initialProfile
        _tasks.value = StarterFixtures.starterTaskModels()
        _notes.value = StarterFixtures.starterNoteModels()
        _routines.value = StarterFixtures.starterRoutineModels()
        _occasions.value = StarterFixtures.starterOccasionModels()
        _budgets.value = StarterFixtures.starterBudgetModels()
        _groceries.value = StarterFixtures.starterGroceryModels()
        saveAllToPrefs()
        return Result.success(Unit)
    }

    override suspend fun addTask(
        title: String,
        quadrant: TaskQuadrant,
        dueDateLabel: String,
        timeLabel: String,
        remindMe: Boolean,
        repeatDaily: Boolean,
        noteText: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Task title cannot be empty"))
        val item = TaskItem(
            id = "task_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            quadrant = quadrant.code,
            dueDateLabel = dueDateLabel.trim().take(50),
            timeLabel = timeLabel.trim().take(20),
            status = TaskStatus.TODO.code,
            completed = false,
            remindMe = remindMe,
            repeatDaily = repeatDaily,
            noteText = noteText.trim().take(500)
        )
        _tasks.value = listOf(item) + _tasks.value
        saveTasks()
        return Result.success(Unit)
    }

    override suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        val status = if (completed) TaskStatus.DONE.code else TaskStatus.TODO.code
        _tasks.value = _tasks.value.map {
            if (it.id == taskId) it.copy(completed = completed, status = status) else it
        }
        saveTasks()
        return Result.success(Unit)
    }

    override suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Result<Unit> {
        _tasks.value = _tasks.value.map {
            if (it.id == taskId) it.copy(completed = status == TaskStatus.DONE, status = status.code) else it
        }
        saveTasks()
        return Result.success(Unit)
    }

    override suspend fun completeAllTodayTasks(todayTaskIds: List<String>): Result<Unit> {
        val idSet = todayTaskIds.toSet()
        _tasks.value = _tasks.value.map {
            if (it.id in idSet) it.copy(completed = true, status = TaskStatus.DONE.code) else it
        }
        saveTasks()
        return Result.success(Unit)
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> {
        _tasks.value = _tasks.value.filterNot { it.id == taskId }
        saveTasks()
        return Result.success(Unit)
    }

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
        val cleanTitle = title.trim().ifBlank { "Untitled note" }.take(200)
        val cleanBody = body.trim().take(4000)
        val cleanTag = tag.trim().ifBlank {
            when (mode) {
                NoteMode.CHECKLIST -> "Checklist"
                NoteMode.IDEA -> "Ideas"
                NoteMode.NOTE -> "Note"
            }
        }.take(40)
        val cleanChecklist = checklistItems.filter { it.text.isNotBlank() }.take(30)
            .map { ChecklistEntry(it.text.trim(), it.done) }

        if (noteId.isNullOrBlank()) {
            val created = NoteItem(
                id = "note_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                body = cleanBody,
                mode = mode.code,
                color = color.code,
                tag = cleanTag,
                dateLabel = "Today",
                pinned = pinned,
                checklistItems = cleanChecklist
            )
            _notes.value = listOf(created) + _notes.value
        } else {
            _notes.value = _notes.value.map {
                if (it.id == noteId) {
                    it.copy(
                        title = cleanTitle,
                        body = cleanBody,
                        mode = mode.code,
                        color = color.code,
                        tag = cleanTag,
                        dateLabel = "Today",
                        pinned = pinned,
                        checklistItems = cleanChecklist
                    )
                } else it
            }
        }
        saveNotes()
        return Result.success(Unit)
    }

    override suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
        _notes.value = _notes.value.map { if (it.id == noteId) it.copy(pinned = pinned) else it }
        saveNotes()
        return Result.success(Unit)
    }

    override suspend fun toggleNoteChecklistItem(note: NoteItem, itemIndex: Int): Result<Unit> {
        _notes.value = _notes.value.map { current ->
            if (current.id == note.id && itemIndex in current.checklistItems.indices) {
                val updated = current.checklistItems.mapIndexed { idx, entry ->
                    if (idx == itemIndex) entry.copy(done = !entry.done) else entry
                }
                current.copy(checklistItems = updated)
            } else current
        }
        saveNotes()
        return Result.success(Unit)
    }

    override suspend fun deleteNote(noteId: String): Result<Unit> {
        _notes.value = _notes.value.filterNot { it.id == noteId }
        saveNotes()
        return Result.success(Unit)
    }

    override suspend fun toggleRoutine(routine: RoutineItem): Result<Unit> {
        _routines.value = _routines.value.map { current ->
            if (current.id == routine.id) {
                val nextDone = !current.doneToday
                val nextStreak = if (nextDone) (current.streakDays + 1).coerceAtMost(10000)
                else (current.streakDays - 1).coerceAtLeast(0)
                current.copy(doneToday = nextDone, streakDays = nextStreak)
            } else current
        }
        saveRoutines()
        return Result.success(Unit)
    }

    override suspend fun addRoutine(title: String, timeLabel: String, kind: RoutineKind): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Routine title cannot be empty"))
        val item = RoutineItem(
            id = "routine_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            timeLabel = timeLabel.trim().ifBlank { "09:00" }.take(20),
            kind = kind.code,
            doneToday = false,
            streakDays = 0
        )
        _routines.value = _routines.value + item
        saveRoutines()
        return Result.success(Unit)
    }

    override suspend fun toggleOccasionPrep(occasion: OccasionItem, prepIndex: Int): Result<Unit> {
        _occasions.value = _occasions.value.map { current ->
            if (current.id == occasion.id && prepIndex in current.prepItems.indices) {
                val updated = current.prepItems.mapIndexed { idx, entry ->
                    if (idx == prepIndex) entry.copy(done = !entry.done) else entry
                }
                current.copy(prepItems = updated)
            } else current
        }
        saveOccasions()
        return Result.success(Unit)
    }

    override suspend fun addOccasion(
        title: String,
        category: OccasionCategory,
        dateLabel: String,
        daysAway: Int,
        reminderNote: String,
        prepLabels: List<String>
    ): Result<Unit> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Occasion title cannot be empty"))
        val item = OccasionItem(
            id = "occ_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            category = category.code,
            dateLabel = dateLabel.trim().ifBlank { "Upcoming" }.take(40),
            daysAway = daysAway.coerceIn(0, 3660),
            reminderNote = reminderNote.trim().ifBlank { "Reminder 1 day before" }.take(200),
            prepItems = prepLabels.map { it.trim() }.filter { it.isNotEmpty() }.take(15).map { PrepEntry(it, false) }
        )
        _occasions.value = (_occasions.value + item).sortedBy { it.daysAway }
        saveOccasions()
        return Result.success(Unit)
    }

    override suspend fun logQuickExpense(
        monthKey: String,
        currentBudget: MonthlyBudget,
        amount: Int,
        categoryId: String?
    ): Result<Unit> {
        val targetCatId = categoryId ?: currentBudget.categories.firstOrNull { it.id == "groceries" }?.id
            ?: currentBudget.categories.firstOrNull()?.id
        _budgets.value = _budgets.value.map { b ->
            if (b.id == monthKey) {
                val newSpent = (b.spent + amount).coerceIn(0, 100000000)
                val updatedCats = b.categories.map { cat ->
                    val catSpent = if (cat.id == targetCatId) (cat.spent + amount).coerceIn(0, 100000000) else cat.spent
                    val diff = cat.limit - catSpent
                    val subtitle = if (cat.id == "rent") cat.subtitle
                    else if (diff >= 0) "₹${formatInr(diff)} left"
                    else "₹${formatInr(-diff)} over plan"
                    cat.copy(spent = catSpent, subtitle = subtitle)
                }
                b.copy(spent = newSpent, categories = updatedCats)
            } else b
        }
        saveBudgets()
        return Result.success(Unit)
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
        _budgets.value = _budgets.value.map { b ->
            if (b.id == monthKey) {
                b.copy(
                    monthLabel = monthLabel.take(40),
                    monthOrder = monthOrder.coerceIn(200001, 210012),
                    takeHome = takeHome.coerceIn(0, 100000000),
                    spent = spent.coerceIn(0, 100000000),
                    saved = saved.coerceIn(0, 100000000),
                    categories = categories.take(20)
                )
            } else b
        }
        saveBudgets()
        return Result.success(Unit)
    }

    override suspend fun addGrocery(name: String, unit: String, price: Int, store: String): Result<Unit> {
        val cleanName = name.trim().take(120)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Item name cannot be empty"))
        val item = GroceryItem(
            id = "groc_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            unit = unit.trim().ifBlank { "1 pc" }.take(40),
            price = price.coerceIn(0, 1000000),
            store = store.trim().take(80)
        )
        _groceries.value = listOf(item) + _groceries.value
        saveGroceries()
        return Result.success(Unit)
    }

    override suspend fun deleteGrocery(groceryId: String): Result<Unit> {
        _groceries.value = _groceries.value.filterNot { it.id == groceryId }
        saveGroceries()
        return Result.success(Unit)
    }

    override suspend fun recordFocusSession(
        minutesCompleted: Int,
        currentMinutesToday: Int,
        currentSessionsToday: Int
    ): Result<Unit> {
        val current = _profile.value ?: UserProfile(id = "local_guest", userId = "local_guest")
        _profile.value = current.copy(
            focusMinutesToday = (currentMinutesToday + minutesCompleted).coerceIn(0, 1440),
            focusSessionsToday = (currentSessionsToday + 1).coerceIn(0, 100)
        )
        saveProfile()
        return Result.success(Unit)
    }

    override suspend fun saveDockTabs(tabs: List<DockTabId>): Result<Unit> {
        val current = _profile.value ?: UserProfile(id = "local_guest", userId = "local_guest")
        _profile.value = current.copy(dockTabs = tabs.take(4).map { it.code })
        saveProfile()
        return Result.success(Unit)
    }

    override suspend fun updateSettings(
        displayName: String,
        liquidGlassEnabled: Boolean,
        alertsEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit> {
        val current = _profile.value ?: UserProfile(id = "local_guest", userId = "local_guest")
        _profile.value = current.copy(
            displayName = displayName.trim().ifBlank { "Ayan" }.take(80),
            liquidGlassEnabled = liquidGlassEnabled,
            alertsEnabled = alertsEnabled,
            hapticsEnabled = hapticsEnabled
        )
        saveProfile()
        return Result.success(Unit)
    }

    // ---- JSON PERSISTENCE ----

    private fun loadFromPrefs() {
        if (!prefs.getBoolean(KEY_SEEDED, false)) return
        prefs.getString(KEY_PROFILE, null)?.let { json ->
            runCatching { _profile.value = decodeProfile(JSONObject(json)) }
        }
        prefs.getString(KEY_TASKS, null)?.let { json ->
            runCatching { _tasks.value = decodeTasks(JSONArray(json)) }
        }
        prefs.getString(KEY_NOTES, null)?.let { json ->
            runCatching { _notes.value = decodeNotes(JSONArray(json)) }
        }
        prefs.getString(KEY_ROUTINES, null)?.let { json ->
            runCatching { _routines.value = decodeRoutines(JSONArray(json)) }
        }
        prefs.getString(KEY_OCCASIONS, null)?.let { json ->
            runCatching { _occasions.value = decodeOccasions(JSONArray(json)) }
        }
        prefs.getString(KEY_BUDGETS, null)?.let { json ->
            runCatching { _budgets.value = decodeBudgets(JSONArray(json)) }
        }
        prefs.getString(KEY_GROCERIES, null)?.let { json ->
            runCatching { _groceries.value = decodeGroceries(JSONArray(json)) }
        }
    }

    private fun saveAllToPrefs() {
        prefs.edit()
            .putBoolean(KEY_SEEDED, true)
            .putString(KEY_PROFILE, encodeProfile(_profile.value ?: UserProfile()).toString())
            .putString(KEY_TASKS, encodeTasks(_tasks.value).toString())
            .putString(KEY_NOTES, encodeNotes(_notes.value).toString())
            .putString(KEY_ROUTINES, encodeRoutines(_routines.value).toString())
            .putString(KEY_OCCASIONS, encodeOccasions(_occasions.value).toString())
            .putString(KEY_BUDGETS, encodeBudgets(_budgets.value).toString())
            .putString(KEY_GROCERIES, encodeGroceries(_groceries.value).toString())
            .apply()
    }

    private fun saveProfile() {
        prefs.edit().putString(KEY_PROFILE, encodeProfile(_profile.value ?: UserProfile()).toString()).apply()
        notifyWidgets()
    }
    private fun saveTasks() {
        prefs.edit().putString(KEY_TASKS, encodeTasks(_tasks.value).toString()).apply()
        notifyWidgets()
    }
    private fun saveNotes() {
        prefs.edit().putString(KEY_NOTES, encodeNotes(_notes.value).toString()).apply()
        notifyWidgets()
    }
    private fun saveRoutines() {
        prefs.edit().putString(KEY_ROUTINES, encodeRoutines(_routines.value).toString()).apply()
        notifyWidgets()
    }
    private fun saveOccasions() {
        prefs.edit().putString(KEY_OCCASIONS, encodeOccasions(_occasions.value).toString()).apply()
        notifyWidgets()
    }
    private fun saveBudgets() {
        prefs.edit().putString(KEY_BUDGETS, encodeBudgets(_budgets.value).toString()).apply()
        notifyWidgets()
    }
    private fun saveGroceries() {
        prefs.edit().putString(KEY_GROCERIES, encodeGroceries(_groceries.value).toString()).apply()
        notifyWidgets()
    }

    private fun encodeProfile(p: UserProfile) = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("liquidGlassEnabled", p.liquidGlassEnabled)
        put("alertsEnabled", p.alertsEnabled)
        put("hapticsEnabled", p.hapticsEnabled)
        put("focusMinutesToday", p.focusMinutesToday)
        put("focusSessionsToday", p.focusSessionsToday)
        put("streakDays", p.streakDays)
        put("dockTabs", JSONArray(p.dockTabs))
        put("seeded", p.seeded)
    }

    private fun decodeProfile(o: JSONObject): UserProfile {
        val tabsArr = o.optJSONArray("dockTabs")
        val tabs = if (tabsArr != null) List(tabsArr.length()) { tabsArr.optString(it) } else DockTabId.defaultMiddleTabs.map { it.code }
        return UserProfile(
            id = o.optString("id", "local_guest"),
            userId = o.optString("userId", "local_guest"),
            displayName = o.optString("displayName", "Ayan"),
            liquidGlassEnabled = o.optBoolean("liquidGlassEnabled", true),
            alertsEnabled = o.optBoolean("alertsEnabled", true),
            hapticsEnabled = o.optBoolean("hapticsEnabled", true),
            focusMinutesToday = o.optInt("focusMinutesToday", 45),
            focusSessionsToday = o.optInt("focusSessionsToday", 2),
            streakDays = o.optInt("streakDays", 12),
            dockTabs = tabs,
            seeded = o.optBoolean("seeded", true)
        )
    }

    private fun encodeTasks(list: List<TaskItem>) = JSONArray().apply {
        list.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("quadrant", t.quadrant)
                put("dueDateLabel", t.dueDateLabel)
                put("timeLabel", t.timeLabel)
                put("status", t.status)
                put("completed", t.completed)
                put("remindMe", t.remindMe)
                put("repeatDaily", t.repeatDaily)
                put("noteText", t.noteText)
            })
        }
    }

    private fun decodeTasks(arr: JSONArray): List<TaskItem> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        TaskItem(
            id = o.optString("id"),
            title = o.optString("title"),
            quadrant = o.optString("quadrant", "Q1"),
            dueDateLabel = o.optString("dueDateLabel", "Today"),
            timeLabel = o.optString("timeLabel", ""),
            status = o.optString("status", "TODO"),
            completed = o.optBoolean("completed", false),
            remindMe = o.optBoolean("remindMe", false),
            repeatDaily = o.optBoolean("repeatDaily", false),
            noteText = o.optString("noteText", "")
        )
    }

    private fun encodeNotes(list: List<NoteItem>) = JSONArray().apply {
        list.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("body", n.body)
                put("mode", n.mode)
                put("color", n.color)
                put("tag", n.tag)
                put("dateLabel", n.dateLabel)
                put("pinned", n.pinned)
                put("checklistItems", JSONArray().apply {
                    n.checklistItems.forEach { c ->
                        put(JSONObject().apply {
                            put("text", c.text)
                            put("done", c.done)
                        })
                    }
                })
            })
        }
    }

    private fun decodeNotes(arr: JSONArray): List<NoteItem> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val checksArr = o.optJSONArray("checklistItems") ?: JSONArray()
        val checks = List(checksArr.length()) { j ->
            val co = checksArr.getJSONObject(j)
            ChecklistEntry(co.optString("text"), co.optBoolean("done", false))
        }
        NoteItem(
            id = o.optString("id"),
            title = o.optString("title"),
            body = o.optString("body"),
            mode = o.optString("mode", "NOTE"),
            color = o.optString("color", "SKY"),
            tag = o.optString("tag", ""),
            dateLabel = o.optString("dateLabel", "Today"),
            pinned = o.optBoolean("pinned", false),
            checklistItems = checks
        )
    }

    private fun encodeRoutines(list: List<RoutineItem>) = JSONArray().apply {
        list.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("timeLabel", r.timeLabel)
                put("kind", r.kind)
                put("doneToday", r.doneToday)
                put("streakDays", r.streakDays)
            })
        }
    }

    private fun decodeRoutines(arr: JSONArray): List<RoutineItem> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        RoutineItem(
            id = o.optString("id"),
            title = o.optString("title"),
            timeLabel = o.optString("timeLabel", "08:00"),
            kind = o.optString("kind", "HABIT"),
            doneToday = o.optBoolean("doneToday", false),
            streakDays = o.optInt("streakDays", 0)
        )
    }

    private fun encodeOccasions(list: List<OccasionItem>) = JSONArray().apply {
        list.forEach { occ ->
            put(JSONObject().apply {
                put("id", occ.id)
                put("title", occ.title)
                put("category", occ.category)
                put("dateLabel", occ.dateLabel)
                put("daysAway", occ.daysAway)
                put("reminderNote", occ.reminderNote)
                put("prepItems", JSONArray().apply {
                    occ.prepItems.forEach { p ->
                        put(JSONObject().apply {
                            put("label", p.label)
                            put("done", p.done)
                        })
                    }
                })
            })
        }
    }

    private fun decodeOccasions(arr: JSONArray): List<OccasionItem> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val prepArr = o.optJSONArray("prepItems") ?: JSONArray()
        val preps = List(prepArr.length()) { j ->
            val po = prepArr.getJSONObject(j)
            PrepEntry(po.optString("label"), po.optBoolean("done", false))
        }
        OccasionItem(
            id = o.optString("id"),
            title = o.optString("title"),
            category = o.optString("category", "BIRTHDAY"),
            dateLabel = o.optString("dateLabel"),
            daysAway = o.optInt("daysAway", 0),
            reminderNote = o.optString("reminderNote"),
            prepItems = preps
        )
    }

    private fun encodeBudgets(list: List<MonthlyBudget>) = JSONArray().apply {
        list.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("monthLabel", b.monthLabel)
                put("monthOrder", b.monthOrder)
                put("takeHome", b.takeHome)
                put("spent", b.spent)
                put("saved", b.saved)
                put("categories", JSONArray().apply {
                    b.categories.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("subtitle", c.subtitle)
                            put("spent", c.spent)
                            put("limit", c.limit)
                            put("iconKey", c.iconKey)
                        })
                    }
                })
            })
        }
    }

    private fun decodeBudgets(arr: JSONArray): List<MonthlyBudget> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val catsArr = o.optJSONArray("categories") ?: JSONArray()
        val cats = List(catsArr.length()) { j ->
            val co = catsArr.getJSONObject(j)
            BudgetCategoryEntry(
                id = co.optString("id"),
                name = co.optString("name"),
                subtitle = co.optString("subtitle"),
                spent = co.optInt("spent", 0),
                limit = co.optInt("limit", 0),
                iconKey = co.optString("iconKey", "HOME")
            )
        }
        MonthlyBudget(
            id = o.optString("id"),
            monthLabel = o.optString("monthLabel"),
            monthOrder = o.optInt("monthOrder", 202612),
            takeHome = o.optInt("takeHome", 65000),
            spent = o.optInt("spent", 0),
            saved = o.optInt("saved", 0),
            categories = cats
        )
    }

    private fun encodeGroceries(list: List<GroceryItem>) = JSONArray().apply {
        list.forEach { g ->
            put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("unit", g.unit)
                put("price", g.price)
                put("store", g.store)
            })
        }
    }

    private fun decodeGroceries(arr: JSONArray): List<GroceryItem> = List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        GroceryItem(
            id = o.optString("id"),
            name = o.optString("name"),
            unit = o.optString("unit"),
            price = o.optInt("price", 0),
            store = o.optString("store", "")
        )
    }

    companion object {
        private const val KEY_SEEDED = "seeded"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_TASKS = "tasks_json"
        private const val KEY_NOTES = "notes_json"
        private const val KEY_ROUTINES = "routines_json"
        private const val KEY_OCCASIONS = "occasions_json"
        private const val KEY_BUDGETS = "budgets_json"
        private const val KEY_GROCERIES = "groceries_json"
    }
}
