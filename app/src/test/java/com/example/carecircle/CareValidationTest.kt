package com.example.carecircle

import org.junit.Assert.*
import org.junit.Test

class CareValidationTest {
    @Test fun searchAndCompletionFiltersWorkTogether() {
        val task=Task(title="Prepare lunch",dueDate="2026-12-07",assignee="Sam",notes="Low salt")
        assertTrue(CareValidation.matchesTask(task," SALT ","open"))
        assertTrue(CareValidation.matchesTask(task,"sam","all"))
        assertFalse(CareValidation.matchesTask(task,"lunch","completed"))
        assertTrue(CareValidation.matchesTask(task.copy(completed=true),"lunch","completed"))
        assertFalse(CareValidation.matchesTask(task,"appointment","all"))
    }
    @Test fun phoneValidationAcceptsFormattedNumbersAndRejectsInvalidInput() {
        assertTrue(CareValidation.validPhone("+1 (416) 555-0100"))
        assertTrue(CareValidation.validPhone("911"))
        assertFalse(CareValidation.validPhone(""))
        assertFalse(CareValidation.validPhone("abc123"))
        assertFalse(CareValidation.validPhone("12"))
        assertFalse(CareValidation.validPhone("1234567890123456"))
    }
}
