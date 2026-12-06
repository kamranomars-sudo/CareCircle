package com.example.carecircle

import android.content.Intent
import android.net.Uri
import android.os.Bundle

class AppointmentMapActivity : CareActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val address=intent.getStringExtra("appointment_address")?.trim().orEmpty()
        val ui=CareUi(this,"Appointment Location","Open the location or directions in Google Maps.")
        if(address.isBlank()) { ui.text("No address provided. Add an appointment address first.");return }
        ui.text(address,21,true)
        ui.button("Show Location on Map") {
            openExternal(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(address)}")))
        }
        ui.button("Get Directions") {
            openExternal(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(address)}&travelmode=driving")))
        }
        ui.text("Google Maps uses your current location as the starting point when location is available. Internet access and a browser or map app are required.")
    }
}
