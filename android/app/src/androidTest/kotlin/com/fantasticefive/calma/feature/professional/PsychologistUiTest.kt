package com.fantasticefive.calma.feature.professional

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.fantasticefive.calma.DemoSuite
import com.fantasticefive.calma.core.designsystem.CalmaTheme
import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.data.createPsychologistRepository
import com.fantasticefive.calma.feature.professional.domain.*
import com.fantasticefive.calma.feature.professional.ui.DashboardContent
import com.fantasticefive.calma.feature.professional.ui.PatientsContent
import com.fantasticefive.calma.feature.professional.ui.ReviewContent
import com.fantasticefive.calma.feature.professional.ui.PsychologistReviewContent
import com.fantasticefive.calma.feature.professional.ui.PsychologistViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@DemoSuite
class PsychologistUiTest {
    @get:Rule val ui = createComposeRule()
    private val first = PatientSummary("demo-1", "Aruna (Demo)", PatientStatus.PendingReview)
    private val second = PatientSummary("demo-2", "Kirana (Demo)", PatientStatus.Active)
    private val result = SharedScreeningResult("demo-result", "SRQ-20", "fixture-v1", 8, 20, "Demo", "Kategori fixture")

    @Test fun dashboardOpensAuthorizedCaseByOpaqueId() {
        var caseId = ""
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    DashboardContent(ClinicalLoad.Ready(listOf(first, second)), {}, {}, { caseId = it })
                }
            }
        }
        ui.onNodeWithText(first.displayName).performScrollTo().performClick()
        ui.runOnIdle { assertEquals(first.caseId, caseId) }
        ui.onNodeWithText(second.displayName).assertDoesNotExist()
    }

    @Test fun patientFilterAndSearchOnlyShowPermittedEntries() {
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PatientsContent(ClinicalLoad.Ready(listOf(first, second)), {}, {})
                }
            }
        }
        ui.onAllNodesWithText("Aktif", substring = false).filter(hasClickAction()).onFirst().performClick()
        ui.onNodeWithText(second.displayName).assertIsDisplayed()
        ui.onNodeWithText(first.displayName).assertDoesNotExist()
        ui.onNode(hasSetTextAction()).performTextInput("unknown")
        ui.onNodeWithText("Pasien tidak ditemukan").assertIsDisplayed()
    }

    @Test fun reviewClearlyLabelsResultAndRemovesItWhenConsentIsRevoked() {
        val state = mutableStateOf<ClinicalLoad<PatientReview>>(ClinicalLoad.Ready(PatientReview(first, result)))
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) { ReviewContent(state.value, {}) }
            }
        }
        ui.onNodeWithText("SRQ-20 · 8/20").assertIsDisplayed()
        ui.onNodeWithText("Hasil skrining bukan diagnosis. Tinjauan profesional diperlukan.").assertIsDisplayed()
        ui.runOnIdle { state.value = ClinicalLoad.Ready(PatientReview(first, null)) }
        ui.onNodeWithText("Hasil skrining tidak tersedia").assertIsDisplayed()
        ui.onNodeWithText("SRQ-20 · 8/20").assertDoesNotExist()
        ui.runOnIdle { state.value = ClinicalLoad.Denied }
        ui.onNodeWithText("Akses ditolak").assertIsDisplayed()
        ui.onNodeWithText(first.displayName).assertDoesNotExist()
    }

    @Test fun reviewRechecksTheRepositoryWhenCaseOrSessionChanges() {
        val session = mutableStateOf(Session.Active("psikolog@example.test", Role.Psychologist, "demo"))
        val caseId = mutableStateOf("demo-case-01")
        val model = PsychologistViewModel(createPsychologistRepository())
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    PsychologistReviewContent(session.value, caseId.value, model)
                }
            }
        }
        ui.onNodeWithText("SRQ-20 · 8/20").assertIsDisplayed()
        ui.runOnIdle { caseId.value = "demo-case-03" }
        ui.onNodeWithText("Akses ditolak").assertIsDisplayed()
        ui.onNodeWithText("SRQ-20 · 8/20").assertDoesNotExist()
        ui.runOnIdle { caseId.value = "demo-case-01"; session.value = session.value.copy(role = Role.Admin) }
        ui.onNodeWithText("Akses ditolak").assertIsDisplayed()
        ui.onNodeWithText("Aruna R. (Demo)").assertDoesNotExist()
    }
}
