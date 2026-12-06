package com.example.carecircle

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

abstract class RecordListActivity : CareActivity() {
    abstract val kind: String
    abstract val heading: String
    abstract val editor: Class<*>
    private lateinit var ui: CareUi
    private lateinit var list: LinearLayout
    private var records = emptyList<CareEntry>()
    private var query = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = CareUi(this,heading,"Tap a saved record to view or edit it.")
        ui.field("Search $heading").doAfterTextChanged { query = it.toString(); render() }
        ui.button("Add ${singular()}") { startActivity(Intent(this,editor)) }
        if(kind=="contact") ui.button("Emergency Services (911)",false) {
            openExternal(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel","911",null)))
        }
        list = ui.container()
    }
    private fun singular() = when(kind) { "appointment" -> "Appointment"; "medication" -> "Medication"; else -> "Contact" }
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val dao = CareCircleDatabase.getDatabase(this@RecordListActivity).careEntryDao()
            // Preserve the one medication saved by the functional prototype on upgrade.
            val prefs = getSharedPreferences("CareCirclePrefs",MODE_PRIVATE)
            if (kind == "medication" && !prefs.getBoolean("room_medication_migrated",false)) {
                val name = prefs.getString("medication_name",null)
                if (!name.isNullOrBlank() && dao.list(kind).isEmpty()) dao.save(CareEntry(kind=kind,title=name,
                    detail=prefs.getString("medication_dosage","") ?: "",time=prefs.getString("medication_time","") ?: "",
                    notes=prefs.getString("medication_instructions","") ?: ""))
                prefs.edit().putBoolean("room_medication_migrated",true).apply()
            }
            records = dao.list(kind); render()
        }
    }
    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val matches = records.filter { listOf(it.title,it.detail,it.notes,it.extra,it.date).any { field -> field.contains(query,true) } }
        if (matches.isEmpty()) ui.text(if (records.isEmpty()) "No saved ${heading.lowercase()} yet. Add your first record." else "No matching records.",parent=list)
        matches.forEach { entry ->
            ui.card(list,entry.title,listOf(entry.detail,entry.date,entry.time,entry.extra,entry.notes).filter { it.isNotBlank() }.joinToString("\n")) {
                startActivity(Intent(this,editor).putExtra("ENTRY_ID",entry.id))
            }.also { card ->
                ui.button("Edit ${entry.title}",false,card) { startActivity(Intent(this,editor).putExtra("ENTRY_ID",entry.id)) }
            }
        }
    }
}

abstract class RecordEditorActivity : CareActivity() {
    abstract val kind: String
    private lateinit var ui: CareUi
    private lateinit var title: TextInputEditText
    private lateinit var detail: TextInputEditText
    private var date: TextInputEditText? = null
    private var time: TextInputEditText? = null
    private var extra: TextInputEditText? = null
    private lateinit var notes: TextInputEditText
    private lateinit var save: MaterialButton
    private var existing: CareEntry? = null
    private var ready = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra("ENTRY_ID",0)
        val noun = kind.replaceFirstChar { it.uppercase() }
        ui = CareUi(this,if (id==0) "Add $noun" else "Edit $noun")
        title = ui.field(when(kind) { "appointment" -> "Appointment title"; "medication" -> "Medication name"; else -> "Contact name" })
        detail = ui.field(when(kind) { "appointment" -> "Address"; "medication" -> "Dosage"; else -> "Relationship or role" })
        if (kind=="appointment") date=ui.dateField("Date")
        if (kind!="contact") time=ui.timeField("Time")
        if (kind=="contact") extra=ui.field("Phone number").apply { inputType=InputType.TYPE_CLASS_PHONE }
        notes=ui.field(if(kind=="medication") "Instructions" else "Notes",multiline=true)
        save=ui.button("Save $noun") { saveRecord() }
        save.isEnabled=false
        if (kind=="appointment") ui.button("View Map and Directions",false) {
            if (detail.text.isNullOrBlank()) detail.error="Enter an address first"
            else startActivity(Intent(this,AppointmentMapActivity::class.java).putExtra("appointment_address",detail.text.toString()))
        }
        if (id!=0) {
            ui.button("Delete $noun",false) {
                if(ready) ui.confirmDelete { lifecycleScope.launch {
                    existing?.let { CareCircleDatabase.getDatabase(this@RecordEditorActivity).careEntryDao().delete(it) }
                    finish()
                } }
            }
            ui.button("Share $noun",false) {
                val entry=existing ?: return@button
                openExternal(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type="text/plain"; putExtra(Intent.EXTRA_SUBJECT,"CareCircle: ${entry.title}")
                    putExtra(Intent.EXTRA_TEXT,listOf(entry.title,entry.detail,entry.date,entry.time,entry.extra,entry.notes).filter { it.isNotBlank() }.joinToString("\n"))
                },"Share $noun"))
            }
        }
        if(kind=="contact") {
            ui.button("Open Dialer",false) {
                val phone=extra?.text.toString().trim()
                if (!CareValidation.validPhone(phone)) extra?.error="Enter a valid phone number"
                else openExternal(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",phone,null)))
            }
            ui.button("Open SMS",false) {
                val phone=extra?.text.toString().trim()
                if (!CareValidation.validPhone(phone)) extra?.error="Enter a valid phone number"
                else openExternal(Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",phone,null)))
            }
        }
        lifecycleScope.launch {
            if(id!=0) {
                existing=CareCircleDatabase.getDatabase(this@RecordEditorActivity).careEntryDao().find(id)
                val entry=existing
                if(entry==null || entry.kind!=kind) { Toast.makeText(this@RecordEditorActivity,"Record not found",Toast.LENGTH_SHORT).show(); finish(); return@launch }
                if(savedInstanceState==null) {
                    title.setText(entry.title);detail.setText(entry.detail);date?.setText(entry.date)
                    time?.setText(entry.time);extra?.setText(entry.extra);notes.setText(entry.notes)
                }
            }
            ready=true;save.isEnabled=true
        }
    }
    private fun saveRecord() {
        if(!ready)return
        if(title.text.isNullOrBlank()) { title.error="This field is required";return }
        if(detail.text.isNullOrBlank()) { detail.error="This field is required";return }
        if(kind=="appointment" && date?.text.isNullOrBlank()) { date?.error="Select a date";return }
        if(kind!="contact" && time?.text.isNullOrBlank()) { time?.error="Select a time";return }
        if(kind=="contact" && !CareValidation.validPhone(extra?.text.toString())) { extra?.error="Enter a valid phone number";return }
        save.isEnabled=false
        lifecycleScope.launch {
            CareCircleDatabase.getDatabase(this@RecordEditorActivity).careEntryDao().save(CareEntry(
                id=existing?.id ?: 0,kind=kind,title=title.text.toString().trim(),detail=detail.text.toString().trim(),
                date=date?.text?.toString() ?: "",time=time?.text?.toString() ?: "",extra=extra?.text?.toString()?.trim() ?: "",notes=notes.text.toString().trim()))
            Toast.makeText(this@RecordEditorActivity,"Saved",Toast.LENGTH_SHORT).show();finish()
        }
    }
}

class ContactEditorActivity : RecordEditorActivity() { override val kind="contact" }

object CareValidation {
    fun validPhone(value: String): Boolean = value.matches(Regex("[+0-9() .-]+")) && value.count { it.isDigit() } in 3..15
    fun matchesTask(task: Task, query: String, filter: String): Boolean =
        (filter!="open" || !task.completed) && (filter!="completed" || task.completed) &&
            listOf(task.title,task.assignee,task.notes,task.dueDate).any { it.contains(query.trim(),true) }
}
