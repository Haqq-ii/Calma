package com.fantasticefive.calma.showcase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.fantasticefive.calma.core.designsystem.*
import kotlinx.coroutines.launch

class ShowcaseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Showcase() }
    }
}

@Composable
internal fun Showcase(initialRole: CalmaRole = CalmaRole.Student) {
    var role by rememberSaveable { mutableStateOf(initialRole) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var catalog by rememberSaveable { mutableStateOf(false) }
    var reduced by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { message ->
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            snack.showSnackbar(message)
        }
    }
    BackHandler(catalog || tab != 0) { catalog = false; tab = 0 }
    CalmaTheme(reducedMotion = reduced) {
        Box(Modifier.fillMaxSize()) {
            val selected = role.tabs[tab]
            CalmaCapsuleLayout(role, selected, {
                tab = role.tabs.indexOf(it)
                catalog = false
            }) { bottom ->
                OceanBackground(role = role, backdrop = Backdrop.forTab(role, selected)) {
                    key(role, tab, catalog) {
                        Column(
                            Modifier.align(Alignment.TopCenter).widthIn(max = Space.contentMax)
                                .fillMaxSize().statusBarsPadding().displayCutoutPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = Space.gutter)
                                .padding(top = Space.xs, bottom = bottom),
                            verticalArrangement = Arrangement.spacedBy(Space.sm),
                        ) {
                            CalmaTopBar(
                                onNotifications = { notify("Belum ada notifikasi.") },
                                onProfile = { menu = true },
                            )
                            if (catalog) {
                                Heading("Galeri komponen")
                                CalmaButton("Kembali ke contoh", { catalog = false }, style = ButtonStyle.Secondary)
                                ComponentGallery(reduced, { reduced = it }, notify)
                            } else {
                                val title = if (tab > 0) stringResource(selected.title) else when (role) {
                                    CalmaRole.Student -> "Selamat pagi, Nara."
                                    CalmaRole.Psychologist -> "Dashboard"
                                    CalmaRole.Admin -> "Ringkasan operasional"
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
                                    Heading(title)
                                    Text("Data simulasi · " + role.label, color = Ocean.ink)
                                }
                                if (tab > 0) {
                                    EmptyState("Belum ada catatan", "Ini contoh tampilan kosong di " + title + ".")
                                } else when (role) {
                                    CalmaRole.Student -> StudentExample(notify)
                                    CalmaRole.Psychologist -> ProfessionalExample()
                                    CalmaRole.Admin -> AdminExample(notify)
                                }
                                CalmaButton("Galeri komponen", { catalog = true }, Modifier.fillMaxWidth())
                                CalmaButton("Ganti peran contoh", { menu = true }, Modifier.fillMaxWidth(), ButtonStyle.Outlined)
                            }
                        }
                    }
                }
            }
            CalmaSnackbarHost(snack, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(Space.sm))
        }
        if (menu) {
            CalmaBottomSheet("Pratinjau peran", { menu = false }) {
                Text("Hanya contoh tampilan dengan data simulasi.")
                CalmaRole.entries.forEach { item ->
                    CalmaButton(item.label, {
                        role = item
                        tab = 0
                        catalog = false
                        menu = false
                    }, Modifier.fillMaxWidth(), if (role == item) ButtonStyle.Primary else ButtonStyle.Secondary)
                }
                CalmaButton("Galeri komponen", {
                    menu = false
                    catalog = true
                }, Modifier.fillMaxWidth(), ButtonStyle.Outlined)
            }
        }
    }
}

internal val CalmaRole.label: String
    get() = when (this) {
        CalmaRole.Student -> "Mahasiswa"
        CalmaRole.Psychologist -> "Psikolog"
        CalmaRole.Admin -> "Administrator"
    }

@Composable
private fun Heading(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
}

internal val sampleDays = listOf(
    MoodDay("Min", Mood.Neutral), MoodDay("Sen", Mood.Low), MoodDay("Sel", Mood.Neutral),
    MoodDay("Rab", Mood.Good), MoodDay("Kam", Mood.Neutral), MoodDay("Jum", Mood.Good), MoodDay("Sab", Mood.Good),
)

@Composable
private fun StudentExample(notify: (String) -> Unit) {
    var mood by rememberSaveable { mutableStateOf<Mood?>(null) }
    CalmaCard(style = CardStyle.Hero) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
                Text("Bagaimana perasaanmu hari ini?", style = OceanType.heroTitle)
                Text("Luangkan waktu sejenak untuk dirimu.", color = Ocean.muted, style = OceanType.heroBody)
            }
            Lumi(LumiExpression.Menyapa, Modifier.fillMaxWidth(.32f)) { notify("Halo, aku LUMI.") }
        }
    }
    MoodSelector(mood, { mood = it })
    Text("Perkembanganmu", style = MaterialTheme.typography.titleLarge)
    MoodChart("Mood · 7 hari", sampleDays)
}

@Composable
private fun ProfessionalExample() {
    Text("Perlu ditinjau", style = MaterialTheme.typography.titleLarge)
    ClinicalInfoCard("Permintaan konsultasi", "Ringkasan simulasi · 08.24", ReviewStatus.Pending)
    ClinicalInfoCard("Catatan kunjungan", "Ringkasan simulasi · 09.00", ReviewStatus.Reviewed)
    CalmaCard {
        Text("Jadwal berikutnya", style = MaterialTheme.typography.titleLarge)
        Text("10.00 · Konsultasi daring")
    }
}

@Composable
private fun AdminExample(notify: (String) -> Unit) {
    CalmaCard(style = CardStyle.Workspace) {
        Text("12", style = MaterialTheme.typography.headlineLarge, color = Ocean.primary)
        Text("Verifikasi menunggu")
    }
    CalmaCard(style = CardStyle.Workspace) {
        Text("Verifikasi psikolog", style = MaterialTheme.typography.titleMedium)
        Text("12 permintaan menunggu tinjauan kredensial.", color = Ocean.muted)
        TextButton(onClick = { notify("Ini pratinjau antrean.") }) { Text("Buka antrean ›") }
    }
    CalmaCard(style = CardStyle.Workspace) {
        Text("Audit aktivitas", style = MaterialTheme.typography.titleMedium)
        Text("Tinjau aktivitas administratif yang tercatat.", color = Ocean.muted)
    }
}

@Preview(name = "Mahasiswa · 390", widthDp = 390, heightDp = 844)
@Preview(name = "Teks besar · 320", widthDp = 320, heightDp = 720, fontScale = 1.6f)
@Composable
private fun StudentPreview() = Showcase()

@Preview(name = "Psikolog · tablet", widthDp = 800, heightDp = 960)
@Composable
private fun ProfessionalPreview() = Showcase(CalmaRole.Psychologist)

@Preview(name = "Admin", widthDp = 390, heightDp = 844)
@Composable
private fun AdminPreview() = Showcase(CalmaRole.Admin)
