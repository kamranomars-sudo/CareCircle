package com.example.carecircle

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class CarePlanActivity : CareActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui=CareUi(this,"Care Plan","Update care needs and the daily routine.")
        val needs=ui.field("Health and care needs",multiline=true)
        val morning=ui.field("Morning routine",multiline=true)
        val afternoon=ui.field("Afternoon routine",multiline=true)
        val evening=ui.field("Evening routine",multiline=true)
        val notes=ui.field("Important notes",multiline=true)
        var existing: CareEntry?=null
        val save=ui.button("Save Care Plan") { }
        save.isEnabled=false
        lifecycleScope.launch {
            existing=CareCircleDatabase.getDatabase(this@CarePlanActivity).careEntryDao().list("plan").firstOrNull()
            if(savedInstanceState==null) existing?.let {
                needs.setText(it.title);morning.setText(it.detail);afternoon.setText(it.date);evening.setText(it.time);notes.setText(it.notes)
            }
            save.isEnabled=true
        }
        save.setOnClickListener {
            if(needs.text.isNullOrBlank()) { needs.error="Enter at least one care need";return@setOnClickListener }
            save.isEnabled=false
            lifecycleScope.launch {
                val entry=CareEntry(id=existing?.id ?: 0,kind="plan",title=needs.text.toString().trim(),detail=morning.text.toString().trim(),
                    date=afternoon.text.toString().trim(),time=evening.text.toString().trim(),notes=notes.text.toString().trim())
                val id=CareCircleDatabase.getDatabase(this@CarePlanActivity).careEntryDao().save(entry)
                existing=entry.copy(id=id.toInt());save.isEnabled=true
                Toast.makeText(this@CarePlanActivity,"Care plan saved",Toast.LENGTH_SHORT).show()
            }
        }
    }
}
