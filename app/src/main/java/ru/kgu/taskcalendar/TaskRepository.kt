package ru.kgu.taskcalendar

import androidx.lifecycle.LiveData

class TaskRepository(private val storage: TaskStorage) {

    val tasksLive: LiveData<List<Task>> = storage.getTasksLive()

    fun tasksOfDay(day: String): LiveData<List<Task>> = storage.getTasksByDayLive(day)

    fun busyDaysOfMonth(month: String): LiveData<List<String>> = storage.getBusyDaysLive(month)


    suspend fun saveTask(task: Task): Long = storage.addTask(task)

    suspend fun changeTask(task: Task) { storage.editTask(task) }

    suspend fun deleteTask(task: Task) { storage.removeTask(task) }
}