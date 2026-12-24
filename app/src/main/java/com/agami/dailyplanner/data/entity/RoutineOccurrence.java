package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;

/**
 * One scheduled occurrence of a routine on a given day at a given time-of-day.
 * Multiple reminders on the same day get separate rows.
 */
@Entity(tableName = "routine_occurrences",
        primaryKeys = {"routineId", "epochDay", "timeOfDayMinutes"},
        indices = {@Index("epochDay")})
public class RoutineOccurrence {

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_COMPLETED = 1;
    public static final int STATUS_SKIPPED = 2;
    /** Missed is computed, not stored; kept as a status for reporting. */
    public static final int STATUS_MISSED = 3;

    public long routineId;

    @ColumnInfo(name = "epochDay")
    public long epochDay;

    /** Minutes since local midnight this occurrence is due. */
    @ColumnInfo(name = "timeOfDayMinutes")
    public int timeOfDayMinutes;

    @ColumnInfo(name = "status")
    public int status = STATUS_PENDING;

    @ColumnInfo(name = "completedAt")
    public long completedAt;
}
