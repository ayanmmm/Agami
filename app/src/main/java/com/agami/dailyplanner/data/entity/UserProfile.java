package com.agami.dailyplanner.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Single row storing the user's preferred name and optional photo. */
@Entity(tableName = "user_profile")
public class UserProfile {

    @PrimaryKey
    public int id = 1;

    @ColumnInfo(name = "preferredName")
    public String preferredName = "";

    /** Resource path or base64 of the profile photo, empty = none. */
    @ColumnInfo(name = "photo")
    public String photo = "";

    @ColumnInfo(name = "updatedAt")
    public long updatedAt = System.currentTimeMillis();
}
