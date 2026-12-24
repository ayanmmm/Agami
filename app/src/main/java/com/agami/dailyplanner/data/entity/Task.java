package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A Planner task (Eisenhower matrix item). Recurring series are stored once;
 * per-occurrence completion lives in {@link TaskOccurrence}.
 */
@Entity(tableName = "tasks",
        indices = {@Index("dueEpochMs"), @Index("priorityQuadrant"), @Index("status")})
public class Task {

    public static final int STATUS_NOT_STARTED = 0;
    public static final int STATUS_IN_PROGRESS = 1;
    public static final int STATUS_COMPLETED = 2;

    /** Eisenhower quadrants: 1 = urgent & important, 2 = urgent not important,
     *  3 = not urgent important, 4 = not urgent not important. */
    public static final int Q_DO_FIRST = 1;
    public static final int Q_DELEGATE = 2;
    public static final int Q_SCHEDULE = 3;
    public static final int Q_LOW = 4;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull @ColumnInfo(name = "title")
    public String title = "";

    @ColumnInfo(name = "description")
    public String description = "";

    /** 1..4 see quadrant constants. */
    @ColumnInfo(name = "priorityQuadrant")
    public int priorityQuadrant = Q_SCHEDULE;

    /** Optional start time (epoch ms). 0 = unset. */
    @ColumnInfo(name = "startEpochMs")
    public long startEpochMs = 0L;

    /** Optional due date-time (epoch ms). 0 = unscheduled. */
    @NonNull @ColumnInfo(name = "dueEpochMs")
    public long dueEpochMs = 0L;

    @ColumnInfo(name = "category")
    public String category = "";

    @ColumnInfo(name = "labels")
    public String labels = "";

    @ColumnInfo(name = "estimatedMinutes")
    public int estimatedMinutes = 0;

    @ColumnInfo(name = "status")
    public int status = STATUS_NOT_STARTED;

    /** Recurrence: 0 = none, else a {@link com.agami.dailyplanner.data.Recurrence} type. */
    @ColumnInfo(name = "repeats")
    public int repeats = 0;

    /** For repeats==weekday: bitmask Mon..Sun. */
    @ColumnInfo(name = "repeatWeekdays")
    public int repeatWeekdays = 0;

    /** Optional recurrence end date (epoch day). 0 = no end. */
    @ColumnInfo(name = "repeatUntilEpochDay")
    public long repeatUntilEpochDay = 0L;

    /** Optional one-time reminder (epoch ms). 0 = none. */
    @ColumnInfo(name = "reminderEpochMs")
    public long reminderEpochMs = 0L;

    @ColumnInfo(name = "archived")
    public boolean archived = false;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();

    public Task() {
    }

    @Ignore
    public Task(String title, int quadrant, long dueEpochMs) {
        this.title = title;
        this.priorityQuadrant = quadrant;
        this.dueEpochMs = dueEpochMs;
    }
}
