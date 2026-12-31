package com.fantasticefive.calma.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.auth.ui.message
import com.fantasticefive.calma.feature.auth.ui.demoMode
import com.fantasticefive.calma.feature.auth.ui.modeLabel

internal val CapsuleItem.destination: Route
    get() = when (this) {
        CapsuleItem.Home -> Route.Home
        CapsuleItem.Mind -> Route.Mind
        CapsuleItem.Explore -> Route.Education
        CapsuleItem.SpaceTab -> Route.Space
        CapsuleItem.Dashboard -> Route.PsychDashboard
        CapsuleItem.Patients -> Route.PatientList
        CapsuleItem.Schedule -> Route.Schedule
        CapsuleItem.AdminHome -> Route.AdminDashboard
        CapsuleItem.Users -> Route.AdminUsers
        CapsuleItem.Manage -> Route.AdminManage
    }

private val CalmaRole.profile: Route
    get() = when (this) {
        CalmaRole.Student -> Route.Profile
        CalmaRole.Psychologist -> Route.ProfessionalProfile
        CalmaRole.Admin -> Route.AdminSettings
    }

@Composable
internal fun ShellPage(route: Route, title: String, actions: Actions) {
    val role = when (route) {
        is Route.Student -> CalmaRole.Student
        is Route.Psychologist -> CalmaRole.Psychologist
        is Route.Admin -> CalmaRole.Admin
        is Route.Shared -> return
    }
    val selected = role.tabs.singleOrNull { it.destination == route }
    if (selected != null) {
        CalmaCapsuleLayout(role, selected, { tab ->
            actions.open(tab.destination, tab = true)
        }) { bottom -> Body(role, route, title, actions, bottom, true) }
    } else {
        Body(role, route, title, actions, Space.lg, false)
    }
}

@Composable
private fun Body(role: CalmaRole, route: Route, title: String, actions: Actions, bottom: Dp, root: Boolean) {
    val profile = route == role.profile
    val ui by actions.model.ui.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    val roleName = when (role) {
        CalmaRole.Student -> "Mahasiswa"
        CalmaRole.Psychologist -> "Psikolog"
        CalmaRole.Admin -> "Administrator"
    }
    val background = when (route) {
        Route.Home -> Backdrop.Home
        Route.Space, Route.Care, Route.Community, is Route.CarePlan -> Backdrop.SpacePage
        Route.LumiChat -> Backdrop.Conversation
        Route.Privacy -> Backdrop.Access
        Route.Education, is Route.EducationDetail -> Backdrop.Explore
        is Route.Student -> Backdrop.Mind
        else -> Backdrop.forTab(role)
    }
    OceanBackground(role = role, backdrop = background) {
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = Space.contentMax).fillMaxSize()
                .statusBarsPadding().displayCutoutPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = Space.gutter).padding(top = Space.xs, bottom = bottom)
                .then(if (!root) Modifier.navigationBarsPadding() else Modifier),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            if (root) {
                CalmaTopBar(
                    onProfile = { actions.open(role.profile) },
                    onNotifications = if (role == CalmaRole.Student) { { actions.open(Route.Notifications) } } else null,
                )
            } else {
                CalmaIconButton("Kembali", actions::back) { Text("←", style = MaterialTheme.typography.headlineMedium) }
            }
            Text(title, Modifier.testTag("page").semantics { heading() }, style = if (role == CalmaRole.Admin) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge)
            Text("$modeLabel · $roleName", style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
            if (profile) {
                val settings by actions.model.settings.collectAsStateWithLifecycle()
                CalmaCard {
                    Row(
                        Modifier.fillMaxWidth().toggleable(
                            value = settings.reducedMotion,
                            role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = actions.model::motionChanged,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Kurangi animasi", Modifier.weight(1f))
                        Switch(settings.reducedMotion, onCheckedChange = null)
                    }
                    Text(if (demoMode) "Akun simulasi" else "Akun pengembangan", style = MaterialTheme.typography.titleMedium)
                    Text(if (demoMode) "Sesi hanya berlaku di perangkat ini." else "Keluar akan menghapus sesi di perangkat ini.")
                    ui.issue?.let { CalmaFeedback(it.message, FeedbackTone.Error) }
                    CalmaButton("Keluar", { confirm = true }, Modifier.fillMaxWidth(), loading = ui.busy)
                }
            }
            if (route == Route.Home) {
                CalmaCard(style = CardStyle.Hero) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Column(Modifier.weight(1f)) {
                            Text("Bagaimana perasaanmu hari ini?", style = OceanType.heroTitle)
                            Text("Luangkan waktu sejenak untuk dirimu.", style = OceanType.heroBody, color = Ocean.muted)
                            TextButton({ actions.open(Route.DailyCheckIn) }, contentPadding = PaddingValues(Space.micro)) {
                                Text("Mulai check-in ›", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Lumi(LumiExpression.Menyapa, Modifier.width(Space.heroLumi).aspectRatio(115f / 102f))
                    }
                }
                MoodSelector(null, { actions.open(Route.DailyCheckIn) })
            }
            if (route == Route.Education) {
                Text("Ruang Jeda · Katalog artikel, video dan audio belum tersedia.")
            }
            if (!profile) {
                Text("Pratinjau navigasi · Fitur ini belum aktif.", style = MaterialTheme.typography.bodyMedium)
            }
            links(route).forEach { (label, target) ->
                CalmaCard(style = if (role == CalmaRole.Admin) CardStyle.Workspace else CardStyle.Secondary) {
                    TextButton({ actions.open(target) }, Modifier.fillMaxWidth()) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text("›")
                    }
                }
            }
            TextButton(actions::help) { Text("Bantuan segera", color = Ocean.danger) }
        }
    }
    if (confirm) CalmaDialog(
        "Keluar dari Calma?", if (demoMode) "Sesi demo akan ditutup di perangkat ini." else "Hapus sesi di perangkat ini?", "Ya, keluar",
        { confirm = false; actions.model.logout() }, { confirm = false },
    )
}

private fun links(route: Route): List<Pair<String, Route>> = when (route) {
    Route.Home -> listOf("Perkembanganmu" to Route.Progress, "Diary pribadi" to Route.Diary, "Riwayat" to Route.History)
    Route.Progress -> listOf("Riwayat" to Route.History)
    Route.Diary -> listOf("Tulis diary" to Route.DiaryEdit())
    Route.Mind -> listOf("Konsultasi langsung" to Route.ConsultationRequest, "Penugasan" to Route.AssignmentList,
        "Riwayat" to Route.History)
    Route.Space -> listOf("LUMI" to Route.LumiChat, "Komunitas" to Route.Community,
        "Calma Care" to Route.Care)
    Route.Care -> listOf("Ajukan konsultasi" to Route.ConsultationRequest)
    Route.LumiChat -> listOf("Konteks LUMI" to Route.LumiContext)
    Route.Community -> listOf("Buat unggahan" to Route.CreatePost)
    Route.Profile -> listOf("Edit profil" to Route.ProfileEdit, "Privasi & izin" to Route.Privacy)
    Route.ProfileEdit -> listOf("Foto profil" to Route.AvatarSource)
    Route.AvatarSource -> listOf("Kamera" to Route.AvatarCamera)
    Route.PsychDashboard -> listOf("Knowledge Base" to Route.KnowledgeBase)
    Route.AdminDashboard -> listOf("Verifikasi psikolog" to Route.AdminVerifications, "Audit aktivitas" to Route.AdminAudit)
    Route.AdminManage -> listOf("Verifikasi psikolog" to Route.AdminVerifications,
        "Laporan komunitas" to Route.AdminReports, "Audit aktivitas" to Route.AdminAudit, "Pengaturan" to Route.AdminSettings)
    else -> emptyList()
}
