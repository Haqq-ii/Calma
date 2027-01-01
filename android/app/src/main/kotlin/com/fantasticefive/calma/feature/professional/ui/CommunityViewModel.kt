package com.fantasticefive.calma.feature.professional.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.data.CommunityRepository
import com.fantasticefive.calma.feature.professional.domain.CommunityFeed
import com.fantasticefive.calma.feature.professional.domain.canReadCommunity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CommunityViewModel(private val repository: CommunityRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<CommunityFeed>(CommunityFeed.Loading)
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun refresh(session: Session) {
        request?.cancel()
        if (!session.canReadCommunity()) {
            mutableState.value = CommunityFeed.Denied
            return
        }
        mutableState.value = CommunityFeed.Loading
        request = viewModelScope.launch {
            mutableState.value = try {
                repository.feed(session)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CommunityFeed.Error
            }
        }
    }
}
