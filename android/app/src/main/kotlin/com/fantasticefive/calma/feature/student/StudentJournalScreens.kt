package com.fantasticefive.calma.feature.student

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fantasticefive.calma.core.designsystem.*
import java.time.LocalDate

@Composable
internal fun CheckInScreen(store: StudentJournal, initial: Mood?, back: () -> Unit, history: () -> Unit) {
    val days by store.days.collectAsStateWithLifecycle()
    if (days.any { it.day == LocalDate.now() }) {
        CalmaCard {
            Text("Check-in hari ini tersimpan")
            TextButton(history) { Text("Lihat riwayat") }
            TextButton(back) { Text("Kembali") }
        }
        return
    }
    var page by remember { mutableIntStateOf(0) }
    var mood by remember { mutableStateOf(initial) }
    var sleep by remember { mutableStateOf("") }
    var energy by remember { mutableStateOf<Int?>(null) }
    var stress by remember { mutableStateOf<Int?>(null) }
    var triggers by remember { mutableStateOf(emptySet<String>()) }
    var quality by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("") }
    val validSleep = sleep.isBlank() || sleep.toIntOrNull() in 0..1440
    Text("${page + 1} dari 3")
    when (page) {
        0 -> { Text("Bagaimana perasaanmu hari ini?"); MoodSelector(mood, { mood = it }) }
        1 -> {
            OutlinedTextField(sleep, { sleep = it }, label = { Text("Tidur (menit, opsional)") }, isError = !validSleep,
                supportingText = { Text("0–1440 menit") }, singleLine = true)
            Rating("Kualitas tidur", quality) { quality = it }
        }
        else -> {
            Rating("Stres", stress) { stress = it }
            Rating("Energi", energy) { energy = it }
            Text("Pemicu (opsional)")
            FlowRow {
                listOf("Tugas", "Ujian", "Relasi", "Lainnya", "Keluarga", "Keuangan", "Kesehatan").forEach { label ->
                    FilterChip(label in triggers, { triggers = if (label in triggers) triggers - label else triggers + label }, label = { Text(label) })
                }
            }
            OutlinedTextField(note, { note = it }, label = { Text("Catatan opsional") })
            OutlinedTextField(activity, { activity = it }, label = { Text("Aktivitas (opsional)") })
        }
    }
    Button(onClick = {
        if (page < 2) page++ else mood?.let {
            store.record(DailyEntry(LocalDate.now(), it.level, sleep.toIntOrNull(), energy, stress, triggers.joinToString(), activity.trim(), quality, note.trim()))
        }
    }, enabled = mood != null && validSleep) { Text(if (page == 2) "Simpan check-in" else "Lanjut") }
    if (page > 0) TextButton({ page-- }) { Text("Sebelumnya") }
}

@Composable
private fun Rating(title: String, selected: Int?, select: (Int) -> Unit) {
    Text(title)
    Row { (1..5).forEach { FilterChip(selected == it, { select(it) }, label = { Text(it.toString()) }) } }
}

@Composable
internal fun DailyHistory(store: StudentJournal) {
    val days by store.days.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<DailyEntry?>(null) }
    if (days.isEmpty()) Text("Belum ada check-in.")
    days.forEach { entry ->
        TextButton({ detail = entry }) { Text("${entry.day} · ${stringResource(Mood.entries.single { it.level == entry.mood }.label)}") }
    }
    detail?.let {
        AlertDialog(onDismissRequest = { detail = null }, title = { Text("Check-in ${it.day}") },
            text = { Text("Tidur (menit): ${it.sleep ?: "—"}\nKualitas tidur: ${it.sleepQuality ?: "—"}\nEnergi: ${it.energy ?: "—"}\nStres: ${it.stress ?: "—"}\nPemicu: ${it.triggers.ifBlank { "—" }}\nAktivitas: ${it.activities.ifBlank { "—" }}\nCatatan: ${it.note.ifBlank { "—" }}") },
            confirmButton = { TextButton({ detail = null }) { Text("Tutup") } })
    }
}

@Composable
internal fun DiaryList(store: StudentJournal, open: (String?) -> Unit) {
    val notes by store.diary.collectAsStateWithLifecycle()
    Text("Diary pribadi")
    Button({ open(null) }) { Text("Tulis diary") }
    if (notes.isEmpty()) Text("Belum ada catatan.")
    notes.forEach { TextButton({ open(it.id) }) { Text("${it.day} · ${it.title.ifBlank { it.body.take(64) }}") } }
}

@Composable
internal fun DiaryEditor(store: StudentJournal, id: String?, back: () -> Unit) {
    val notes by store.diary.collectAsStateWithLifecycle()
    val existing = notes.find { it.id == id }
    if (id != null && existing == null) { Text("Catatan tidak tersedia."); return }
    val key = remember(id) { id ?: store.newId() }
    var edit by remember(id) { mutableStateOf(id == null) }
    var remove by remember { mutableStateOf(false) }
    var body by remember(id) { mutableStateOf(existing?.body.orEmpty()) }
    var title by remember(id) { mutableStateOf(existing?.title.orEmpty()) }
    if (edit) {
        OutlinedTextField(title, { title = it }, label = { Text("Judul") }, singleLine = true)
        Text("Pribadi · Hanya kamu yang dapat membaca catatan ini.")
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("Catatanmu") },
            minLines = 4, isError = body.length > 10000, supportingText = { Text("${body.length}/10000") })
        Button({ if (store.save(key, LocalDate.now(), body, id == null, title)) back() }, enabled = body.isNotBlank() && body.length <= 10000) { Text("Simpan") }
    } else {
        Text(existing?.title.orEmpty(), style = MaterialTheme.typography.titleLarge)
        Text(existing?.body.orEmpty())
        TextButton({ edit = true }) { Text("Edit") }
        TextButton({ remove = true }) { Text("Hapus catatan") }
    }
    if (remove) CalmaDialog("Hapus catatan?", "Catatan ini akan dihapus dari sesi demo.", "Hapus", { remove = false; store.remove(key); back() }, { remove = false })
}
