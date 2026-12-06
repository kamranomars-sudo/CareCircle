package com.example.carecircle

class MedicationsActivity : RecordListActivity() {
    override val kind="medication"
    override val heading="Medications"
    override val editor=AddEditMedicationActivity::class.java
}
