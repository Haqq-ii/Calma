package com.fantasticefive.calma.feature.student

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class DailyEntry(val day: LocalDate, val mood: Int, val sleep: Int?, val energy: Int?, val stress: Int?, val triggers: String, val activities: String, val sleepQuality: Int? = null, val note: String = "")
internal data class DiaryEntry(val id: String, val day: LocalDate, val body: String, val title: String = "")

/** Synthetic data owned by a single student's demo session. */
internal class StudentJournal {
    var preferences by androidx.compose.runtime.mutableStateOf(DemoPreferences())
    var displayName by androidx.compose.runtime.mutableStateOf<String?>(null)
    var avatar by androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null)
    private val daily = MutableStateFlow<List<DailyEntry>>(emptyList())
    private val notes = MutableStateFlow<List<DiaryEntry>>(emptyList())
    val days = daily.asStateFlow()
    val diary = notes.asStateFlow()

    @Synchronized fun record(entry: DailyEntry): Boolean {
        require(entry.mood in 1..5 && (entry.sleep == null || entry.sleep in 0..1440))
        require(listOfNotNull(entry.energy, entry.stress).all { it in 1..5 })
        if (daily.value.any { it.day == entry.day }) return false
        daily.value = listOf(entry) + daily.value
        return true
    }

    @Synchronized fun save(id: String, day: LocalDate, body: String, create: Boolean, title: String = ""): Boolean {
        require(body.isNotBlank() && body.length <= 10000)
        val existing = notes.value.find { it.id == id }
        if ((existing == null) != create) return false
        val note = DiaryEntry(id, existing?.day ?: day, body.trim(), title.trim())
        notes.value = if (create) listOf(note) + notes.value else notes.value.map { if (it.id == id) note else it }
        return true
    }

    fun newId(): String = UUID.randomUUID().toString()
    fun remove(id: String) { notes.value = notes.value.filterNot { it.id == id } }
}
