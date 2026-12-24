package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A habit or medicine definition. Each scheduled occurrence on a given day and
 * time has its own completion record in {@link RoutineOccurrence}. Paused
 * routines stop generating reminders but keep history.
 */
@Entity(tableName = "routines", indices = {@Index("type")})
public class Routine {

    public static final int TYPE_HABIT = 0;
    public static final int TYPE_MEDICINE = 1;

    /** Repeat modes: daily, weekdays, weekly, monthly, custom interval. */
    public static final int REP_DAILY = 0;
    public static final int REP_WEEKDAYS = 1;
    public static final int REP_WEEKLY = 2;
    public static final int REP_MONTHLY = 3;
    public static final int REP_CUSTOM = 4;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "type")
    public int type = TYPE_HABIT;

    @ColumnInfo(name = "name")
    public String name = "";

    @ColumnInfo(name = "description")
    public String description = "";

    @ColumnInfo(name = "repeatMode")
    public int repeatMode = REP_DAILY;

    /** Bitmask Mon..Sun (bit0 = Mon). Used by REP_WEEKDAYS and REP_WEEKLY. */
    @ColumnInfo(name = "weekdays")
    public int weekdays = 0;

    /** For REP_CUSTOM: interval in days. */
    @ColumnInfo(name = "intervalDays")
    public int intervalDays = 1;

    /** For REP_MONTHLY: day-of-month. */
    @ColumnInfo(name = "monthlyDay")
    public int monthlyDay = 1;

    /** First day (epoch day) the routine is scheduled from. */
    @ColumnInfo(name = "startDateEpochDay")
    public long startDateEpochDay;

    /** 0 = no end. */
    @ColumnInfo(name = "endDateEpochDay")
    public long endDateEpochDay;

    /** Multiple reminder times as epoch day 0-based hour*60+minute list, JSON. */
    @ColumnInfo(name = "reminderTimesJson")
    public String reminderTimesJson = "[]";

    @ColumnInfo(name = "color")
    public String color = "";

    @ColumnInfo(name = "iconKey")
    public String iconKey = "";

    @ColumnInfo(name = "notes")
    public String notes = "";

    // Medicine-only fields (ignored for habits)
    @ColumnInfo(name = "medicineName")
    public String medicineName = "";

    @ColumnInfo(name = "dosage")
    public String dosage = "";

    @ColumnInfo(name = "dosageUnit")
    public String dosageUnit = "";

    @ColumnInfo(name = "instructions")
    public String instructions = "";

    @ColumnInfo(name = "paused")
    public boolean paused;

    @ColumnInfo(name = "archived")
    public boolean archived;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();
}
