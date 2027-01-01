package com.fantasticefive.calma.feature.professional.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.domain.*

/** Content slots for the existing psychologist host; callbacks use opaque case IDs only. */
@Composable
fun PsychologistDashboardContent(session: Session, model: PsychologistViewModel, onPatients: () -> Unit, onCase: (String) -> Unit) {
    val state = patientLoad(session, model)
    DashboardContent(state, { model.loadPatients(session) }, onPatients, onCase)
}

@Composable
fun PsychologistPatientsContent(session: Session, model: PsychologistViewModel, onCase: (String) -> Unit) {
    val state = patientLoad(session, model)
    PatientsContent(state, { model.loadPatients(session) }, onCase)
}

@Composable
private fun patientLoad(session: Session, model: PsychologistViewModel): ClinicalLoad<List<PatientSummary>> {
    val state by model.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(session, model) {
        model.loadPatients(session)
        onPauseOrDispose { model.clear() }
    }
    if (!session.isPsychologist()) return ClinicalLoad.Denied
    return (state as? PsychologistScreenState.Patients)?.takeIf { it.session == session }?.load ?: ClinicalLoad.Loading
}

@Composable
fun PsychologistReviewContent(session: Session, caseId: String, model: PsychologistViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(session, caseId, model) {
        model.loadReview(session, caseId)
        onPauseOrDispose { model.clear() }
    }
    val load = if (!session.isPsychologist()) ClinicalLoad.Denied
        else (state as? PsychologistScreenState.Review)?.takeIf { it.session == session && it.caseId == caseId }?.load
            ?: ClinicalLoad.Loading
    ReviewContent(load, { model.loadReview(session, caseId) })
}

@Composable
internal fun DashboardContent(
    state: ClinicalLoad<List<PatientSummary>>, onRetry: () -> Unit, onPatients: () -> Unit, onCase: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        when (state) {
            is ClinicalLoad.Ready -> {
                Text("DEMO · Data pasien sintetis", color = Ocean.muted, style = MaterialTheme.typography.labelMedium)
                CalmaCard(style = CardStyle.Workspace) {
                    Text("Pesan konsultasi awal", style = MaterialTheme.typography.titleMedium)
                    Text("Layanan percakapan belum terhubung.", color = Ocean.muted)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Perlu ditinjau", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onPatients) { Text("Lihat semua") }
                }
                val pending = state.value.filter { it.status == PatientStatus.PendingReview }
                if (pending.isEmpty()) EmptyState("Antrean kosong", "Belum ada kasus berizin yang perlu ditinjau.")
                else pending.forEach { PatientCard(it, onCase) }
                CalmaCard(style = CardStyle.Workspace) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                        Column(Modifier.weight(1f)) {
                            Text(state.value.size.toString(), color = Ocean.primary, style = MaterialTheme.typography.headlineLarge)
                            Text("Kasus berizin", color = Ocean.muted)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(pending.size.toString(), color = Ocean.primary, style = MaterialTheme.typography.headlineLarge)
                            Text("Perlu ditinjau", color = Ocean.muted)
                        }
                    }
                }
                Text("Jadwal berikutnya", style = MaterialTheme.typography.titleLarge)
                EmptyState("Jadwal belum tersedia", "Modul jadwal belum terhubung.")
                CalmaButton("Lihat daftar pasien", onPatients, Modifier.fillMaxWidth(), style = ButtonStyle.Outlined)
            }
            else -> ClinicalStatus(state, onRetry)
        }
    }
}

@Composable
internal fun PatientsContent(state: ClinicalLoad<List<PatientSummary>>, onRetry: () -> Unit, onCase: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        when (state) {
            is ClinicalLoad.Ready -> {
                var query by remember { mutableStateOf("") }
                var filter by remember { mutableStateOf<PatientStatus?>(null) }
                Text("DEMO · Data pasien sintetis", color = Ocean.muted, style = MaterialTheme.typography.labelMedium)
                CalmaTextField(query, { query = it }, "Cari nama pasien", Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    CalmaChip("Semua", filter == null, { filter = null })
                    PatientStatus.entries.forEach { status -> CalmaChip(status.label, filter == status, { filter = status }) }
                }
                val matching = state.value.filter { (filter == null || it.status == filter) && it.displayName.contains(query.trim(), ignoreCase = true) }
                if (matching.isEmpty()) EmptyState("Pasien tidak ditemukan", "Coba ubah kata pencarian atau filter.")
                else matching.forEach { PatientCard(it, onCase) }
            }
            else -> ClinicalStatus(state, onRetry)
        }
    }
}

@Composable
private fun PatientCard(patient: PatientSummary, onCase: (String) -> Unit) {
    CalmaCard(Modifier.clickable(role = Role.Button, onClick = { onCase(patient.caseId) }), CardStyle.Workspace) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Column(Modifier.weight(1f)) {
                Text(patient.displayName, style = MaterialTheme.typography.titleMedium)
                Text("Izin akses kasus aktif", style = MaterialTheme.typography.bodySmall, color = Ocean.muted)
            }
            val tone = if (patient.status == PatientStatus.PendingReview) FeedbackTone.Warning else FeedbackTone.Success
            Surface(shape = Corners.pill, color = tone.fill, contentColor = tone.text) {
                Text(patient.status.label, Modifier.padding(Space.xs), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun ReviewContent(state: ClinicalLoad<PatientReview>, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        when (state) {
            is ClinicalLoad.Ready -> {
                val review = state.value
                Text("DEMO · Data pasien sintetis", color = Ocean.muted, style = MaterialTheme.typography.labelMedium)
                Text(review.patient.displayName, style = MaterialTheme.typography.headlineMedium)
                Text("Izin akses kasus aktif", color = Ocean.muted)
                Text("Skrining terakhir", style = MaterialTheme.typography.titleLarge)
                val result = review.result
                if (result == null) {
                    EmptyState("Hasil skrining tidak tersedia", "Belum ada izin aktif untuk hasil skrining ini.")
                } else {
                    CalmaCard {
                        Text("${result.instrument} · ${result.score}/${result.maximum}", style = MaterialTheme.typography.titleMedium)
                        Text(result.completedOn, color = Ocean.muted)
                        Text("Versi ${result.instrumentVersion}", style = MaterialTheme.typography.labelMedium)
                        Text(result.categoryLabel, style = MaterialTheme.typography.titleSmall)
                        CalmaFeedback("Hasil skrining bukan diagnosis. Tinjauan profesional diperlukan.", FeedbackTone.Information)
                    }
                    Text("Respons yang dibagikan", style = MaterialTheme.typography.titleMedium)
                    Text("Jawaban individual belum dibagikan. Sinyal keselamatan harus ditinjau terpisah.", color = Ocean.muted)
                }
                Text("Catatan klinis", style = MaterialTheme.typography.titleMedium)
                EmptyState("Belum ada asesmen awal", "Dokumentasi dan tindak lanjut profesional belum tersedia pada tahap ini.")
                CalmaButton("Periksa ulang izin", onRetry, Modifier.fillMaxWidth(), style = ButtonStyle.Outlined)
            }
            else -> ClinicalStatus(state, onRetry)
        }
    }
}

@Composable
private fun ClinicalStatus(state: ClinicalLoad<*>, onRetry: () -> Unit) {
    when (state) {
        ClinicalLoad.Loading -> LoadingState()
        ClinicalLoad.Empty -> EmptyState("Antrean kosong", "Belum ada kasus berizin yang tersedia.")
        ClinicalLoad.Denied -> EmptyState("Akses ditolak", "Keanggotaan kasus atau persetujuan yang sah diperlukan.")
        ClinicalLoad.Unavailable -> EmptyState("Layanan belum tersedia", "Sumber data profesional belum terhubung.")
        ClinicalLoad.Error -> ErrorState("Data tidak dapat dimuat. Coba lagi.", onRetry)
        is ClinicalLoad.Ready -> Unit
    }
}
