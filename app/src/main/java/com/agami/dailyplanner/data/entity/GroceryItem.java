package com.agami.dailyplanner.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * A tracked grocery product. Purchases link to an item so price history and
 * unit-price comparison work across brands and pack sizes.
 */
@Entity(tableName = "grocery_items", indices = {@Index("category")})
public class GroceryItem {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull @ColumnInfo(name = "name")
    public String name = "";

    @ColumnInfo(name = "category")
    public String category = "";

    @ColumnInfo(name = "createdAt")
    public long createdAt = System.currentTimeMillis();
}
