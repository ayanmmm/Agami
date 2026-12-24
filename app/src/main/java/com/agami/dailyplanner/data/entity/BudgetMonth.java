package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Per-month planning context. Monetary values are stored as integer paise to
 * avoid floating-point drift.
 */
@Entity(tableName = "budget_months", indices = {@Index(value = {"year", "month"}, unique = true)})
public class BudgetMonth {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull @ColumnInfo(name = "year")
    public int year;

    /** 1..12. */
    @ColumnInfo(name = "month")
    public int month;

    /** Planned income in paise (sum over income sources). */
    @ColumnInfo(name = "plannedIncomePaise")
    public long plannedIncomePaise;

    /** Planned savings target in paise. */
    @ColumnInfo(name = "plannedSavingsPaise")
    public long plannedSavingsPaise;

    @ColumnInfo(name = "carryForwardPlanned")
    public boolean carryForwardPlanned;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();
}
