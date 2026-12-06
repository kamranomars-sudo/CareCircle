package com.example.carecircle

class EmergencyContactsActivity : RecordListActivity() {
    override val kind="contact"
    override val heading="Emergency Contacts"
    override val editor=ContactEditorActivity::class.java
}
