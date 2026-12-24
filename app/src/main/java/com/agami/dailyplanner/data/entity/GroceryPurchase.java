package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A single grocery purchase. The normalised unit price is derived from the raw
 * fields via {@link com.agami.dailyplanner.data.PriceMath}, never stored as a
 * floating point value. Latest-purchase ordering uses {@code purchaseDate}
 * then a stable tie-break on {@code timeOfDaySeconds}, not insertion order.
 */
@Entity(tableName = "grocery_purchases",
        indices = {@Index("itemId"), @Index("purchaseDate")})
public class GroceryPurchase {

    /** Unit keys: 0 gram, 1 kilogram, 2 millilitre, 3 litre, 4 piece, 5 pack. */
    public static final int UNIT_GRAM = 0;
    public static final int UNIT_KG = 1;
    public static final int UNIT_ML = 2;
    public static final int UNIT_LITRE = 3;
    public static final int UNIT_PIECE = 4;
    public static final int UNIT_PACK = 5;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull @ColumnInfo(name = "itemId")
    public long itemId;

    @ColumnInfo(name = "brand")
    public String brand = "";

    /** Pack size as an integer, in {@code unit}. */
    @ColumnInfo(name = "packSize")
    public int packSize;

    @ColumnInfo(name = "unit")
    public int unit = UNIT_PIECE;

    @ColumnInfo(name = "packCount")
    public int packCount = 1;

    /** Total price paid, integer paise. */
    @ColumnInfo(name = "pricePaise")
    public long pricePaise;

    /** Calendar day (epoch day) the purchase was made. */
    @ColumnInfo(name = "purchaseDate")
    public long purchaseDate;

    /** Seconds-of-day tie-break so the same date orders deterministically. */
    @ColumnInfo(name = "timeOfDaySeconds")
    public int timeOfDaySeconds;

    @ColumnInfo(name = "store")
    public String store = "";

    @ColumnInfo(name = "paymentMethod")
    public String paymentMethod = "";

    @ColumnInfo(name = "notes")
    public String notes = "";

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();
}
