package com.fantasticefive.calma.navigation

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.fantasticefive.calma.feature.student.*

@Composable
internal fun StudentContent(route: Route, actions: Actions): Boolean {
    val journal = actions.studentJournal
    when (route) {
        Route.DailyCheckIn, Route.History, Route.Diary, is Route.DiaryEdit -> {
            if (journal == null) Text("Layanan ini belum tersedia untuk akun online.")
            else {
                Text("Demo · Gunakan data sintetis. Data dihapus saat sesi berakhir.")
                when (route) {
                    Route.DailyCheckIn -> CheckInScreen(journal, actions.initialMood, actions::back) { actions.open(Route.History) }
                    Route.History -> DailyHistory(journal)
                    Route.Diary -> {
                        var selected by remember { mutableStateOf<String?>(null) }
                        val id = selected
                        if (id != null) {
                            androidx.activity.compose.BackHandler { selected = null }
                            DiaryEditor(journal, id) { selected = null }
                            TextButton({ selected = null }) { Text("Daftar catatan") }
                        } else DiaryList(journal) { if (it == null) actions.open(Route.DiaryEdit()) else selected = it }
                    }
                    is Route.DiaryEdit -> DiaryEditor(journal, route.entryId, actions::back)
                    else -> Unit
                }
            }
        }
        Route.Progress -> if (journal == null) Text("Riwayat perkembangan online belum tersedia.") else {
            Text("Demo · Riwayat sesi ini")
            StudentProgress(journal) { actions.open(Route.History) }
        }
        Route.ProfileEdit -> {
            StudentIdentity(actions)
            if (journal != null) {
                var name by remember { mutableStateOf(journal.displayName.orEmpty()) }
                OutlinedTextField(name, { name = it }, label = { Text("Nama tampilan demo") }, singleLine = true)
                Button({ journal.displayName = name.trim(); actions.back() }, enabled = name.isNotBlank() && name.length <= 80) { Text("Simpan nama demo") }
            } else Text("Pengubahan profil online belum tersedia.")
            TextButton({ actions.open(Route.AvatarSource) }) { Text("Foto profil") }
        }
        Route.Privacy -> {
            Text("Privasi & izin berbagi")
            Text("Diary dan check-in tetap pribadi. Pengelolaan izin memerlukan tujuan, penerima, dan data persetujuan dari layanan.")
            Text("Daftar persetujuan aktif belum tersedia.")
        }
        Route.AvatarSource -> if (journal != null) DemoAvatar(journal) else Text("Penyimpanan foto profil privat belum tersedia.")
        else -> return false
    }
    return true
}
