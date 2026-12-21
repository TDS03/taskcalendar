package ru.kgu.taskcalendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    val tasks: LiveData<List<Task>>


    private val chosenDay = MutableLiveData(LocalDate.now().toString())
    private val shownMonth = MutableLiveData(YearMonth.now().toString())
    val selectedDay: LiveData<String> = chosenDay
    val monthOnScreen: LiveData<String> = shownMonth

    val dayTasks: LiveData<List<Task>>
    val busyDays: LiveData<List<String>>

    init {
        val storage = AppDatabase.getInstance(application).taskStorage()
        repository = TaskRepository(storage)
        tasks = repository.tasksLive


        dayTasks = chosenDay.switchMap { day -> repository.tasksOfDay(day) }
        busyDays = shownMonth.switchMap { month -> repository.busyDaysOfMonth(month) }
    }

    fun chooseDay(day: LocalDate) {
        chosenDay.value = day.toString()
    }


    fun moveMonth(step: Long) {
        val current = YearMonth.parse(shownMonth.value ?: YearMonth.now().toString())
        shownMonth.value = current.plusMonths(step).toString()
    }

    fun addTask(task: Task) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                val newId = repository.saveTask(task).toInt()
                ReminderCenter.plan(getApplication<Application>(), task.copy(id = newId))
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.changeTask(task)

                ReminderCenter.plan(getApplication<Application>(), task)
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.deleteTask(task)
                ReminderCenter.cancel(getApplication<Application>(), task.id)
            }
        }
    }
}