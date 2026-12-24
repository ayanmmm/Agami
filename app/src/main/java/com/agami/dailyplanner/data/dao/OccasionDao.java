package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.GiftPlan;
import com.agami.dailyplanner.data.entity.Occasion;

import java.util.List;

@Dao
public interface OccasionDao {

    @Query("SELECT * FROM occasions WHERE archived = 0 ORDER BY month ASC, day ASC, name ASC")
    LiveData<List<Occasion>> activeOccasions();

    @Query("SELECT * FROM occasions WHERE archived = 0 ORDER BY month ASC, day ASC, name ASC")
    List<Occasion> activeOccasionsSync();

    @Query("SELECT * FROM occasions WHERE id = :id LIMIT 1")
    LiveData<Occasion> occasionById(long id);

    @Query("SELECT * FROM occasions WHERE id = :id LIMIT 1")
    Occasion occasionByIdSync(long id);

    @Insert
    long insertOccasion(Occasion o);

    @Update
    int updateOccasion(Occasion o);

    @Delete
    int deleteOccasion(Occasion o);

    @Query("DELETE FROM occasions WHERE id = :id")
    int deleteOccasionById(long id);

    @Query("SELECT * FROM gift_plans WHERE occasionId = :id ORDER BY id ASC")
    LiveData<List<GiftPlan>> giftsFor(long id);

    @Query("SELECT * FROM gift_plans WHERE occasionId = :id ORDER BY id ASC")
    List<GiftPlan> giftsForSync(long id);

    @Query("SELECT * FROM gift_plans WHERE id = :id LIMIT 1")
    GiftPlan giftSync(long id);

    @Insert
    long insertGift(GiftPlan g);

    @Update
    int updateGift(GiftPlan g);

    @Query("DELETE FROM gift_plans WHERE occasionId = :id")
    void clearGifts(long id);
}
