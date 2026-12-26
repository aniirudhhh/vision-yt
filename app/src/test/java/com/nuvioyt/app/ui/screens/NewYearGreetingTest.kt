package com.nuvioyt.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class NewYearGreetingTest {

    @Test
    fun triggersOnlyOnDec31AndJan1ThroughJan3() {
        assertNull(resolveNewYearGreetingYear(LocalDate.of(2026, 12, 30)))
        assertEquals(2027, resolveNewYearGreetingYear(LocalDate.of(2026, 12, 31)))
        assertEquals(2027, resolveNewYearGreetingYear(LocalDate.of(2027, 1, 1)))
        assertEquals(2027, resolveNewYearGreetingYear(LocalDate.of(2027, 1, 2)))
        assertEquals(2027, resolveNewYearGreetingYear(LocalDate.of(2027, 1, 3)))
        assertNull(resolveNewYearGreetingYear(LocalDate.of(2027, 1, 4)))
        assertNull(resolveNewYearGreetingYear(LocalDate.of(2027, 6, 15)))
    }

    @Test
    fun rollsOverCleanlyAcrossDecadeBoundary() {
        assertEquals(2030, resolveNewYearGreetingYear(LocalDate.of(2029, 12, 31)))
        assertEquals(2030, resolveNewYearGreetingYear(LocalDate.of(2030, 1, 1)))
    }
}
