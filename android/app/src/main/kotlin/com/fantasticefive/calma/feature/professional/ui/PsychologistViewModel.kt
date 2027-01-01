package com.fantasticefive.calma.feature.professional.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.data.PsychologistRepository
import com.fantasticefive.calma.feature.professional.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PsychologistScreenState {
    data object Initial : PsychologistScreenState
    data class Patients(val session: Session, val load: ClinicalLoad<List<PatientSummary>>) : PsychologistScreenState
    data class Review(val session: Session, val caseId: String, val load: ClinicalLoad<PatientReview>) : PsychologistScreenState
}

class PsychologistViewModel(private val repository: PsychologistRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<PsychologistScreenState>(PsychologistScreenState.Initial)
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun loadPatients(session: Session) {
        load(PsychologistScreenState.Patients(session, ClinicalLoad.Loading)) {
            PsychologistScreenState.Patients(session, safeRead { repository.patients(session) })
        }
    }

    fun loadReview(session: Session, caseId: String) {
        load(PsychologistScreenState.Review(session, caseId, ClinicalLoad.Loading)) {
            PsychologistScreenState.Review(session, caseId, safeRead { repository.review(session, caseId) })
        }
    }

    fun clear() {
        request?.cancel()
        mutableState.value = PsychologistScreenState.Initial
    }

    private fun load(loading: PsychologistScreenState, read: suspend () -> PsychologistScreenState) {
        request?.cancel()
        mutableState.value = loading
        request = viewModelScope.launch {
            val result = read()
            ensureActive()
            mutableState.value = result
        }
    }

    private suspend fun <T> safeRead(read: suspend () -> ClinicalLoad<T>): ClinicalLoad<T> = try {
        read()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ClinicalLoad.Error
    }
}
