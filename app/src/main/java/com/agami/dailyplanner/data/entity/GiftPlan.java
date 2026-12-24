package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Optional gift plan attached to an occasion. Purchased gifts can link to a
 * Budget transaction without creating a duplicate expense.
 */
@Entity(tableName = "gift_plans", indices = {@Index("occasionId")})
public class GiftPlan {

    public static final int STATUS_NOT_PLANNED = 0;
    public static final int STATUS_PLANNED = 1;
    public static final int STATUS_PURCHASED = 2;
    public static final int STATUS_DELIVERED = 3;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "occasionId")
    public long occasionId;

    @ColumnInfo(name = "giftRequired")
    public boolean giftRequired = true;

    @ColumnInfo(name = "giftIdea")
    public String giftIdea = "";

    /** Estimated budget, paise. 0 = none. */
    @ColumnInfo(name = "estimatedBudgetPaise")
    public long estimatedBudgetPaise;

    /** Actual cost, paise. 0 = not set. */
    @ColumnInfo(name = "actualCostPaise")
    public long actualCostPaise;

    @ColumnInfo(name = "status")
    public int status = STATUS_NOT_PLANNED;

    /** Linked Budget transaction id, 0 = none. */
    @ColumnInfo(name = "linkedTransactionId")
    public long linkedTransactionId;

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();
}
