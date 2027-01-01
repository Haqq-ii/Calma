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
import com.fantasticefive.calma.feature.professional.domain.CommunityFeed
import com.fantasticefive.calma.feature.professional.domain.CommunityStory
import com.fantasticefive.calma.feature.professional.ui.CommunityFeedContent
import com.fantasticefive.calma.feature.professional.ui.SpaceContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@DemoSuite
class CommunityUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun spaceRoutesToCareAndCommunity() {
        var destination = ""
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SpaceContent(Session.Active("demo", Role.Student, "test"),
                        { destination = "care" }, {}, {}, { destination = "community" }, {})
                }
            }
        }
        ui.onNodeWithText("Buka Calma Care ›").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("care", destination) }
        ui.onNodeWithText("Jelajahi komunitas ›").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("community", destination) }
    }

    @Test fun communityShowsEmptyErrorAndDeniedStates() {
        val state = mutableStateOf<CommunityFeed>(CommunityFeed.Empty)
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                CommunityFeedContent(state.value, { state.value = CommunityFeed.Empty }, {})
            }
        }
        ui.onNodeWithText("Belum ada cerita").assertIsDisplayed()
        ui.runOnIdle { state.value = CommunityFeed.Error }
        ui.onNodeWithText("Cerita tidak dapat dimuat. Coba lagi.").assertIsDisplayed()
        ui.onNodeWithText("Coba lagi", substring = false).performClick()
        ui.onNodeWithText("Belum ada cerita").assertIsDisplayed()
        ui.runOnIdle { state.value = CommunityFeed.Ready(listOf(
            CommunityStory("demo", "Senja", "Istirahat", "Cerita sintetis", "Contoh feed.", 1)
        )) }
        ui.onNodeWithText("DEMO · Cerita sintetis").assertIsDisplayed()
        ui.onNodeWithText("Senja").assertIsDisplayed()
        ui.runOnIdle { state.value = CommunityFeed.Denied }
        ui.onNodeWithText("Akses ditolak").assertIsDisplayed()
        ui.onNodeWithText("Cerita terbaru").assertDoesNotExist()
    }
}
