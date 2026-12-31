package com.fantasticefive.calma.navigation

import com.fantasticefive.calma.DemoSuite
import com.fantasticefive.calma.DemoSessionRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.fantasticefive.calma.MainActivity
import com.fantasticefive.calma.R
import org.junit.Rule
import org.junit.Test
import java.util.UUID

@DemoSuite
class AccessFlowTest {
    @org.junit.Before
    fun demoOnly() {
        org.junit.Assume.assumeTrue(com.fantasticefive.calma.BuildConfig.CALMA_MODE == "demo")
    }

    @get:Rule(order = 0) val guest = DemoSessionRule()
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    private fun await(matcher: SemanticsMatcher) {
        ui.waitUntil(20_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }

    private fun tap(text: String) {
        await(hasText(text) and hasClickAction())
        ui.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
    }

    private fun page(title: String) {
        val match = hasTestTag("page") and hasText(title)
        await(match)
        ui.onNode(match).assertIsDisplayed()
    }

    private fun tab(label: String) {
        val match = hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        await(match)
        ui.onNode(match).performClick()
        await(match and isSelected())
    }

    private fun credentials(address: String, password: String) {
        await(hasTestTag("email"))
        ui.onNodeWithTag("email").performTextReplacement(address)
        ui.onNodeWithTag("password").performTextReplacement(password)
        ui.onNodeWithTag("submit").performScrollTo().performClick()
    }

    private fun enter() {
        await(hasText("Mulai"))
        tap("Mulai")
        tap("Lewati")
    }

    private fun consent() {
        await(hasText("Kendalikan datamu"))
        ui.onNodeWithText("Setuju & lanjut").assertIsNotEnabled()
        tap("Saya memahami informasi privasi")
        ui.onNodeWithText("Setuju & lanjut").assertIsNotEnabled()
        tap("Saya setuju membuat akun")
        tap("Setuju & lanjut")
    }

    private fun logout() {
        ui.onNodeWithContentDescription("Profil").performClick()
        tap("Keluar")
        ui.onNodeWithText("Ya, keluar").performClick()
        await(hasTestTag("email"))
        ui.onNodeWithTag("page").assertDoesNotExist()
        ui.activityRule.scenario.recreate()
        await(hasTestTag("email"))
        ui.onNodeWithTag("page").assertDoesNotExist()
    }

    @Test fun threeRolesTabsAndLogout() {
        enter()
        val sample = ui.activity.getString(R.string.app_name) + "Demo3!"
        credentials("mahasiswa@example.test", sample)
        await(hasText("Kendalikan datamu") or hasTestTag("page"))
        if (ui.onAllNodesWithText("Kendalikan datamu").fetchSemanticsNodes().isNotEmpty()) consent()
        page("Home")
        tab("Mind")
        page("Mind")
        tap("Konsultasi langsung")
        page("Ajukan konsultasi")
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        page("Mind")
        tab("Explore")
        page("Explore")
        ui.onNodeWithText("Ruang Jeda", substring = true).assertExists()
        tab("Space")
        ui.activityRule.scenario.recreate()
        page("Space")
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        page("Home")
        logout()

        credentials("psikolog@example.test", sample)
        page("Dashboard")
        tab("Pasien")
        page("Pasien")
        tab("Jadwal")
        page("Jadwal")
        logout()

        credentials("admin@example.test", sample)
        page("Ringkasan operasional")
        tab("Pengguna")
        page("Pengguna")
        tab("Kelola")
        tap("Laporan komunitas")
        ui.onNodeWithText("Halaman tidak tersedia").assertIsDisplayed()
        ui.onNodeWithText("Mengerti").performClick()
        page("Kelola")
        logout()
    }

    @Test fun anonymousHelpAndAccountCreation() {
        await(hasText("Mulai"))
        tap("Bantuan segera")
        await(hasText("Kamu tidak harus menghadapinya sendiri."))
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        tap("Mulai")
        tap("Lanjut")
        tap("Lanjut")
        tap("Buat akun")
        ui.onNodeWithTag("name").performTextInput("Demo")
        val unique = UUID.randomUUID().toString()
        credentials("$unique@example.test", unique)
        consent()
        page("Home")
        logout()
    }

    @Test fun validationAndInvalidLoginStayOutsideShell() {
        enter()
        credentials("invalid", "invalid")
        await(hasText("Gunakan alamat simulasi dengan akhiran @example.test."))
        credentials("admin@example.test", UUID.randomUUID().toString())
        await(hasText("Email atau kata sandi demo belum cocok."))
        ui.onNodeWithTag("page").assertDoesNotExist()
    }
}

@DemoSuite
class RestoredSessionTest {
    @get:Rule(order = 0) val active = DemoSessionRule(signedIn = true)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    @Test fun restoredSessionSkipsGuestControlsAcrossRecreation() {
        val home = hasTestTag("page") and hasText("Home")
        fun assertSession() {
            ui.waitUntil(20_000) { ui.onAllNodes(home).fetchSemanticsNodes().size == 1 }
            ui.onNode(home).assertIsDisplayed()
            ui.onNodeWithText("Mulai").assertDoesNotExist()
            ui.onNodeWithText("Tentang Calma").assertDoesNotExist()
        }
        assertSession()
        ui.activityRule.scenario.recreate()
        assertSession()
    }
}
