package com.example.carecircle

import android.os.Bundle
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.LocalDate

class DailyCheckInActivity : CareActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui=CareUi(this,"Daily Check-In","Save one check-in per day. Select a date to review or update it.")
        val date=ui.dateField("Check-in date",LocalDate.now().toString())
        val moodIds=listOf(R.id.moodGood,R.id.moodOkay,R.id.moodNotWell)
        val moods=RadioGroup(this).apply { orientation=LinearLayout.HORIZONTAL;id=R.id.moodGroup }
        listOf("Good","Okay","Not Well").forEachIndexed { i,label ->
            moods.addView(RadioButton(this).apply { text=label;id=moodIds[i];layoutParams=LinearLayout.LayoutParams(0,-2,1f) })
        }
        ui.body.addView(moods)
        val labels=listOf("Ate meals today","Took medications","Drank enough water","Completed daily activity")
        val checks=labels.mapIndexed { i,label -> CheckBox(this).apply { text=label;id=520+i;ui.body.addView(this) } }
        val notes=ui.field("Check-in notes",multiline=true)
        var entry: CareEntry?=null
        var records=emptyList<CareEntry>()
        val save=ui.button("Save Check-In") { }
        val delete=ui.button("Delete Check-In",false) { }
        ui.text("Check-In History",21,true)
        val history=ui.container()
        fun load(selected: String, restore: Boolean=false) {
            save.isEnabled=false;delete.isEnabled=false
            lifecycleScope.launch {
                records=CareCircleDatabase.getDatabase(this@DailyCheckInActivity).careEntryDao().list("checkin")
                if(date.text.toString()!=selected)return@launch
                entry=records.firstOrNull { it.date==selected }
                if(!restore) {
                    moods.clearCheck()
                    val index=listOf("Good","Okay","Not Well").indexOf(entry?.title)
                    if(index>=0)moods.check(moodIds[index])
                    checks.forEachIndexed { i,c -> c.isChecked=entry?.extra?.getOrNull(i)=='1' }
                    notes.setText(entry?.notes ?: "")
                }
                save.isEnabled=true;delete.isEnabled=entry!=null
                history.removeAllViews()
                if(records.isEmpty())ui.text("No check-ins saved yet.",parent=history)
                records.sortedByDescending { it.date }.forEach { saved ->
                    ui.card(history,saved.date,saved.title+"\n"+labels.filterIndexed { i,_ -> saved.extra.getOrNull(i)=='1' }.joinToString(", ")+"\n"+saved.notes) { date.setText(saved.date) }
                }
            }
        }
        date.doAfterTextChanged { load(it.toString()) }
        load(date.text.toString(),savedInstanceState!=null)
        save.setOnClickListener {
            if(moods.checkedRadioButtonId==-1) { Toast.makeText(this,"Choose how they are feeling",Toast.LENGTH_SHORT).show();return@setOnClickListener }
            if(runCatching { LocalDate.parse(date.text.toString()).isAfter(LocalDate.now()) }.getOrDefault(true)) { date.error="Choose today or a past date";return@setOnClickListener }
            val selected=date.text.toString()
            val record=CareEntry(id=entry?.id ?: 0,kind="checkin",title=listOf("Good","Okay","Not Well")[moodIds.indexOf(moods.checkedRadioButtonId)],
                date=selected,notes=notes.text.toString().trim(),extra=checks.joinToString("") { if(it.isChecked) "1" else "0" })
            save.isEnabled=false
            lifecycleScope.launch {
                CareCircleDatabase.getDatabase(this@DailyCheckInActivity).careEntryDao().save(record)
                Toast.makeText(this@DailyCheckInActivity,"Check-in saved",Toast.LENGTH_SHORT).show();load(selected)
            }
        }
        delete.setOnClickListener { ui.confirmDelete {
            val record=entry ?: return@confirmDelete
            lifecycleScope.launch { CareCircleDatabase.getDatabase(this@DailyCheckInActivity).careEntryDao().delete(record);load(date.text.toString()) }
        } }
    }
}
