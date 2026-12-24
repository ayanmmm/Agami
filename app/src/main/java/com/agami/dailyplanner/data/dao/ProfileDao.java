package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.agami.dailyplanner.data.entity.UserProfile;

@Dao
public interface ProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    LiveData<UserProfile> profile();

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    UserProfile profileSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserProfile p);
}
