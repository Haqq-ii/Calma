package com.fantasticefive.calma.core.cache

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.fantasticefive.calma.DemoSuite
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@DemoSuite
class OfflineUxTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fallbackExpiryAndRetryAffordance() {
        val state = mutableStateOf(CatalogState(CatalogDisplay.OFFLINE, emptyList(), false))
        var retries = 0
        compose.setContent { CatalogStatus(state.value) { retries++ } }
        compose.onNodeWithText("Katalog belum tersedia secara offline").assertExists()
        compose.onNodeWithText("Coba lagi").assertDoesNotExist()
        compose.runOnIdle { state.value = CatalogState(CatalogDisplay.CACHED, emptyList(), true) }
        compose.onNodeWithText("Menampilkan katalog tersimpan").assertExists()
        compose.onNodeWithText("Coba lagi").performClick()
        compose.runOnIdle {
            assertEquals(1, retries)
            state.value = CatalogState(CatalogDisplay.EXPIRED, emptyList(), false)
        }
        compose.onNodeWithText("Katalog tersimpan sudah kedaluwarsa").assertExists()
        compose.onNodeWithText("Coba lagi").assertDoesNotExist()
    }
}
