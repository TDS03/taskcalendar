package ru.kgu.taskcalendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth


enum class SortMode { BY_DATE, BY_TITLE, UNDONE_FIRST }

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository
    val tasks: LiveData<List<Task>>

    // Что выбрано в календаре. Лежит во ViewModel, поэтому переживает поворот экрана
    private val chosenDay = MutableLiveData(LocalDate.now().toString())
    private val shownMonth = MutableLiveData(YearMonth.now().toString())
    val selectedDay: LiveData<String> = chosenDay
    val monthOnScreen: LiveData<String> = shownMonth

    // Поиск и сортировка
    private val searchText = MutableLiveData("")
    private val sortMode = MutableLiveData(SortMode.BY_DATE)

    val dayTasks: LiveData<List<Task>>
    val busyDays: LiveData<List<String>>


    val shownTasks = MediatorLiveData<List<Task>>()

    init {
        val storage = AppDatabase.getInstance(application).taskStorage()
        repository = TaskRepository(storage)
        tasks = repository.tasksLive

        // Выбрали другой день, и запрос к базе сам переключится на него
        dayTasks = chosenDay.switchMap { day -> repository.tasksOfDay(day) }
        busyDays = shownMonth.switchMap { month -> repository.busyDaysOfMonth(month) }

        // Изменилось что-то одно из четырёх, и список пересчитывается
        shownTasks.addSource(dayTasks) { rebuildShownTasks() }
        shownTasks.addSource(tasks) { rebuildShownTasks() }
        shownTasks.addSource(searchText) { rebuildShownTasks() }
        shownTasks.addSource(sortMode) { rebuildShownTasks() }
    }

    private fun rebuildShownTasks() {
        val query = searchText.value.orEmpty().trim()

        val source = (if (query.isEmpty()) dayTasks.value else tasks.value) ?: return

        val found = if (query.isEmpty()) {
            source
        } else {
            source.filter { it.title.contains(query, ignoreCase = true) }
        }

        shownTasks.value = when (sortMode.value) {
            SortMode.BY_TITLE -> found.sortedBy { it.title.lowercase() }
            SortMode.UNDONE_FIRST ->
                found.sortedWith(compareBy<Task>({ it.isDone }, { it.date }, { it.time }))
            else -> found.sortedWith(compareBy<Task>({ it.date }, { it.time }))
        }
    }

    fun setSearch(text: String) {
        searchText.value = text
    }

    fun currentSearch(): String = searchText.value.orEmpty()

    fun chooseSort(mode: SortMode) {
        sortMode.value = mode
    }

    fun currentSort(): SortMode = sortMode.value ?: SortMode.BY_DATE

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
                val newId = repository.saveTask(task).toInt() // база выдала id новой задаче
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