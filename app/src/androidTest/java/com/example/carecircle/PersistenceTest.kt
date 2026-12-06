package com.example.carecircle

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    private val context: Context get()=ApplicationProvider.getApplicationContext()
    @Test fun versionOneTasksSurviveUpgrade() = runBlocking {
        val name="migration-test-${System.nanoTime()}"
        context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null).use { db ->
            db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, dueDate TEXT NOT NULL, assignee TEXT NOT NULL, completed INTEGER NOT NULL)")
            db.execSQL("INSERT INTO tasks VALUES (1, 'Existing task', '2026-12-07', 'Sam', 1)")
            db.version=1
        }
        val db=Room.databaseBuilder(context,CareCircleDatabase::class.java,name).addMigrations(CareCircleDatabase.MIGRATION_1_2).build()
        try {
            val old=db.taskDao().getTaskById(1)!!
            assertEquals("Existing task",old.title);assertTrue(old.completed);assertEquals("",old.notes)
            db.careEntryDao().save(CareEntry(kind="appointment",title="Review",detail="Toronto",date="2026-12-07",time="09:00"))
            assertEquals(1,db.careEntryDao().list("appointment").size)
        } finally { db.close();context.deleteDatabase(name) }
    }
    @Test fun everyRecordTypePersistsAndSupportsUpdateAndDelete() = runBlocking {
        val name="records-test-${System.nanoTime()}"
        fun open()=Room.databaseBuilder(context,CareCircleDatabase::class.java,name).build()
        var db=open()
        try {
            db.taskDao().insertTask(Task(title="Task one",dueDate="",assignee="",notes="Remember"))
            db.taskDao().insertTask(Task(title="Task two",dueDate="",assignee=""))
            for(kind in listOf("appointment","medication","contact","profile","plan","checkin")) {
                db.careEntryDao().save(CareEntry(kind=kind,title="Saved $kind",detail="Detail",date="2026-12-06",time="09:00",notes="Notes",extra="1111"))
            }
            db.close();db=open()
            assertEquals(2,db.taskDao().getAllTasks().size)
            val task=db.taskDao().getAllTasks().last()
            assertEquals("Remember",task.notes)
            db.taskDao().updateTaskCompletion(task.id,true)
            assertTrue(db.taskDao().getTaskById(task.id)!!.completed)
            for(kind in listOf("appointment","medication","contact","profile","plan","checkin")) {
                val saved=db.careEntryDao().list(kind).single()
                assertEquals("Notes",saved.notes)
                db.careEntryDao().save(saved.copy(title="Updated"))
                assertEquals("Updated",db.careEntryDao().find(saved.id)!!.title)
                db.careEntryDao().delete(saved)
                assertTrue(db.careEntryDao().list(kind).isEmpty())
            }
            db.taskDao().deleteTask(task)
            assertEquals(1,db.taskDao().getAllTasks().size)
        } finally { db.close();context.deleteDatabase(name) }
    }
}
