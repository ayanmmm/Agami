package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * An important date: birthday, anniversary, festival, personal event, or other.
 * Annually-recurring occasions store month/day (and optional original year);
 * the next occurrence is computed, never stored, so the countdown never goes
 * negative. Feb-29 has a configurable non-leap-year rule.
 */
@Entity(tableName = "occasions", indices = {@Index("type")})
public class Occasion {

    public static final int TYPE_BIRTHDAY = 0;
    public static final int TYPE_ANNIVERSARY = 1;
    public static final int TYPE_FESTIVAL = 2;
    public static final int TYPE_PERSONAL = 3;
    public static final int TYPE_OTHER = 4;

    /** Feb-29 handling in non-leap years. */
    public static final int FEB29_NONE = 0;
    public static final int FEB29_USE_FEB28 = 1;
    public static final int FEB29_USE_MAR1 = 2;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name = "";

    @ColumnInfo(name = "type")
    public int type = TYPE_BIRTHDAY;

    /** Month 1..12. */
    @ColumnInfo(name = "month")
    public int month;

    /** Day 1..31. */
    @ColumnInfo(name = "day")
    public int day;

    /** 0 = unknown original year. */
    @ColumnInfo(name = "originalYear")
    public int originalYear;

    @ColumnInfo(name = "annuallyRecurring")
    public boolean annuallyRecurring = true;

    @ColumnInfo(name = "relationship")
    public String relationship = "";

    @ColumnInfo(name = "notes")
    public String notes = "";

    @ColumnInfo(name = "color")
    public String color = "";

    /** Feb-29 rule, see constants. */
    @ColumnInfo(name = "februaryRule")
    public int februaryRule = FEB29_USE_FEB28;

    @ColumnInfo(name = "archived")
    public boolean archived;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();
}
