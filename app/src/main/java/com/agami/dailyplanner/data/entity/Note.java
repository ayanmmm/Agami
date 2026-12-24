package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A Google-Keep-style note. Checklist items are embedded as a compact JSON
 * string (see {@code NoteItem}) to avoid a table per item; text notes leave it
 * empty. Title is optional when content exists.
 */
@Entity(tableName = "notes", indices = {@Index("modifiedAt"), @Index("pinned")})
public class Note {

    public static final int TYPE_TEXT = 0;
    public static final int TYPE_CHECKLIST = 1;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull @ColumnInfo(name = "title")
    public String title = "";

    @NonNull @ColumnInfo(name = "content")
    public String content = "";

    /** JSON array of {text,done,order}. Empty for plain text notes. */
    @ColumnInfo(name = "itemsJson")
    public String itemsJson = "";

    @ColumnInfo(name = "type")
    public int type = TYPE_TEXT;

    /** Note accent colour key. */
    @ColumnInfo(name = "color")
    public String color = "";

    @ColumnInfo(name = "labels")
    public String labels = "";

    @ColumnInfo(name = "pinned")
    public boolean pinned;

    @ColumnInfo(name = "archived")
    public boolean archived;

    @ColumnInfo(name = "deleted")
    public boolean deleted;

    @ColumnInfo(name = "reminderEpochMs")
    public long reminderEpochMs;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "modifiedAt")
    public long modifiedAt = System.currentTimeMillis();
}
