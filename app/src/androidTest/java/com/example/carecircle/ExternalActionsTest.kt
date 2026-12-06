package com.example.carecircle

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(AndroidJUnit4::class)
class ExternalActionsTest {
    @Test fun mapDialSmsAndShareUseTheSavedDetails() = runBlocking {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val context=instrumentation.targetContext
        val captured=CopyOnWriteArrayList<Intent>()
        val monitor=object: Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if(intent.action in listOf(Intent.ACTION_VIEW,Intent.ACTION_DIAL,Intent.ACTION_SENDTO,Intent.ACTION_CHOOSER)) {
                    captured.add(intent)
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null)
                }
                return null
            }
        }
        instrumentation.addMonitor(monitor)
        val dao=CareCircleDatabase.getDatabase(context).careEntryDao()
        val entry=CareEntry(kind="contact",title="Test contact",detail="Caregiver",extra="4165550100")
        val id=dao.save(entry).toInt()
        try {
            ActivityScenario.launch<AppointmentMapActivity>(Intent(context,AppointmentMapActivity::class.java).putExtra("appointment_address","200 King Street East, Toronto")).use {
                Thread.sleep(400)
                onView(withText("Show Location on Map")).perform(scrollTo(),click())
                assertTrue(captured.last().data.toString().contains("maps/search/"))
                assertEquals("200 King Street East, Toronto",captured.last().data!!.getQueryParameter("query"))
                onView(withText("Get Directions")).perform(scrollTo(),click())
                assertEquals("200 King Street East, Toronto",captured.last().data!!.getQueryParameter("destination"))
            }
            ActivityScenario.launch<ContactEditorActivity>(Intent(context,ContactEditorActivity::class.java).putExtra("ENTRY_ID",id)).use {
                Thread.sleep(500)
                onView(withText("Open Dialer")).perform(scrollTo(),click())
                assertEquals("tel:4165550100",captured.last().data.toString())
                onView(withText("Open SMS")).perform(scrollTo(),click())
                assertEquals("smsto:4165550100",captured.last().data.toString())
                onView(withText("Share Contact")).perform(scrollTo(),click())
                assertEquals(Intent.ACTION_CHOOSER,captured.last().action)
                @Suppress("DEPRECATION")
                val shared=captured.last().getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
                assertEquals(Intent.ACTION_SEND,shared.action)
                assertTrue(shared.getStringExtra(Intent.EXTRA_TEXT)!!.contains(entry.extra))
            }
        } finally {
            instrumentation.removeMonitor(monitor)
            dao.delete(entry.copy(id=id))
        }
    }
}
