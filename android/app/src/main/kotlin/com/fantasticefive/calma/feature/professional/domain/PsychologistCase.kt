package com.fantasticefive.calma.feature.professional.domain

import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session

internal fun Session.isPsychologist(): Boolean = this is Session.Active && role == Role.Psychologist

enum class PatientStatus(val label: String) {
    PendingReview("Perlu ditinjau"), Active("Aktif"),
}

data class PatientSummary(
    val caseId: String,
    val displayName: String,
    val status: PatientStatus,
)

/** A versioned, already computed synthetic result; the UI performs no scoring. */
data class SharedScreeningResult(
    val resultId: String,
    val instrument: String,
    val instrumentVersion: String,
    val score: Int,
    val maximum: Int,
    val completedOn: String,
    val categoryLabel: String,
)

data class PatientReview(
    val patient: PatientSummary,
    val result: SharedScreeningResult?,
)

sealed interface ClinicalLoad<out T> {
    data object Loading : ClinicalLoad<Nothing>
    data object Empty : ClinicalLoad<Nothing>
    data object Denied : ClinicalLoad<Nothing>
    data object Unavailable : ClinicalLoad<Nothing>
    data object Error : ClinicalLoad<Nothing>
    data class Ready<T>(val value: T) : ClinicalLoad<T>
}
