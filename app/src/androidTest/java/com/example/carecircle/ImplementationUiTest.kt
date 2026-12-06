package com.example.carecircle

import android.view.View
import android.widget.DatePicker
import android.widget.EditText
import android.widget.TimePicker
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.Matcher
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Exercises the actual screens; can also drive a repeatable emulator demo recording. */
@RunWith(AndroidJUnit4::class)
class ImplementationUiTest {
    private fun stage(label: String) { android.util.Log.i("CareCircleDemo",label);pause() }
    private val demo get()=InstrumentationRegistry.getArguments().getString("demo")=="true"
    private fun tap(): ViewAction {
        if(!demo) return click()
        // Semantic clicks keep recording independent of emulator input-injection timing.
        return object: ViewAction {
            override fun getConstraints(): Matcher<View> = isDisplayed()
            override fun getDescription()="Activate the visible control"
            override fun perform(controller: UiController,view: View) { view.performClick();controller.loopMainThreadUntilIdle() }
        }
    }
    private fun pause() { Thread.sleep(if(demo) 1200 else 400) }
    private fun clickText(text: String) { onView(withText(text)).perform(scrollTo(),tap());pause() }
    private fun fill(label: String,text: String) { onView(withContentDescription(label)).perform(scrollTo(),replaceText(text),closeSoftKeyboard());pause() }
    private fun shown(text: String) { onView(withText(text)).check(matches(isDisplayed())) }
    private fun setDate(label: String,date: LocalDate) {
        onView(withContentDescription(label)).perform(scrollTo());pause()
        onView(withContentDescription(label)).perform(tap());pause()
        onView(isAssignableFrom(DatePicker::class.java)).perform(object:ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(DatePicker::class.java)
            override fun getDescription()="Select date"
            override fun perform(controller: UiController,view: View) { (view as DatePicker).updateDate(date.year,date.monthValue-1,date.dayOfMonth) }
        })
        onView(withId(android.R.id.button1)).perform(tap());pause()
    }
    private fun setTime() {
        onView(withContentDescription("Time")).perform(scrollTo());pause()
        onView(withContentDescription("Time")).perform(tap());pause()
        onView(isAssignableFrom(TimePicker::class.java)).perform(object:ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(TimePicker::class.java)
            override fun getDescription()="Select time"
            override fun perform(controller: UiController,view: View) { (view as TimePicker).hour=9;view.minute=30 }
        })
        onView(withId(android.R.id.button1)).perform(tap());pause()
    }
    @Test fun fullImplementationWorkflow() {
        val suffix=System.currentTimeMillis().toString().takeLast(5)
        val task="Prepare lunch $suffix"
        stage("Welcome and navigation")
        ActivityScenario.launch(MainActivity::class.java).use {
            pause();onView(withId(R.id.btnGetStarted)).perform(tap());pause()
            onView(withId(R.id.btnTasks)).perform(scrollTo(),tap());pause()
            stage("Tasks - create, search and complete")
            clickText("Add Task")
            // Required-field validation must keep the editor open.
            onView(withId(R.id.btnSaveTask)).perform(scrollTo(),tap())
            onView(withId(R.id.etTaskTitle)).check(matches(hasErrorText("Please enter a task title")))
            onView(withId(R.id.etTaskTitle)).perform(scrollTo(),replaceText(task),closeSoftKeyboard())
            onView(withId(R.id.etDueDate)).perform(scrollTo(),replaceText("Tomorrow, 12:00"),closeSoftKeyboard())
            onView(withId(R.id.etAssignee)).perform(scrollTo(),replaceText("Sam"),closeSoftKeyboard())
            onView(withId(R.id.etNotes)).perform(scrollTo(),replaceText("Low salt meal"),closeSoftKeyboard());pause()
            onView(withId(R.id.btnSaveTask)).perform(scrollTo(),tap());pause()
            shown(task)
            fill("Search tasks",suffix)
            onView(withContentDescription("Complete $task")).perform(scrollTo(),tap());pause()
            onView(withId(R.id.btnCompleted)).perform(scrollTo(),tap());pause();shown(task)
            clickText("Open");shown("No matching tasks.")
            clickText("All");clickText("Edit $task")
            onView(withId(R.id.etNotes)).check(matches(withText("Low salt meal")))
            onView(withId(R.id.etTaskTitle)).perform(scrollTo(),replaceText("$task updated"),closeSoftKeyboard())
            onView(withId(R.id.btnSaveTask)).perform(scrollTo(),tap());pause()
        }
        // Reopening the screen proves the saved task is read back from Room.
        ActivityScenario.launch(TasksActivity::class.java).use {
            stage("Tasks - persistence, edit and delete")
            pause();fill("Search tasks",suffix);shown("$task updated")
            clickText("Edit $task updated")
            onView(withId(R.id.btnDeleteTask)).perform(scrollTo(),tap());pause()
            onView(withText("Delete")).perform(tap());pause()
            onView(withText("$task updated")).check(doesNotExist())
        }
        stage("Appointments - save, edit and map")
        exerciseRecord(AppointmentsActivity::class.java,"Appointment","Appointment title","Review $suffix","Address","200 King Street East, Toronto",true)
        stage("Medications - save, edit and delete")
        exerciseRecord(MedicationsActivity::class.java,"Medication","Medication name","Demo medication $suffix","Dosage","As prescribed",false)
        ActivityScenario.launch(EmergencyContactsActivity::class.java).use {
            stage("Contacts - validation and saved details")
            pause();clickText("Add Contact");fill("Contact name","Sam $suffix");fill("Relationship or role","Caregiver")
            fill("Phone number","not a number");clickText("Save Contact")
            onView(withContentDescription("Phone number")).check(matches(hasErrorText("Enter a valid phone number")))
            fill("Phone number","416-555-0100");clickText("Save Contact")
            clickText("Edit Sam $suffix");shown("Edit Contact")
            clickText("Delete Contact");onView(withText("Delete")).perform(tap());pause()
        }
        ActivityScenario.launch(CareProfileActivity::class.java).use {
            stage("Care profile - editable and persistent")
            pause();fill("Person's name","Alex Demo");setDate("Date of birth",LocalDate.of(1948,3,18));fill("Primary caregiver","Sam")
            clickText("Save Profile");clickText("Care Plan")
            stage("Care plan - save daily routines")
            fill("Health and care needs","Mobility assistance and meal preparation")
            fill("Morning routine","Breakfast and check-in")
            fill("Afternoon routine","Lunch and light activity")
            fill("Evening routine","Dinner and bedtime routine")
            fill("Important notes","Keep the routine consistent")
            clickText("Save Care Plan");pressBack();pause()
            clickText("Daily Check-In")
            stage("Daily check-in - mood, care and history")
            clickText("Good");clickText("Ate meals today");clickText("Drank enough water")
            fill("Check-in notes","Comfortable today; enjoyed a short walk.")
            clickText("Save Check-In");pause()
        }
        ActivityScenario.launch(DailyCheckInActivity::class.java).use {
            stage("Reopen saved check-in and care plan")
            pause();onView(withText("Good")).check(matches(isChecked()))
            onView(withContentDescription("Check-in notes")).check(matches(withText("Comfortable today; enjoyed a short walk.")))
        }
        ActivityScenario.launch(CarePlanActivity::class.java).use {
            pause();onView(withContentDescription("Health and care needs")).check(matches(withText("Mobility assistance and meal preparation")))
        }
        ActivityScenario.launch(AboutActivity::class.java).use { stage("About - project and team");pause();shown("About CareCircle");pause() }
        stage("Demonstration complete")
    }
    private fun exerciseRecord(screen:Class<out CareActivity>,noun:String,label:String,name:String,detailLabel:String,detail:String,appointment:Boolean) {
        ActivityScenario.launch(screen).use {
            pause();clickText("Add $noun");fill(label,name);fill(detailLabel,detail)
            if(appointment)setDate("Date",LocalDate.now().plusDays(1))
            setTime();fill(if(appointment) "Notes" else "Instructions","Demonstration record")
            clickText("Save $noun");clickText("Edit $name")
            onView(withContentDescription(label)).check(matches(withText(name)))
            fill(label,"$name updated");clickText("Save $noun")
            clickText("Edit $name updated")
            if(appointment) {
                clickText("View Map and Directions");shown("Appointment Location");shown(detail)
                pressBack();pause()
            }
            clickText("Delete $noun");onView(withText("Delete")).perform(tap());pause()
        }
    }
}
