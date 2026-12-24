package com.agami.dailyplanner.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.agami.dailyplanner.data.entity.Subtask;
import com.agami.dailyplanner.data.entity.Task;
import com.agami.dailyplanner.data.entity.TaskOccurrence;

import java.util.List;

@Dao
public interface TaskDao {

    @Query("SELECT * FROM tasks WHERE archived = 0 ORDER BY createdAt DESC")
    LiveData<List<Task>> activeTasks();

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    LiveData<List<Task>> allTasks();

    @Query("SELECT * FROM tasks WHERE id = :id")
    LiveData<Task> taskById(long id);

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    Task taskByIdSync(long id);

    @Insert
    long insertTask(Task task);

    @Insert
    long[] insertTasks(Task... tasks);

    @Update
    int updateTask(Task task);

    @Delete
    int deleteTask(Task task);

    @Query("DELETE FROM tasks WHERE id = :id")
    int deleteTaskById(long id);

    @Query("DELETE FROM task_occurrences WHERE taskId = :id")
    int clearOccurrences(long id);

    // Subtasks
    @Insert
    long insertSubtask(Subtask s);

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    void clearSubtasks(long taskId);

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY `order` ASC, id ASC")
    LiveData<List<Subtask>> subtasks(long taskId);

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY `order` ASC, id ASC")
    List<Subtask> subtasksSync(long taskId);

    // Occurrences
    @Insert
    void insertOccurrences(List<TaskOccurrence> occurrences);

    @Query("SELECT * FROM task_occurrences WHERE taskId = :taskId AND occurrenceEpochDay = :day LIMIT 1")
    TaskOccurrence occurrence(long taskId, long day);

    @Query("UPDATE task_occurrences SET completed = :c, completedAt = :at WHERE taskId = :taskId AND occurrenceEpochDay = :day")
    void setOccurrenceCompleted(long taskId, long day, boolean c, long at);

    @Query("UPDATE task_occurrences SET completed = 0 WHERE taskId = :taskId AND occurrenceEpochDay = :day")
    void resetOccurrence(long taskId, long day);

    @Query("SELECT * FROM task_occurrences WHERE taskId = :taskId ORDER BY occurrenceEpochDay ASC")
    List<TaskOccurrence> occurrences(long taskId);
}
