package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A checklist sub-item belonging to a task. */
@Entity(tableName = "subtasks", indices = {@Index("taskId")})
public class Subtask {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "taskId")
    public long taskId;

    @ColumnInfo(name = "text")
    public String text = "";

    @ColumnInfo(name = "done")
    public boolean done;

    @ColumnInfo(name = "order")
    public int order = 0;
}
