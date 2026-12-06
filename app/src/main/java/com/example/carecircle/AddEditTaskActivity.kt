package com.example.carecircle

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class AddEditTaskActivity : CareActivity() {

    private lateinit var title: TextInputEditText
    private lateinit var dueDate: TextInputEditText
    private lateinit var assignee: TextInputEditText
    private lateinit var notes: TextInputEditText

    private lateinit var saveButton: MaterialButton
    private lateinit var deleteButton: MaterialButton

    private lateinit var database: CareCircleDatabase

    private var taskId: Int = 0
    private var existingTask: Task? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_task)

        title = findViewById(R.id.etTaskTitle)
        dueDate = findViewById(R.id.etDueDate)
        assignee = findViewById(R.id.etAssignee)
        notes = findViewById(R.id.etNotes)

        saveButton = findViewById(R.id.btnSaveTask)
        deleteButton = findViewById(R.id.btnDeleteTask)

        database = CareCircleDatabase.getDatabase(this)

        taskId = intent.getIntExtra("TASK_ID", 0)
        deleteButton.isEnabled = false
        saveButton.isEnabled = taskId == 0

        findViewById<TextView>(R.id.tvBack).setOnClickListener {
            finish()
        }

        if (taskId != 0) {
            loadTask(savedInstanceState == null)
        }

        saveButton.setOnClickListener {
            saveTask()
        }

        deleteButton.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Delete task?").setNegativeButton("Cancel",null).setPositiveButton("Delete") { _,_ -> deleteTask() }.show()
        }
    }

    private fun loadTask(populateFields: Boolean) {

        lifecycleScope.launch {

            val task = database.taskDao().getTaskById(taskId)

            if (task != null) {

                existingTask = task

                if (populateFields) {
                title.setText(task.title)
                dueDate.setText(task.dueDate)
                assignee.setText(task.assignee)
                notes.setText(task.notes)
                }
                saveButton.isEnabled = true

                saveButton.text = "Update Task"
                deleteButton.isEnabled = true

            } else {

                Toast.makeText(
                    this@AddEditTaskActivity,
                    "Task not found",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
        }
    }

    private fun saveTask() {

        val taskTitle = title.text.toString().trim()
        val taskDate = dueDate.text.toString().trim()
        val taskAssignee = assignee.text.toString().trim()

        if (taskTitle.isEmpty()) {
            title.error = "Please enter a task title"
            return
        }

        saveButton.isEnabled = false
        lifecycleScope.launch {

            if (taskId == 0) {

                val newTask = Task(
                    title = taskTitle,
                    dueDate = taskDate,
                    assignee = taskAssignee,
                    notes = notes.text.toString().trim()
                )

                database.taskDao().insertTask(newTask)

                Toast.makeText(
                    this@AddEditTaskActivity,
                    "Task saved",
                    Toast.LENGTH_SHORT
                ).show()

            } else {

                val oldTask = existingTask ?: return@launch

                val updatedTask = oldTask.copy(
                    title = taskTitle,
                    dueDate = taskDate,
                    assignee = taskAssignee,
                    notes = notes.text.toString().trim()
                )

                database.taskDao().updateTask(updatedTask)

                Toast.makeText(
                    this@AddEditTaskActivity,
                    "Task updated",
                    Toast.LENGTH_SHORT
                ).show()
            }

            finish()
        }
    }

    private fun deleteTask() {

        val task = existingTask

        if (task == null) {

            Toast.makeText(
                this,
                "No saved task to delete",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        lifecycleScope.launch {

            database.taskDao().deleteTask(task)

            Toast.makeText(
                this@AddEditTaskActivity,
                "Task deleted",
                Toast.LENGTH_SHORT
            ).show()

            finish()
        }
    }
}
