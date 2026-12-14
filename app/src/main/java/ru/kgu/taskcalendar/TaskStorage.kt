package ru.kgu.taskcalendar

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface TaskStorage {

    @Insert
    suspend fun addTask(task: Task)

    @Update
    suspend fun editTask(task: Task)

    @Delete
    suspend fun removeTask(task: Task)

    @Query("SELECT * FROM tasks_table ORDER BY date ASC")
    suspend fun fetchAllTasks(): List<Task>

    @Query("SELECT * FROM tasks_table WHERE date = :selectedDate")
    suspend fun fetchTasksForDate(selectedDate: String): List<Task>

    @Query("SELECT * FROM tasks_table ORDER BY date ASC")
    fun getTasksLive(): LiveData<List<Task>>

    // Задачи одного дня ("2026-12-13"), по времени
    @Query("SELECT * FROM tasks_table WHERE date = :day ORDER BY time ASC")
    fun getTasksByDayLive(day: String): LiveData<List<Task>>


    @Query("SELECT DISTINCT date FROM tasks_table WHERE date LIKE :month || '-%'")
    fun getBusyDaysLive(month: String): LiveData<List<String>>
}