package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.agami.dailyplanner.data.entity.FocusSession;

import java.util.List;

@Dao
public interface FocusDao {

    @Insert
    long insertSession(FocusSession session);

    @Query("SELECT * FROM focus_sessions WHERE dayEpochDay = :day AND type = :type ORDER BY startedAt DESC")
    List<FocusSession> sessionsForDay(long day, int type);

    @Query("SELECT * FROM focus_sessions WHERE type = :type ORDER BY startedAt DESC LIMIT :limit")
    List<FocusSession> recentSessions(int type, int limit);

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC LIMIT :limit")
    List<FocusSession> recentAny(int limit);

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE dayEpochDay = :day AND type = :type")
    long sessionCountForDay(long day, int type);

    @Query("SELECT SUM(activeDurationMs) FROM focus_sessions WHERE dayEpochDay = :day AND type = :type AND status = 0")
    LiveData<Long> focusMsForDay(long day, int type);

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    int deleteSession(long id);

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    LiveData<List<FocusSession>> allSessions();
}
