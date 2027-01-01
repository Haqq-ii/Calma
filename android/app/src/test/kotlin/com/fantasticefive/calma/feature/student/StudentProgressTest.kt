package com.fantasticefive.calma.feature.student

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StudentProgressTest {
    @Test fun periodIncludesBothBoundariesAndPreservesMissingMeasurements() {
        val end = LocalDate.of(2027, 1, 1)
        for (period in listOf(7, 30)) {
            val start = end.minusDays(period - 1L)
            val first = DailyEntry(start, 1, 0, null, null, "", "")
            val last = first.copy(day = end, mood = 5, sleep = null)
            val days = progressDays(listOf(last, first.copy(day = start.minusDays(1)), first, last.copy(day = end.plusDays(1))), end, period)
            assertEquals(period, days.size)
            assertEquals(first, days.first().entry)
            assertEquals(last, days.last().entry)
            assertEquals(2, days.count { it.entry != null })
            assertTrue(days.zipWithNext().all { (a, b) -> a.date.plusDays(1) == b.date })
        }
    }
}
