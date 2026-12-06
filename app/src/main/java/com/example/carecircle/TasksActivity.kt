package com.example.carecircle

import android.content.Intent
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class TasksActivity : CareActivity() {
    private lateinit var ui: CareUi
    private lateinit var list: LinearLayout
    private var tasks = emptyList<Task>()
    private var query = ""
    private var filter = "all"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui=CareUi(this,"Care Tasks","Keep track of every care responsibility.")
        ui.field("Search tasks").doAfterTextChanged { query=it.toString();render() }
        val filters=android.widget.RadioGroup(this).apply { orientation=LinearLayout.HORIZONTAL }
        listOf("All","Open","Completed").forEachIndexed { index,label ->
            val radio=android.widget.RadioButton(this).apply {
                id=listOf(R.id.btnAll,R.id.btnOpen,R.id.btnCompleted)[index];text=label
                layoutParams=LinearLayout.LayoutParams(0,-2,1f)
            }
            filters.addView(radio)
        }
        filters.check(R.id.btnAll)
        filters.setOnCheckedChangeListener { _,id -> filter=listOf("all","open","completed")[listOf(R.id.btnAll,R.id.btnOpen,R.id.btnCompleted).indexOf(id)];render() }
        ui.body.addView(filters)
        ui.button("Add Task") { startActivity(Intent(this,AddEditTaskActivity::class.java)) }
        list=ui.container()
    }
    override fun onResume() { super.onResume();reload() }
    private fun reload() { lifecycleScope.launch {
        tasks=CareCircleDatabase.getDatabase(this@TasksActivity).taskDao().getAllTasks();render()
    } }
    private fun render() {
        if(!::list.isInitialized)return
        list.removeAllViews()
        val visible=tasks.filter { CareValidation.matchesTask(it,query,filter) }
        if(visible.isEmpty()) ui.text(if(tasks.isEmpty()) "No tasks yet. Add your first care task." else "No matching tasks.",parent=list)
        visible.forEach { task ->
            val edit={ startActivity(Intent(this,AddEditTaskActivity::class.java).putExtra("TASK_ID",task.id)) }
            val card=ui.card(list,task.title,listOf(task.dueDate,task.assignee.takeIf { it.isNotBlank() }?.let { "Assigned to $it" } ?: "",task.notes).filter { it.isNotBlank() }.joinToString("\n"),edit)
            val check=CheckBox(this).apply { text="Completed";isChecked=task.completed;contentDescription="Complete ${task.title}" }
            card.addView(check)
            check.setOnCheckedChangeListener { _,checked ->
                check.isEnabled=false
                lifecycleScope.launch { CareCircleDatabase.getDatabase(this@TasksActivity).taskDao().updateTaskCompletion(task.id,checked);reload() }
            }
            ui.button("Edit ${task.title}",false,card,edit)
        }
    }
}
