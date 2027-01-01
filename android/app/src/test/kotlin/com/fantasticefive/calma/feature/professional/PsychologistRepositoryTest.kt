package com.fantasticefive.calma.feature.professional

import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Scope
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.data.*
import com.fantasticefive.calma.feature.professional.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PsychologistRepositoryTest {
    private val psychologist = Session.Active("psikolog@example.test", Role.Psychologist, "session")
    private val membership = DemoMembership("member", "case", psychologist.account, DemoAccessPeriod(1, 100))
    private val result = SharedScreeningResult("result", "SRQ-20", "fixture-v1", 8, 20, "Demo", "Kategori fixture")
    private val care = DemoConsent("case", "patient", psychologist.account, membership.id, Scope.Care,
        period = DemoAccessPeriod(1, 100))
    private val exactResult = care.copy(scope = Scope.CareResults, resultId = result.resultId)
    private val case = DemoPatientCase("patient", PatientSummary("case", "Demo", PatientStatus.PendingReview),
        membership, listOf(care, exactResult), result)

    @Test fun onlyAuthorizedCasesAppearAndResultIsVersioned() = runBlocking {
        val repository = DemoPsychologistRepository()
        val list = repository.patients(psychologist) as ClinicalLoad.Ready
        assertEquals(listOf("demo-case-01", "demo-case-02"), list.value.map { it.caseId })
        val review = repository.review(psychologist, "demo-case-01") as ClinicalLoad.Ready
        assertEquals("demo-fixture-v1", review.value.result?.instrumentVersion)
        assertEquals(8, review.value.result?.score)
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "demo-case-03"))
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "unknown"))
    }

    @Test fun wrongRoleOrDifferentPsychologistIsDeniedWithoutPatientMetadata() = runBlocking {
        val repository = DemoPsychologistRepository()
        for (session in listOf(Session.Guest, psychologist.copy(role = Role.Admin), psychologist.copy(role = Role.Student))) {
            assertEquals(ClinicalLoad.Denied, repository.patients(session))
            assertEquals(ClinicalLoad.Denied, repository.review(session, "demo-case-01"))
        }
        val other = psychologist.copy(account = "other@example.test")
        assertEquals(ClinicalLoad.Empty, repository.patients(other))
        assertEquals(ClinicalLoad.Denied, repository.review(other, "demo-case-01"))
    }

    @Test fun revokedExpiredOrReassignedMembershipDeniesCase() = runBlocking {
        var current = case
        var time = 2L
        val repository = DemoPsychologistRepository({ listOf(current) }, { time })
        assertTrue(repository.review(psychologist, "case") is ClinicalLoad.Ready)
        time = 100
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "case"))
        time = 2
        current = case.copy(membership = membership.copy(period = DemoAccessPeriod(revoked = true)))
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "case"))
        current = case.copy(membership = membership.copy(id = "new-membership"))
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "case"))
        current = case.copy(consents = listOf(care.copy(period = DemoAccessPeriod(revoked = true)), exactResult))
        assertEquals(ClinicalLoad.Denied, repository.review(psychologist, "case"))
        assertEquals(ClinicalLoad.Empty, repository.patients(psychologist))
    }

    @Test fun preciseResultGrantIsRequiredAndRevocationIsCheckedAgain() = runBlocking {
        var current = case
        val repository = DemoPsychologistRepository({ listOf(current) }, { 2 })
        assertEquals(result, (repository.review(psychologist, "case") as ClinicalLoad.Ready).value.result)
        for (invalid in listOf(exactResult.copy(resultId = "different"), exactResult.copy(patientId = "other"),
            exactResult.copy(recipient = "other"), exactResult.copy(membershipId = "old"),
            exactResult.copy(caseId = "other-case"), exactResult.copy(period = DemoAccessPeriod(revoked = true)))) {
            current = case.copy(consents = listOf(care, invalid))
            assertNull((repository.review(psychologist, "case") as ClinicalLoad.Ready).value.result)
        }
        current = case.copy(consents = listOf(care))
        assertNull((repository.review(psychologist, "case") as ClinicalLoad.Ready).value.result)
    }

    @Test fun onlineModeDoesNotExposeSyntheticClinicalData() = runBlocking {
        val repository = UnavailablePsychologistRepository()
        assertEquals(ClinicalLoad.Unavailable, repository.patients(psychologist))
        assertEquals(ClinicalLoad.Unavailable, repository.review(psychologist, "case"))
        assertEquals(ClinicalLoad.Denied, repository.review(Session.Guest, "case"))
    }
}
