package com.fantasticefive.calma.feature.professional.data

import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.feature.auth.data.Scope
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.domain.*

interface PsychologistRepository {
    suspend fun patients(session: Session): ClinicalLoad<List<PatientSummary>>
    suspend fun review(session: Session, caseId: String): ClinicalLoad<PatientReview>
}

fun createPsychologistRepository(): PsychologistRepository =
    if (BuildConfig.CALMA_MODE == "demo") DemoPsychologistRepository() else UnavailablePsychologistRepository()

/** Synthetic permission windows model expiry and revocation without a server or cache. */
internal data class DemoAccessPeriod(
    val startsAt: Long = 0L,
    val endsAt: Long = Long.MAX_VALUE,
    val revoked: Boolean = false,
) {
    fun activeAt(now: Long): Boolean = !revoked && now >= startsAt && now < endsAt
}

internal data class DemoMembership(
    val id: String,
    val caseId: String,
    val psychologist: String,
    val period: DemoAccessPeriod = DemoAccessPeriod(),
)

internal data class DemoConsent(
    val caseId: String,
    val patientId: String,
    val recipient: String,
    val membershipId: String,
    val scope: Scope,
    val resultId: String? = null,
    val period: DemoAccessPeriod = DemoAccessPeriod(),
)

internal data class DemoPatientCase(
    val patientId: String,
    val summary: PatientSummary,
    val membership: DemoMembership,
    val consents: List<DemoConsent>,
    val result: SharedScreeningResult?,
)

internal class DemoPsychologistRepository(
    private val cases: () -> List<DemoPatientCase> = { demoCases },
    private val now: () -> Long = System::currentTimeMillis,
) : PsychologistRepository {
    override suspend fun patients(session: Session): ClinicalLoad<List<PatientSummary>> {
        if (session !is Session.Active || !session.isPsychologist()) return ClinicalLoad.Denied
        val at = now()
        val permitted = cases().filter { it.permits(session, Scope.Care, at) }.map { it.summary }
        return if (permitted.isEmpty()) ClinicalLoad.Empty else ClinicalLoad.Ready(permitted)
    }

    override suspend fun review(session: Session, caseId: String): ClinicalLoad<PatientReview> {
        if (session !is Session.Active || !session.isPsychologist()) return ClinicalLoad.Denied
        val case = cases().singleOrNull { it.summary.caseId == caseId } ?: return ClinicalLoad.Denied
        val at = now()
        if (!case.permits(session, Scope.Care, at)) return ClinicalLoad.Denied
        val result = case.result?.takeIf { case.permits(session, Scope.CareResults, at, it.resultId) }
        return ClinicalLoad.Ready(PatientReview(case.summary, result))
    }

    private fun DemoPatientCase.permits(
        session: Session.Active, scope: Scope, at: Long, resultId: String? = null,
    ): Boolean = membership.caseId == summary.caseId && membership.psychologist == session.account &&
        membership.period.activeAt(at) && consents.any { grant ->
            grant.caseId == summary.caseId && grant.patientId == patientId &&
                grant.recipient == session.account && grant.membershipId == membership.id &&
                grant.scope == scope && grant.resultId == resultId && grant.period.activeAt(at)
        }
}

internal class UnavailablePsychologistRepository : PsychologistRepository {
    override suspend fun patients(session: Session): ClinicalLoad<List<PatientSummary>> = unavailable(session)
    override suspend fun review(session: Session, caseId: String): ClinicalLoad<PatientReview> = unavailable(session)

    private fun unavailable(session: Session): ClinicalLoad<Nothing> =
        if (session.isPsychologist()) ClinicalLoad.Unavailable else ClinicalLoad.Denied
}

private const val DemoPsychologist = "psikolog@example.test"

private fun demoCase(id: String, name: String, status: PatientStatus, grantResults: Boolean): DemoPatientCase {
    val caseId = "demo-case-$id"
    val patientId = "demo-patient-$id"
    val member = DemoMembership("demo-member-$id", caseId, DemoPsychologist)
    val result = SharedScreeningResult("demo-result-$id", "SRQ-20", "demo-fixture-v1", 8, 20,
        "16 Desember 2026", "Perlu evaluasi (contoh fixture)")
    val care = DemoConsent(caseId, patientId, DemoPsychologist, member.id, Scope.Care)
    val resultGrant = care.copy(scope = Scope.CareResults, resultId = result.resultId)
    return DemoPatientCase(patientId, PatientSummary(caseId, name, status), member,
        if (grantResults) listOf(care, resultGrant) else listOf(care), result)
}

private val demoCases = listOf(
    demoCase("01", "Aruna R. (Demo)", PatientStatus.PendingReview, true),
    demoCase("02", "Kirana L. (Demo)", PatientStatus.Active, false),
    demoCase("03", "Raka Y. (Demo)", PatientStatus.Active, true).let { case ->
        case.copy(consents = case.consents.map { it.copy(period = DemoAccessPeriod(revoked = true)) })
    },
)
