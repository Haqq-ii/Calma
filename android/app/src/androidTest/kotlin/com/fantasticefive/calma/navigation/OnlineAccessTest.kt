package com.fantasticefive.calma.navigation

import com.fantasticefive.calma.TestProjectSuite
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.MainActivity
import java.util.UUID
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

@TestProjectSuite
class OnlineAccessTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun await(matcher: SemanticsMatcher) {
        ui.waitUntil(30_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun tap(label: String) {
        val matcher = hasText(label) and hasClickAction()
        await(matcher)
        ui.onNode(matcher).performScrollTo().performClick()
    }

    @Test fun isolatedTestGuestAndStudentRegistrationGate() {
        assumeTrue(BuildConfig.CALMA_MODE == "test")
        await(hasText("Mulai"))
        ui.onNodeWithText("Online · calma-test", substring = true).assertExists()
        tap("Bantuan segera")
        await(hasText("Kamu tidak harus menghadapinya sendiri."))
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        tap("Mulai")
        tap("Lewati")
        await(hasTestTag("email"))
        ui.onNodeWithText("Lupa kata sandi?").assertDoesNotExist()
        tap("Buat akun mahasiswa")
        await(hasTestTag("name"))
        ui.onNodeWithTag("name").performTextInput("Synthetic")
        ui.onNodeWithTag("email").performTextReplacement("invalid")
        ui.onNodeWithTag("password").performTextReplacement(UUID.randomUUID().toString())
        ui.onNodeWithTag("submit").performScrollTo().performClick()
        await(hasText("Periksa format email."))
        ui.onNodeWithTag("email").performTextReplacement("synthetic@example.test")
        ui.onNodeWithTag("password").performTextReplacement(UUID.randomUUID().toString())
        ui.onNodeWithTag("submit").performScrollTo().performClick()
        await(hasText("Kendalikan datamu"))
        ui.onNodeWithText("Setuju & lanjut").assertIsNotEnabled()
        tap("Saya memahami informasi privasi")
        ui.onNodeWithText("Setuju & lanjut").assertIsNotEnabled()
        tap("Batal dan keluar")
        await(hasTestTag("email"))
        ui.onNodeWithTag("page").assertDoesNotExist()
    }
}
