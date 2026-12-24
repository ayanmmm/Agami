package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.Note;

import java.util.List;

@Dao
public interface NoteDao {

    @Query("SELECT * FROM notes WHERE deleted = 0 AND archived = 0 ORDER BY pinned DESC, modifiedAt DESC")
    LiveData<List<Note>> visibleNotes();

    @Query("SELECT * FROM notes WHERE deleted = 1 ORDER BY modifiedAt DESC")
    LiveData<List<Note>> trashedNotes();

    @Query("SELECT * FROM notes WHERE deleted = 0 AND archived = 0")
    List<Note> visibleNotesSync();

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    LiveData<Note> noteById(long id);

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    Note noteByIdSync(long id);

    @Query("SELECT COUNT(*) FROM notes WHERE deleted = 0 AND archived = 0")
    LiveData<Integer> visibleCount();

    @Insert
    long insertNote(Note note);

    @Update
    int updateNote(Note note);

    @Delete
    int deleteNote(Note note);

    @Query("UPDATE notes SET deleted = 0, modifiedAt = :now WHERE id = :id")
    int restoreNote(long id, long now);

    @Query("DELETE FROM notes WHERE id = :id")
    int purgeNote(long id);
}
