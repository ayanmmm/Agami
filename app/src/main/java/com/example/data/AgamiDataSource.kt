package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

interface AgamiDataSource {
    fun observeProfile(): Flow<UserProfile?>
    fun observeTasks(): Flow<List<TaskItem>>
    fun observeNotes(): Flow<List<NoteItem>>
    fun observeRoutines(): Flow<List<RoutineItem>>
    fun observeOccasions(): Flow<List<OccasionItem>>
    fun observeBudgets(): Flow<List<MonthlyBudget>>
    fun observeGroceries(): Flow<List<GroceryItem>>

    suspend fun seedStarterDataIfNeeded(displayName: String): Result<Unit>

    suspend fun addTask(
        title: String,
        quadrant: TaskQuadrant,
        dueDateLabel: String,
        timeLabel: String = "",
        remindMe: Boolean = false,
        repeatDaily: Boolean = false,
        noteText: String = ""
    ): Result<Unit>

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit>
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus): Result<Unit>
    suspend fun completeAllTodayTasks(todayTaskIds: List<String>): Result<Unit>
    suspend fun deleteTask(taskId: String): Result<Unit>

    suspend fun saveNote(
        noteId: String?,
        title: String,
        body: String,
        mode: NoteMode,
        color: NoteColorTint,
        tag: String,
        pinned: Boolean,
        checklistItems: List<ChecklistEntry>
    ): Result<Unit>

    suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit>
    suspend fun toggleNoteChecklistItem(note: NoteItem, itemIndex: Int): Result<Unit>
    suspend fun deleteNote(noteId: String): Result<Unit>

    suspend fun toggleRoutine(routine: RoutineItem): Result<Unit>
    suspend fun addRoutine(title: String, timeLabel: String, kind: RoutineKind): Result<Unit>

    suspend fun toggleOccasionPrep(occasion: OccasionItem, prepIndex: Int): Result<Unit>
    suspend fun addOccasion(
        title: String,
        category: OccasionCategory,
        dateLabel: String,
        daysAway: Int,
        reminderNote: String,
        prepLabels: List<String>
    ): Result<Unit>

    suspend fun logQuickExpense(
        monthKey: String,
        currentBudget: MonthlyBudget,
        amount: Int,
        categoryId: String? = null
    ): Result<Unit>

    suspend fun updateMonthlyBudget(
        monthKey: String,
        monthLabel: String,
        monthOrder: Int,
        takeHome: Int,
        spent: Int,
        saved: Int,
        categories: List<BudgetCategoryEntry>
    ): Result<Unit>

    suspend fun addGrocery(name: String, unit: String, price: Int, store: String): Result<Unit>
    suspend fun deleteGrocery(groceryId: String): Result<Unit>

    suspend fun recordFocusSession(
        minutesCompleted: Int,
        currentMinutesToday: Int,
        currentSessionsToday: Int
    ): Result<Unit>

    suspend fun saveDockTabs(tabs: List<DockTabId>): Result<Unit>

    suspend fun updateSettings(
        displayName: String,
        liquidGlassEnabled: Boolean,
        alertsEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit>
}

object AuthPreferences {
    private const val PREFS_NAME = "agami_auth_prefs"
    private const val KEY_SKIPPED_LOGIN = "skipped_login"

    fun isLoginSkipped(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SKIPPED_LOGIN, false)
    }

    fun setLoginSkipped(context: Context, skipped: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SKIPPED_LOGIN, skipped)
            .apply()
    }
}

object StarterFixtures {
    fun starterTaskModels(): List<TaskItem> = listOf(
        TaskItem(id = "task_1", title = "Finalize Q4 budget", quadrant = "Q1", dueDateLabel = "Today", timeLabel = "17:00", status = "TODO", completed = false, remindMe = true),
        TaskItem(id = "task_2", title = "Confirm dentist slot", quadrant = "Q1", dueDateLabel = "Today", timeLabel = "14:30", status = "IN_PROGRESS", completed = false, remindMe = true),
        TaskItem(id = "task_3", title = "Pick up locker parcel", quadrant = "Q2", dueDateLabel = "Today", timeLabel = "19:00", status = "TODO", completed = false),
        TaskItem(id = "task_4", title = "Weekend trip packing", quadrant = "Q3", dueDateLabel = "Thu", timeLabel = "", status = "TODO", completed = false),
        TaskItem(id = "task_5", title = "Review reading notes", quadrant = "Q3", dueDateLabel = "Sat", timeLabel = "", status = "TODO", completed = false),
        TaskItem(id = "task_6", title = "Organize studio cables", quadrant = "Q4", dueDateLabel = "Anytime", timeLabel = "", status = "TODO", completed = false)
    )

    fun starterNoteModels(): List<NoteItem> = listOf(
        NoteItem(
            id = "note_1",
            title = "Weekend Trip",
            body = "",
            mode = "CHECKLIST",
            color = "SKY",
            tag = "Travel",
            dateLabel = "Today",
            pinned = true,
            checklistItems = listOf(
                ChecklistEntry("Passport & ID", true),
                ChecklistEntry("Phone charger", true),
                ChecklistEntry("Rain jacket", false),
                ChecklistEntry("Sunglasses", false)
            )
        ),
        NoteItem(
            id = "note_2",
            title = "Reading List",
            body = "The Design of Everyday Things, Four Thousand Weeks, Deep Work.",
            mode = "IDEA",
            color = "PEACH",
            tag = "Ideas",
            dateLabel = "Today",
            pinned = true
        ),
        NoteItem(
            id = "note_3",
            title = "Studio Notes",
            body = "Frosted glass cards over pastel gradients keep focus calm and airy.",
            mode = "NOTE",
            color = "LAVENDER",
            tag = "Work",
            dateLabel = "12 Dec",
            pinned = false
        ),
        NoteItem(
            id = "note_4",
            title = "Masala Chai",
            body = "Crushed cardamom, fresh ginger, Assam tea leaves, oat milk.",
            mode = "NOTE",
            color = "MINT",
            tag = "Recipe",
            dateLabel = "10 Dec",
            pinned = false
        ),
        NoteItem(
            id = "note_5",
            title = "Gift Ideas",
            body = "",
            mode = "CHECKLIST",
            color = "SAND",
            tag = "Gifts",
            dateLabel = "9 Dec",
            pinned = false,
            checklistItems = listOf(
                ChecklistEntry("Pour-over kettle", false),
                ChecklistEntry("Linen journal", true)
            )
        ),
        NoteItem(
            id = "note_6",
            title = "Dentist Call",
            body = "Confirm cleaning slot for next week.",
            mode = "NOTE",
            color = "NEUTRAL",
            tag = "Mon, 09:30",
            dateLabel = "Mon, 09:30",
            pinned = false
        )
    )

    fun starterRoutineModels(): List<RoutineItem> = listOf(
        RoutineItem(id = "routine_1", title = "Hydration", timeLabel = "08:00", kind = "HABIT", doneToday = true, streakDays = 12),
        RoutineItem(id = "routine_2", title = "Vitamin D3", timeLabel = "13:00", kind = "MEDICINE", doneToday = false, streakDays = 7)
    )

    fun starterOccasionModels(): List<OccasionItem> = listOf(
        OccasionItem(
            id = "occ_1",
            title = "Mom's Birthday",
            category = "BIRTHDAY",
            dateLabel = "20 Dec",
            daysAway = 3,
            reminderNote = "Birthday · Yearly · Reminder 1 day before",
            prepItems = listOf(PrepEntry("Gift", true), PrepEntry("Card", false), PrepEntry("Cake", false))
        ),
        OccasionItem(
            id = "occ_2",
            title = "Dad's Retirement Dinner",
            category = "BIRTHDAY",
            dateLabel = "28 Dec",
            daysAway = 13,
            reminderNote = "Family celebration · Reminder 2 days before",
            prepItems = listOf(PrepEntry("RSVP", false))
        ),
        OccasionItem(
            id = "occ_3",
            title = "New Year's Eve",
            category = "HOLIDAY",
            dateLabel = "31 Dec",
            daysAway = 16,
            reminderNote = "Holiday · Reminder 1 day before",
            prepItems = listOf(PrepEntry("Plans", false))
        ),
        OccasionItem(
            id = "occ_4",
            title = "Priya & Rohan Anniversary",
            category = "ANNIVERSARY",
            dateLabel = "14 Jan",
            daysAway = 30,
            reminderNote = "Yearly · Reminder 3 days before",
            prepItems = listOf(PrepEntry("Gift", true))
        )
    )

    fun starterBudgetModels(): List<MonthlyBudget> = listOf(
        MonthlyBudget(
            id = "2026-11",
            monthLabel = "November 2026",
            monthOrder = 202611,
            takeHome = 65000,
            spent = 42600,
            saved = 10000,
            categories = listOf(
                BudgetCategoryEntry("rent", "Rent / Home EMI", "Paid on 5th", 18000, 18000, "HOME"),
                BudgetCategoryEntry("groceries", "Groceries", "₹1,200 left", 6800, 8000, "GROCERIES"),
                BudgetCategoryEntry("transport", "Transport", "₹200 left", 2800, 3000, "TRANSPORT"),
                BudgetCategoryEntry("utilities", "Utilities & phone", "₹800 left", 2200, 3000, "UTILITIES")
            )
        ),
        MonthlyBudget(
            id = "2026-12",
            monthLabel = "December 2026",
            monthOrder = 202612,
            takeHome = 65000,
            spent = 28500,
            saved = 10000,
            categories = listOf(
                BudgetCategoryEntry("rent", "Rent / Home EMI", "Paid on 5th", 18000, 18000, "HOME"),
                BudgetCategoryEntry("groceries", "Groceries", "₹2,800 left", 5200, 8000, "GROCERIES"),
                BudgetCategoryEntry("transport", "Transport", "₹500 over plan", 3500, 3000, "TRANSPORT"),
                BudgetCategoryEntry("utilities", "Utilities & phone", "₹1,200 left", 1800, 3000, "UTILITIES")
            )
        ),
        MonthlyBudget(
            id = "2027-01",
            monthLabel = "January 2027",
            monthOrder = 202701,
            takeHome = 65000,
            spent = 0,
            saved = 10000,
            categories = listOf(
                BudgetCategoryEntry("rent", "Rent / Home EMI", "Upcoming on 5th", 0, 18000, "HOME"),
                BudgetCategoryEntry("groceries", "Groceries", "₹8,000 left", 0, 8000, "GROCERIES"),
                BudgetCategoryEntry("transport", "Transport", "₹3,000 left", 0, 3000, "TRANSPORT"),
                BudgetCategoryEntry("utilities", "Utilities & phone", "₹3,000 left", 0, 3000, "UTILITIES")
            )
        )
    )

    fun starterGroceryModels(): List<GroceryItem> = listOf(
        GroceryItem(id = "groc_1", name = "Oat Milk", unit = "1 L", price = 240, store = "Nature's Basket"),
        GroceryItem(id = "groc_2", name = "Assam Tea Leaves", unit = "250 g", price = 320, store = "Local Roaster"),
        GroceryItem(id = "groc_3", name = "Greek Yogurt", unit = "400 g", price = 185, store = "FreshMart"),
        GroceryItem(id = "groc_4", name = "Avocados", unit = "2 pcs", price = 260, store = "FreshMart")
    )
}
