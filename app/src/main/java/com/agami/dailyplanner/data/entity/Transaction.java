package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * An actual financial record (income, expense, savings contribution/withdrawal,
 * refund). Amounts are stored as positive integer paise; the {@code type}
 * determines how it affects totals. Optional links point to a grocery purchase
 * or an occasion gift to keep the shared source of truth.
 */
@Entity(tableName = "transactions", indices = {@Index("dayEpochDay"), @Index("categoryName"), @Index("type")})
public class Transaction {

    public static final int TYPE_INCOME = 0;
    public static final int TYPE_EXPENSE = 1;
    public static final int TYPE_SAVINGS_IN = 2;
    public static final int TYPE_SAVINGS_OUT = 3;
    public static final int TYPE_REFUND = 4;

    public static final int PAY_CASH = 0;
    public static final int PAY_UPI = 1;
    public static final int PAY_DEBIT = 2;
    public static final int PAY_CREDIT = 3;
    public static final int PAY_BANK = 4;
    public static final int PAY_OTHER = 5;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "type")
    public int type = TYPE_EXPENSE;

    @NonNull @ColumnInfo(name = "amountPaise")
    public long amountPaise;

    @NonNull @ColumnInfo(name = "categoryName")
    public String categoryName = "";

    @ColumnInfo(name = "dayEpochDay")
    public long dayEpochDay;

    @ColumnInfo(name = "description")
    public String description = "";

    @ColumnInfo(name = "paymentMethod")
    public int paymentMethod = PAY_UPI;

    @ColumnInfo(name = "notes")
    public String notes = "";

    /** 0 = none; else a GroceryPurchase or Occasion/GiftPlan id + {@link #linkKind}. */
    @ColumnInfo(name = "linkedRecordId")
    public long linkedRecordId = 0L;

    @ColumnInfo(name = "linkKind")
    public int linkKind = 0; // 0 none, 1 grocery, 2 occasion

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();
}
