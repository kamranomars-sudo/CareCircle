package com.example.carecircle

class AppointmentsActivity : RecordListActivity() {
    override val kind="appointment"
    override val heading="Appointments"
    override val editor=AddEditAppointmentActivity::class.java
}
