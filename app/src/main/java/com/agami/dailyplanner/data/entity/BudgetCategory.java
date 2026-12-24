package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A named finance category. Categories belong to a kind so income, spending
 * and savings stay separate; a spending category can also carry a per-month
 * planned budget in {@code BudgetMonth.budgets}.
 */
@Entity(tableName = "budget_categories", indices = {@Index("kind")})
public class BudgetCategory {

    public static final int KIND_SPEND = 0;
    public static final int KIND_INCOME = 1;
    public static final int KIND_SAVINGS = 2;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name = "";

    /** 0 spend, 1 income, 2 savings. */
    @ColumnInfo(name = "kind")
    public int kind = KIND_SPEND;

    /** Icon key / colour. */
    @ColumnInfo(name = "iconKey")
    public String iconKey = "";

    @ColumnInfo(name = "order")
    public int order = 0;

    @ColumnInfo(name = "archived")
    public boolean archived;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();
}
