package com.fantasticefive.calma.feature.baseline.ui

import com.fantasticefive.calma.feature.baseline.data.AppInfoRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineViewModelTest {
    private val repository = object : AppInfoRepository {
        override val versionName = "1.2.3-test"
    }
    private val model = BaselineViewModel(repository)

    @Test
    fun startsWithInfoHiddenAndVersionFromRepository() {
        assertFalse(model.uiState.value.showInfo)
        assertEquals(repository.versionName, model.uiState.value.versionName)
    }

    @Test
    fun togglingTwiceRestoresInitialState() {
        val initial = model.uiState.value
        model.toggleInfo()
        assertTrue(model.uiState.value.showInfo)
        assertEquals(initial.versionName, model.uiState.value.versionName)
        model.toggleInfo()
        assertEquals(initial, model.uiState.value)
    }
}
