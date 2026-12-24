package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TaskQuadrant(
    val code: String,
    val label: String,
    val subtitle: String
) {
    Q1("Q1", "Do First", "Urgent & Important"),
    Q2("Q2", "Delegate", "Urgent only"),
    Q3("Q3", "Schedule", "Important only"),
    Q4("Q4", "Later", "Low urgency");

    companion object {
        fun fromCode(code: String?): TaskQuadrant =
            entries.firstOrNull { it.code == code } ?: Q1
    }
}

enum class TaskStatus(val code: String) {
    TODO("TODO"),
    IN_PROGRESS("IN_PROGRESS"),
    DONE("DONE");

    companion object {
        fun fromCode(code: String?): TaskStatus =
            entries.firstOrNull { it.code == code } ?: TODO
    }
}

enum class NoteMode(val code: String, val label: String) {
    NOTE("NOTE", "Note"),
    CHECKLIST("CHECKLIST", "Checklist"),
    IDEA("IDEA", "Idea");

    companion object {
        fun fromCode(code: String?): NoteMode =
            entries.firstOrNull { it.code == code } ?: NOTE
    }
}

enum class NoteColorTint(val code: String, val label: String) {
    SKY("SKY", "Sky"),
    PEACH("PEACH", "Peach"),
    LAVENDER("LAVENDER", "Lavender"),
    MINT("MINT", "Mint"),
    SAND("SAND", "Sand"),
    NEUTRAL("NEUTRAL", "Neutral");

    companion object {
        fun fromCode(code: String?): NoteColorTint =
            entries.firstOrNull { it.code == code } ?: SKY
    }
}

enum class RoutineKind(val code: String, val label: String) {
    HABIT("HABIT", "Habit"),
    MEDICINE("MEDICINE", "Medicine");

    companion object {
        fun fromCode(code: String?): RoutineKind =
            entries.firstOrNull { it.code == code } ?: HABIT
    }
}

enum class OccasionCategory(val code: String, val label: String) {
    BIRTHDAY("BIRTHDAY", "Birthday"),
    ANNIVERSARY("ANNIVERSARY", "Anniversary"),
    HOLIDAY("HOLIDAY", "Holiday");

    companion object {
        fun fromCode(code: String?): OccasionCategory =
            entries.firstOrNull { it.code == code } ?: BIRTHDAY
    }
}

enum class DockTabId(val code: String, val label: String) {
    NOTE("NOTE", "Note"),
    PLANNER("PLANNER", "Planner"),
    FOCUS("FOCUS", "Focus"),
    BUDGET("BUDGET", "Budget"),
    ROUTINES("ROUTINES", "Routines"),
    OCCASIONS("OCCASIONS", "Occasions"),
    GROCERIES("GROCERIES", "Groceries"),
    CALENDAR("CALENDAR", "Calendar");

    companion object {
        val defaultMiddleTabs = listOf(NOTE, PLANNER, FOCUS, BUDGET)
        fun fromCode(code: String?): DockTabId? =
            entries.firstOrNull { it.code == code }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Ayan",
    val liquidGlassEnabled: Boolean = true,
    val alertsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val focusMinutesToday: Int = 45,
    val focusSessionsToday: Int = 2,
    val streakDays: Int = 12,
    val notesListView: Boolean = false,
    val dockTabs: List<String> = listOf("NOTE", "PLANNER", "FOCUS", "BUDGET"),
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val quadrant: String = "Q1",
    val dueDateLabel: String = "Today",
    val timeLabel: String = "",
    val status: String = "TODO",
    val completed: Boolean = false,
    val remindMe: Boolean = false,
    val repeatDaily: Boolean = false,
    val noteText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChecklistEntry(
    val text: String = "",
    val done: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val mode: String = "NOTE",
    val color: String = "SKY",
    val tag: String = "",
    val dateLabel: String = "Today",
    val pinned: Boolean = false,
    val checklistItems: List<ChecklistEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoutineItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val timeLabel: String = "08:00",
    val kind: String = "HABIT",
    val doneToday: Boolean = false,
    val streakDays: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrepEntry(
    val label: String = "",
    val done: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class OccasionItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "BIRTHDAY",
    val dateLabel: String = "",
    val daysAway: Int = 0,
    val reminderNote: String = "Reminder 1 day before",
    val prepItems: List<PrepEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetCategoryEntry(
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val spent: Int = 0,
    val limit: Int = 0,
    val iconKey: String = "HOME"
)

@Keep
@IgnoreExtraProperties
data class MonthlyBudget(
    @DocumentId val id: String = "",
    val monthLabel: String = "December 2026",
    val monthOrder: Int = 202612,
    val takeHome: Int = 65000,
    val spent: Int = 28500,
    val saved: Int = 10000,
    val categories: List<BudgetCategoryEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroceryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val unit: String = "",
    val price: Int = 0,
    val store: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
