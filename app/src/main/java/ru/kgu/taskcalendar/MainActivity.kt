package ru.kgu.taskcalendar

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private val taskViewModel: TaskViewModel by viewModels()
    private lateinit var taskAdapter: TaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recycler = findViewById<RecyclerView>(R.id.rvTasks)
        val emptyText = findViewById<TextView>(R.id.tvEmpty)
        val addButton = findViewById<FloatingActionButton>(R.id.fabAdd)

        taskAdapter = TaskAdapter { task -> openEditor(task) }
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = taskAdapter
        attachSwipeToDelete(recycler)

        taskViewModel.tasks.observe(this) { list ->
            taskAdapter.updateList(list)
            emptyText.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }

        addButton.setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }
    }

    // Открываем форму в режиме редактирования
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

    // Свайп карточки влево или вправо
    private fun attachSwipeToDelete(recycler: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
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

    // Диалог подтверждения
    private fun askToDelete(task: Task, position: Int) {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(getString(R.string.dialog_delete_message, task.title))
            .setPositiveButton(R.string.dialog_yes) { _, _ ->
                taskViewModel.deleteTask(task)
            }
            .setNegativeButton(R.string.dialog_cancel) { _, _ ->
                taskAdapter.notifyItemChanged(position)
            }
            .setOnCancelListener {
                taskAdapter.notifyItemChanged(position)
            }
            .show()
    }
}