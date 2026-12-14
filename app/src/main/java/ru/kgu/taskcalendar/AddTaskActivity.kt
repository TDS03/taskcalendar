package ru.kgu.taskcalendar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

class AddTaskActivity : AppCompatActivity() {

    private val taskViewModel: TaskViewModel by viewModels()

    private var editingId: Int = 0      // 0 = новая задача
    private var pickedDate: String = "" // дата в формате базы "2026-12-13", пусто = не выбрана

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)

        val formTitle = findViewById<TextView>(R.id.tvFormTitle)
        val titleLayout = findViewById<TextInputLayout>(R.id.layoutTitle)
        val dateLayout = findViewById<TextInputLayout>(R.id.layoutDate)
        val titleInput = findViewById<TextInputEditText>(R.id.etTitle)
        val descInput = findViewById<TextInputEditText>(R.id.etDescription)
        val dateInput = findViewById<TextInputEditText>(R.id.etDate)
        val timeInput = findViewById<TextInputEditText>(R.id.etTime)
        val doneBox = findViewById<CheckBox>(R.id.cbDone)
        val saveButton = findViewById<Button>(R.id.btnSave)

        editingId = intent.getIntExtra("task_id", 0)

        if (editingId != 0) {
            // Редактирование: заполняем поля данными задачи
            formTitle.setText(R.string.screen_edit_task)
            titleInput.setText(intent.getStringExtra("task_title"))
            descInput.setText(intent.getStringExtra("task_description"))
            pickedDate = intent.getStringExtra("task_date") ?: ""
            dateInput.setText(DateTools.toScreen(pickedDate))
            timeInput.setText(intent.getStringExtra("task_time"))
            doneBox.isChecked = intent.getBooleanExtra("task_is_done", false)
        } else {
            // Новая задача. Дату может подсказать другой экран (календарь)
            formTitle.setText(R.string.screen_new_task)
            pickedDate = intent.getStringExtra("preset_date") ?: ""
            if (pickedDate.isNotEmpty()) {
                dateInput.setText(DateTools.toScreen(pickedDate))
            }
        }

        dateInput.setOnClickListener {
            // Диалог открывается на уже выбранной дате (или на сегодня)
            val start = DateTools.parseOrToday(pickedDate)
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    // month в диалоге считается с нуля, поэтому +1
                    pickedDate = LocalDate.of(year, month + 1, day).toString()
                    dateInput.setText(DateTools.toScreen(pickedDate))
                },
                start.year, start.monthValue - 1, start.dayOfMonth
            ).show()
        }

        timeInput.setOnClickListener {
            val now = Calendar.getInstance()
            TimePickerDialog(
                this,
                { _, hour, minute ->
                    timeInput.setText(String.format(Locale.US, "%02d:%02d", hour, minute))
                },
                now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true
            ).show()
        }

        saveButton.setOnClickListener {
            val title = titleInput.text.toString().trim()

            titleLayout.error = null
            dateLayout.error = null
            var isValid = true

            if (title.isEmpty()) {
                titleLayout.error = getString(R.string.error_title_empty)
                isValid = false
            }
            if (pickedDate.isEmpty()) {
                dateLayout.error = getString(R.string.error_date_empty)
                isValid = false
            }
            if (!isValid) return@setOnClickListener

            val task = Task(
                id = editingId,
                title = title,
                description = descInput.text.toString().trim(),
                date = pickedDate,
                time = timeInput.text.toString(),
                isDone = doneBox.isChecked
            )

            if (editingId == 0) taskViewModel.addTask(task) else taskViewModel.updateTask(task)
            finish()
        }
    }
}