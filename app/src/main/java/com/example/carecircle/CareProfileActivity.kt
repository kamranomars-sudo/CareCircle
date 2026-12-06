package com.example.carecircle

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.LocalDate

class CareProfileActivity : CareActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ui=CareUi(this,"Care Profile","Person receiving care")
        val name=ui.field("Person's name")
        val dob=ui.dateField("Date of birth")
        val caregiver=ui.field("Primary caregiver")
        var entry: CareEntry?=null
        val save=ui.button("Save Profile") { }
        save.isEnabled=false
        lifecycleScope.launch {
            entry=CareCircleDatabase.getDatabase(this@CareProfileActivity).careEntryDao().list("profile").firstOrNull()
            if(savedInstanceState==null) entry?.let { name.setText(it.title);dob.setText(it.date);caregiver.setText(it.detail) }
            save.isEnabled=true
        }
        save.setOnClickListener {
            if(name.text.isNullOrBlank()) { name.error="Enter a name";return@setOnClickListener }
            if(dob.text.isNullOrBlank() || runCatching { LocalDate.parse(dob.text.toString()).isAfter(LocalDate.now()) }.getOrDefault(true)) {
                dob.error="Select a valid date of birth";return@setOnClickListener
            }
            if(caregiver.text.isNullOrBlank()) { caregiver.error="Enter a caregiver";return@setOnClickListener }
            save.isEnabled=false
            lifecycleScope.launch {
                val record=CareEntry(id=entry?.id ?: 0,kind="profile",title=name.text.toString().trim(),date=dob.text.toString(),detail=caregiver.text.toString().trim())
                val id=CareCircleDatabase.getDatabase(this@CareProfileActivity).careEntryDao().save(record)
                entry=record.copy(id=id.toInt());save.isEnabled=true
                Toast.makeText(this@CareProfileActivity,"Profile saved",Toast.LENGTH_SHORT).show()
            }
        }
        ui.text("Care Information",21,true)
        listOf("Care Plan" to CarePlanActivity::class.java,"Medications" to MedicationsActivity::class.java,
            "Appointments" to AppointmentsActivity::class.java,"Emergency Contacts" to EmergencyContactsActivity::class.java,
            "Daily Check-In" to DailyCheckInActivity::class.java).forEach { (label,screen) ->
            ui.button(label,false) { startActivity(Intent(this,screen)) }
        }
    }
}
