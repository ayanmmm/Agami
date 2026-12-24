package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;

/**
 * Per-occurrence completion for a recurring task. Each occurrence has its own
 * status; completing one never completes future occurrences.
 */
@Entity(tableName = "task_occurrences",
        primaryKeys = {"taskId", "occurrenceEpochDay"},
        indices = {@Index("taskId")})
public class TaskOccurrence {

    public long taskId;

    /** Epoch day the occurrence belongs to. */
    @ColumnInfo(name = "occurrenceEpochDay")
    public long occurrenceEpochDay;

    @ColumnInfo(name = "completed")
    public boolean completed;

    @ColumnInfo(name = "completedAt")
    public long completedAt;
}
