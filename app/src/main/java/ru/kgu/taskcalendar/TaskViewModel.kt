package ru.kgu.taskcalendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    val tasks: LiveData<List<Task>>

    // Что выбрано в календаре. Лежит во ViewModel, поэтому переживает поворот экрана
    private val chosenDay = MutableLiveData(LocalDate.now().toString())
    private val shownMonth = MutableLiveData(YearMonth.now().toString())
    val selectedDay: LiveData<String> = chosenDay
    val monthOnScreen: LiveData<String> = shownMonth

    val dayTasks: LiveData<List<Task>>   // задачи выбранного дня
    val busyDays: LiveData<List<String>> // дни показанного месяца, где есть задачи

    init {
        val storage = AppDatabase.getInstance(application).taskStorage()
        repository = TaskRepository(storage)
        tasks = repository.tasksLive

        // Выбрали другой день, и запрос к базе сам переключится на него
        dayTasks = chosenDay.switchMap { day -> repository.tasksOfDay(day) }
        busyDays = shownMonth.switchMap { month -> repository.busyDaysOfMonth(month) }
    }

    fun chooseDay(day: LocalDate) {
        chosenDay.value = day.toString()
    }

    // step = 1 вперёд на месяц, -1 назад
    fun moveMonth(step: Long) {
        val current = YearMonth.parse(shownMonth.value ?: YearMonth.now().toString())
        shownMonth.value = current.plusMonths(step).toString()
    }

    fun addTask(task: Task) { viewModelScope.launch { repository.saveTask(task) } }

    fun updateTask(task: Task) { viewModelScope.launch { repository.changeTask(task) } }

    fun deleteTask(task: Task) { viewModelScope.launch { repository.deleteTask(task) } }
}