package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A completed (or abandoned) focus or break session. Paused time is excluded
 * from {@code activeDurationMs}.
 */
@Entity(tableName = "focus_sessions", indices = {@Index("dayEpochDay")})
public class FocusSession {

    public static final int TYPE_FOCUS = 0;
    public static final int TYPE_BREAK = 1;

    public static final int STATUS_COMPLETED = 0;
    public static final int STATUS_STOPPED = 1;
    public static final int STATUS_ABANDONED = 2;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "type")
    public int type = TYPE_FOCUS;

    @ColumnInfo(name = "plannedMinutes")
    public int plannedMinutes;

    /** Actual active (non-paused) focus time in ms. */
    @ColumnInfo(name = "activeDurationMs")
    public long activeDurationMs;

    @ColumnInfo(name = "startedAt")
    public long startedAt;

    @ColumnInfo(name = "endedAt")
    public long endedAt;

    @ColumnInfo(name = "dayEpochDay")
    public long dayEpochDay;

    @ColumnInfo(name = "label")
    public String label = "";

    /** Optional linked Planner task id, 0 = none. */
    @ColumnInfo(name = "linkedTaskId")
    public long linkedTaskId;

    @ColumnInfo(name = "status")
    public int status = STATUS_COMPLETED;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();
}
