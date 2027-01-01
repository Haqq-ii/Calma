package com.fantasticefive.calma.feature.student

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import com.fantasticefive.calma.*
import org.junit.Rule
import org.junit.Test
import java.io.File

@DemoSuite
class StudentJournalFlowTest {
    @get:Rule(order = 0) val session = DemoSessionRule(signedIn = true)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    private fun click(label: String) = ui.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
    private fun capture(name: String) {
        val inst = InstrumentationRegistry.getInstrumentation()
        check(inst.targetContext.applicationContext is DemoApplication)
        ui.waitForIdle()
        check(inst.uiAutomation.rootInActiveWindow?.packageName == inst.targetContext.packageName)
        val shot = checkNotNull(inst.uiAutomation.takeScreenshot())
        File(inst.targetContext.getExternalFilesDir(null), "student-demo-$name.png").outputStream().use {
            check(shot.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        shot.recycle()
    }

    @Test fun populatedProgressAndDemoPreferences() {
        click("Mulai check-in ›")
        ui.onAllNodes(isSelectable())[2].performScrollTo().performClick()
        click("Lanjut")
        ui.onNode(hasSetTextAction()).performTextInput("480")
        click("Lanjut")
        click("Simpan check-in")
        ui.onNodeWithText("Check-in hari ini tersimpan").assertExists()
        click("Kembali")
        click("Perkembanganmu ›")
        ui.onNodeWithText("1 dari 7 hari tercatat").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription("8 jam 0 menit", substring = true).assertExists()
        click("30 hari")
        ui.onNodeWithText("1 dari 30 hari tercatat").performScrollTo().assertIsDisplayed()
        capture("progress-30")
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        val profile = InstrumentationRegistry.getInstrumentation().targetContext.getString(com.fantasticefive.calma.R.string.ds_profile)
        ui.onNodeWithContentDescription(profile).performScrollTo().performClick()
        click("Pengaturan demo")
        click("Pengingat harian")
        ui.onNodeWithText("Waktu lokal · 08.00").performScrollTo().assertIsDisplayed()
        click("Personalisasi Home")
        click("Simpan preferensi demo")
        click("Pengaturan demo")
        ui.onNodeWithText("Pengingat harian").assertIsOn()
        ui.onNodeWithText("Personalisasi Home").assertIsOff()
        click("Batalkan")
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("Bagaimana perasaanmu hari ini?").performScrollTo().assertIsDisplayed()
    }

    @Test fun progressPeriodAndHistory() {
        click("Perkembanganmu ›")
        ui.onNodeWithText("0 dari 7 hari tercatat").performScrollTo().assertIsDisplayed()
        click("30 hari")
        ui.onNodeWithText("0 dari 30 hari tercatat").performScrollTo().assertIsDisplayed()
        capture("progress-empty")
        click("Lihat 7 hari")
        click("Riwayat check-in")
        ui.onNodeWithText("Belum ada check-in.").assertExists()
    }

    @Test fun editDemoProfileAndInspectPrivacy() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ui.onNodeWithContentDescription(context.getString(com.fantasticefive.calma.R.string.ds_profile)).performClick()
        click("Edit profil")
        ui.onNode(hasSetTextAction()).performTextInput("Bima")
        click("Simpan nama demo")
        ui.onNodeWithText("Bima").performScrollTo().assertIsDisplayed()
        capture("profile")
        click("Privasi & izin")
        ui.onNodeWithText("Daftar persetujuan aktif belum tersedia.").performScrollTo().assertIsDisplayed()
        capture("privacy")
    }

    @Test fun saveDailyEntryAndReadPersonalDiary() {
        click("Mulai check-in ›")
        ui.onAllNodes(isSelectable())[2].performScrollTo().performClick()
        capture("mood")
        click("Lanjut")
        click("Lanjut")
        click("Simpan check-in")
        ui.onNodeWithText("Check-in hari ini tersimpan").assertExists()
        click("Lihat riwayat")
        capture("history")
        ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        ui.waitUntil(10000) { ui.onAllNodes(hasText("Lihat riwayat") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        click("Kembali")
        ui.waitUntil(10000) { ui.onAllNodes(hasTestTag("page") and hasText("Home")).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Check-in hari ini tersimpan").assertExists()
        click("Diary")
        click("Tulis diary")
        ui.onNode(hasSetTextAction() and hasText("Catatanmu")).performTextInput("Catatan sintetis")
        click("Simpan")
        ui.onNode(hasText("Catatan sintetis", substring = true) and hasClickAction()).performScrollTo().performClick()
        ui.onNodeWithText("Catatan sintetis").assertExists()
        capture("diary")
    }
}
