package com.fantasticefive.calma.feature.student

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import com.fantasticefive.calma.core.designsystem.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal data class DemoPreferences(
    val daily: Boolean = false,
    val consultation: Boolean = false,
    val time: LocalTime = LocalTime.of(8, 0),
    val adaptiveHome: Boolean = true,
)

@Composable
internal fun DemoSettings(store: StudentJournal) {
    var expanded by remember { mutableStateOf(false) }
    if (!expanded) {
        TextButton({ expanded = true }) { Text("Pengaturan demo") }
        return
    }
    var draft by remember(store.preferences) { mutableStateOf(store.preferences) }
    var picking by remember { mutableStateOf(false) }
    val context = LocalContext.current
    CalmaCard {
        Text("Pengaturan demo", style = MaterialTheme.typography.titleMedium)
        Text("Preferensi berlaku selama sesi ini. Pengingat disimulasikan tanpa mengirim notifikasi.")
        Option("Pengingat harian", draft.daily) { draft = draft.copy(daily = it) }
        Option("Pengingat konsultasi", draft.consultation) { draft = draft.copy(consultation = it) }
        if (draft.daily) {
            TextButton({ picking = true }) { Text("Waktu lokal · " + draft.time.format(DateTimeFormatter.ofPattern("HH.mm"))) }
        }
        Option("Personalisasi Home", draft.adaptiveHome) { draft = draft.copy(adaptiveHome = it) }
        Button({ store.preferences = draft; expanded = false }) { Text("Simpan preferensi demo") }
        TextButton({ expanded = false }) { Text("Batalkan") }
    }
    if (picking) DisposableEffect(context) {
        val dialog = TimePickerDialog(context, { _, hour, minute ->
            draft = draft.copy(time = LocalTime.of(hour, minute))
        }, draft.time.hour, draft.time.minute, true)
        dialog.setOnDismissListener { picking = false }
        dialog.show()
        onDispose { dialog.setOnDismissListener(null); dialog.dismiss() }
    }
}

@Composable
private fun Option(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Space.touch).toggleable(checked, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, null)
    }
}
