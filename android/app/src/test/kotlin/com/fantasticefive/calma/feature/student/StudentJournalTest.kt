package com.fantasticefive.calma.feature.student

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StudentJournalTest {
    private val day = LocalDate.of(2027, 1, 1)
    @Test fun dailyEntryIsUniqueAndSessionScoped() {
        val store = StudentJournal()
        val entry = DailyEntry(day, 3, 480, null, 2, "", "")
        assertTrue(store.record(entry))
        assertFalse(store.record(entry.copy(mood = 4)))
        assertEquals(listOf(entry), store.days.value)
        assertTrue(StudentJournal().days.value.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { store.record(entry.copy(sleep = 1441)) }
    }
    @Test fun diaryRequiresOwnedEntryAndRejectsDuplicateCreate() {
        val store = StudentJournal()
        val id = store.newId()
        assertTrue(store.save(id, day, "Fixture", true))
        assertFalse(store.save(id, day, "Duplicate", true))
        assertFalse(StudentJournal().save(id, day, "Other", false))
        assertTrue(store.save(id, day.plusDays(1), "Edited", false))
        assertEquals(DiaryEntry(id, day, "Edited"), store.diary.value.single())
        store.remove(id)
        assertTrue(store.diary.value.isEmpty())
    }
}
