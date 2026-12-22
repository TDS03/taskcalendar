package ru.kgu.taskcalendar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val taskViewModel: TaskViewModel by viewModels()

    private lateinit var taskAdapter: TaskAdapter
    private lateinit var calendarAdapter: CalendarAdapter
    private lateinit var monthTitle: TextView
    private lateinit var dayLabel: TextView
    private lateinit var searchView: SearchView


    private var monthNow: YearMonth = YearMonth.now()
    private var dayNow: LocalDate = LocalDate.now()
    private var daysWithTasks: Set<String> = emptySet()


    private val askNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        monthTitle = findViewById(R.id.tvMonthTitle)
        dayLabel = findViewById(R.id.tvSelectedDay)
        searchView = findViewById(R.id.searchTasks)
        val sortButton = findViewById<ImageButton>(R.id.btnSort)
        val settingsButton = findViewById<ImageButton>(R.id.btnSettings)
        val prevButton = findViewById<Button>(R.id.btnPrevMonth)
        val nextButton = findViewById<Button>(R.id.btnNextMonth)
        val calendarGrid = findViewById<RecyclerView>(R.id.rvCalendar)
        val taskList = findViewById<RecyclerView>(R.id.rvTasks)
        val emptyText = findViewById<TextView>(R.id.tvEmpty)
        val addButton = findViewById<FloatingActionButton>(R.id.fabAdd)


        calendarAdapter = CalendarAdapter { day ->
            searchView.setQuery("", false)
            searchView.clearFocus()
            taskViewModel.chooseDay(day)
        }
        calendarGrid.layoutManager = GridLayoutManager(this, 7)
        calendarGrid.adapter = calendarAdapter
        calendarGrid.isNestedScrollingEnabled = false


        taskAdapter = TaskAdapter { task -> openEditor(task) }
        taskList.layoutManager = LinearLayoutManager(this)
        taskList.adapter = taskAdapter
        attachSwipeToDelete(taskList)

        prevButton.setOnClickListener { taskViewModel.moveMonth(-1) }
        nextButton.setOnClickListener { taskViewModel.moveMonth(1) }
        sortButton.setOnClickListener { showSortDialog() }
        settingsButton.setOnClickListener { showSettingsDialog() }


        searchView.setQuery(taskViewModel.currentSearch(), false)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                searchView.clearFocus() // прячем клавиатуру
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                taskViewModel.setSearch(newText.orEmpty())
                return true
            }
        })

        taskViewModel.monthOnScreen.observe(this) { text ->
            monthNow = YearMonth.parse(text)
            redrawCalendar()
        }

        taskViewModel.selectedDay.observe(this) { text ->
            dayNow = LocalDate.parse(text)
            refreshLabel()
            redrawCalendar()
        }

        taskViewModel.busyDays.observe(this) { list ->
            daysWithTasks = list.toSet()
            redrawCalendar()
        }

        taskViewModel.shownTasks.observe(this) { list ->
            taskAdapter.updateList(list)

            val searching = taskViewModel.currentSearch().trim().isNotEmpty()
            emptyText.setText(if (searching) R.string.empty_search else R.string.empty_day)
            emptyText.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE

            refreshLabel()
        }

        addButton.setOnClickListener {
            val intent = Intent(this, AddTaskActivity::class.java)
            intent.putExtra("preset_date", dayNow.toString())
            startActivity(intent)
        }

        askNotificationsIfNeeded()
    }


    private fun refreshLabel() {
        val query = taskViewModel.currentSearch().trim()
        dayLabel.text = if (query.isEmpty()) {
            getString(R.string.tasks_for_day, DateTools.toScreen(dayNow.toString()))
        } else {
            getString(R.string.search_results_label, query)
        }
    }


    private fun showSortDialog() {
        // Порядок строк такой же, как порядок значений в SortMode
        val names = arrayOf(
            getString(R.string.sort_by_date),
            getString(R.string.sort_by_title),
            getString(R.string.sort_undone_first)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.sort_title)
            .setSingleChoiceItems(names, taskViewModel.currentSort().ordinal) { dialog, which ->
                taskViewModel.chooseSort(SortMode.entries[which])
                dialog.dismiss()
            }
            .show()
    }


    private fun showSettingsDialog() {
        val content = layoutInflater.inflate(R.layout.dialog_settings, null)
        val darkSwitch = content.findViewById<SwitchCompat>(R.id.switchDark)

        darkSwitch.isChecked = UiSettings.isDark(this) // показываем текущее состояние
        darkSwitch.setOnCheckedChangeListener { _, checked ->
            UiSettings.saveDark(this, checked) // запоминаем выбор
            UiSettings.applySaved(this)        // и сразу применяем
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.settings_title)
            .setView(content)
            .setPositiveButton(R.string.dialog_close, null)
            .show()
    }


    private fun askNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return // до Android 13 не нужно

        val alreadyGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (!alreadyGranted) {
            askNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }


    private fun redrawCalendar() {
        val monthName = monthNow.month
            .getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("ru"))
            .replaceFirstChar { it.uppercase() }
        monthTitle.text = "$monthName ${monthNow.year}"

        val cells = mutableListOf<DayCell>()


        val emptyBefore = monthNow.atDay(1).dayOfWeek.value - 1
        repeat(emptyBefore) {
            cells.add(DayCell(null, false, false, false))
        }

        val today = LocalDate.now()
        for (number in 1..monthNow.lengthOfMonth()) {
            val date = monthNow.atDay(number)
            cells.add(
                DayCell(
                    date = date,
                    hasTasks = daysWithTasks.contains(date.toString()),
                    isSelected = date == dayNow,
                    isToday = date == today
                )
            )
        }

        calendarAdapter.setCells(cells)
    }

    private fun openEditor(task: Task) {
        val intent = Intent(this, AddTaskActivity::class.java)
        intent.putExtra("task_id", task.id)
        intent.putExtra("task_title", task.title)
        intent.putExtra("task_description", task.description)
        intent.putExtra("task_date", task.date)
        intent.putExtra("task_time", task.time)
        intent.putExtra("task_is_done", task.isDone)
        startActivity(intent)
    }

    private fun attachSwipeToDelete(recycler: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                askToDelete(taskAdapter.getTask(position), position)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recycler)
    }

    private fun askToDelete(task: Task, position: Int) {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(getString(R.string.dialog_delete_message, task.title))
            .setPositiveButton(R.string.dialog_yes) { _, _ -> taskViewModel.deleteTask(task) }
            .setNegativeButton(R.string.dialog_cancel) { _, _ -> taskAdapter.notifyItemChanged(position) }
            .setOnCancelListener { taskAdapter.notifyItemChanged(position) }
            .show()
    }
}