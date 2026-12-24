package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.Routine;
import com.agami.dailyplanner.data.entity.RoutineOccurrence;

import java.util.List;

@Dao
public interface RoutineDao {

    @Query("SELECT * FROM routines WHERE archived = 0 ORDER BY createdAt DESC")
    LiveData<List<Routine>> activeRoutines();

    @Query("SELECT * FROM routines WHERE archived = 0 ORDER BY createdAt DESC")
    List<Routine> activeRoutinesSync();

    @Query("SELECT * FROM routines ORDER BY createdAt DESC")
    LiveData<List<Routine>> allRoutines();

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    LiveData<Routine> routineById(long id);

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    Routine routineByIdSync(long id);

    @Insert
    long insertRoutine(Routine r);

    @Update
    int updateRoutine(Routine r);

    @Delete
    int deleteRoutine(Routine r);

    @Query("DELETE FROM routines WHERE id = :id")
    int deleteRoutineById(long id);

    @Query("DELETE FROM routine_occurrences WHERE routineId = :id")
    void clearOccurrences(long id);

    @Query("SELECT * FROM routine_occurrences WHERE epochDay = :day ORDER BY timeOfDayMinutes ASC")
    LiveData<List<RoutineOccurrence>> occurrencesForDay(long day);

    @Query("SELECT * FROM routine_occurrences WHERE epochDay = :day ORDER BY timeOfDayMinutes ASC")
    List<RoutineOccurrence> occurrencesForDaySync(long day);

    @Query("SELECT * FROM routine_occurrences WHERE routineId = :id AND epochDay = :day AND timeOfDayMinutes = :tod LIMIT 1")
    RoutineOccurrence occurrenceSync(long id, long day, int tod);

    @Insert
    void upsertOccurrences(List<RoutineOccurrence> occurrences);

    @Query("UPDATE routine_occurrences SET status = :status, completedAt = :at WHERE routineId = :id AND epochDay = :day AND timeOfDayMinutes = :tod")
    int setOccurrenceStatus(long id, long day, int tod, int status, long at);

    @Query("SELECT COUNT(*) FROM routine_occurrences WHERE routineId = :id AND epochDay <= :day AND status = 1")
    long completedCount(long id, long day);

    @Query("SELECT COUNT(*) FROM routine_occurrences WHERE routineId = :id AND epochDay <= :day")
    long totalOccurrences(long id, long day);
}
