package com.fantasticefive.calma.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.fantasticefive.calma.core.designsystem.*

private val palette = with(Ocean) {
    mapOf(
        "primary" to primary,
        "ink" to ink,
        "mist" to mist,
        "surface" to surface,
        "soft" to soft,
        "breeze" to breeze,
        "cream" to cream,
        "border" to border,
        "danger" to danger,
        "green" to green,
        "cardPrimary" to cardPrimary,
        "cardSecondary" to cardSecondary,
        "cardBorder" to cardBorder,
        "mood1" to mood1,
        "mood2" to mood2,
        "mood3" to mood3,
        "mood4" to mood4,
        "mood5" to mood5,
        "workspace" to workspace,
        "warning" to warning,
        "warningSurface" to warningSurface,
        "infoSurface" to infoSurface,
        "successSurface" to successSurface,
        "errorSurface" to errorSurface,
        "muted" to muted,
        "selected" to selected,
    )
}

@Composable
private fun Section(title: String) {
    Text(title, Modifier.padding(top = Space.sm).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun ComponentGallery(reduced: Boolean, setReduced: (Boolean) -> Unit, notify: (String) -> Unit) {
    CalmaCheckbox("Kurangi animasi", reduced, setReduced)
    Section("Tombol dan umpan balik")
    ButtonExamples(notify)
    Section("Form dan pilihan")
    FormExamples(notify)
    Section("Kartu dan status")
    CalmaCard { Text("Kartu utama", style = MaterialTheme.typography.titleMedium) }
    CalmaCard(style = CardStyle.Secondary) { Text("Kartu sekunder") }
    ClinicalInfoCard("Contoh catatan", "Hanya status alur peninjauan.", ReviewStatus.Pending)
    FeedbackTone.entries.forEach { tone ->
        CalmaFeedback("Contoh pesan singkat.", tone, Modifier.fillMaxWidth())
    }
    LoadingState()
    CalmaProgress(Modifier.fillMaxWidth(), .65f)
    EmptyState("Belum ada catatan", "Catatan akan muncul di sini.")
    ErrorState("Belum dapat memuat catatan.", { notify("Mencoba kembali…") })
    Section("Tren dengan hari kosong")
    MoodChart("Mood · 7 hari", sampleDays.mapIndexed { i, day -> if (i == 3) day.copy(mood = null) else day })
    MoodChart("Mood · tanpa data", emptyList())
    Section("LUMI · 12 ekspresi")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        LumiExpression.entries.forEach { expression ->
            val label = stringResource(expression.label)
            Column(Modifier.width(Space.mascot), horizontalAlignment = Alignment.CenterHorizontally) {
                Lumi(expression) { notify(label) }
                Text(label, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Section("Ocean Mist")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        palette.forEach { (label, color) ->
            Column(Modifier.width(Space.mascot)) {
                Box(Modifier.fillMaxWidth().height(Space.swatch)
                    .background(color, Corners.small).border(Space.hairline, Ocean.border, Corners.small))
                Text(label, style = MaterialTheme.typography.labelSmall)
                Text("#%06X".format(color.toArgb() and 0xffffff), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Section("Gradient per peran")
    CalmaRole.entries.forEach { role ->
        OceanBackground(Modifier.fillMaxWidth().height(Space.adminFade), role) {
            CalmaLogo(Modifier.align(Alignment.Center), stringResource(com.fantasticefive.calma.R.string.app_name))
            Text(role.label, Modifier.align(Alignment.BottomCenter).padding(Space.xs))
        }
    }
    Section("Plus Jakarta Sans")
    with(MaterialTheme.typography) {
        listOf(
            "Display" to displayMedium, "Judul halaman" to headlineLarge, "Judul" to headlineMedium,
            "Sapaan" to headlineSmall, "Bagian" to titleLarge, "Subjudul" to titleMedium,
            "Paragraf besar" to bodyLarge, "Paragraf" to bodyMedium, "Keterangan" to bodySmall,
            "Tombol" to labelLarge, "Label" to labelMedium, "Navigasi" to labelSmall,
        ).forEach { (label, style) -> Text(label, style = style) }
    }
}

@Composable
private fun ButtonExamples(notify: (String) -> Unit) {
    var dialog by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    CalmaButton("Buka dialog", { dialog = true }, Modifier.fillMaxWidth())
    CalmaButton("Buka panel", { sheet = true }, Modifier.fillMaxWidth(), ButtonStyle.Secondary)
    CalmaButton("Tampilkan pesan", { notify("Perubahan contoh tersimpan.") }, Modifier.fillMaxWidth(), ButtonStyle.Outlined)
    CalmaButton("Belum tersedia", {}, enabled = false)
    CalmaButton("Memuat", {}, loading = true)
    if (dialog) CalmaDialog("Lanjutkan?", "Ini hanya contoh konfirmasi.", "Lanjutkan",
        { dialog = false; notify("Selesai.") }, { dialog = false })
    if (sheet) CalmaBottomSheet("Panel informasi", { sheet = false }) {
        Text("Kamu bisa menutup panel ini kapan saja.")
    }
}

@Composable
private fun FormExamples(notify: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var allowed by rememberSaveable { mutableStateOf(false) }
    var choice by rememberSaveable { mutableIntStateOf(0) }
    var chip by rememberSaveable { mutableStateOf(false) }
    var level by rememberSaveable { mutableIntStateOf(3) }
    var mood by rememberSaveable { mutableStateOf<Mood?>(null) }
    CalmaTextField(input, { input = it }, "Nama contoh", helper = "Gunakan data simulasi.")
    CalmaSearchField(query, { query = it }, { notify("Pencarian simulasi.") })
    CalmaPasswordField(password, { password = it })
    CalmaTextField("", {}, "Contoh kesalahan", errorMessage = "Lengkapi kolom ini.")
    CalmaTextField("Contoh", {}, "Tidak aktif", enabled = false)
    CalmaCheckbox("Pilihan tambahan", allowed, { allowed = it })
    Column(Modifier.selectableGroup()) {
        listOf("Harian", "Mingguan").forEachIndexed { i, label ->
            CalmaRadioButton(label, choice == i, { choice = i })
        }
    }
    CalmaChip("Favorit", chip, { chip = !chip })
    CalmaSlider("Energi", level, { level = it })
    MoodSelector(mood, { mood = it })
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun ControlsPreview() {
    CalmaTheme {
        Column(Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            ButtonExamples {}
            MoodSelector(Mood.Good, {})
            MoodChart("Mood · 7 hari", sampleDays)
        }
    }
}
