package com.fantasticefive.calma.navigation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.fantasticefive.calma.*
import android.graphics.Bitmap
import java.io.File
import org.junit.Rule
import org.junit.Test

@DemoSuite
class StudentHomeTest {
    @get:Rule(order = 0) val session = DemoSessionRule(signedIn = true)
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    private fun page(title: String) {
        val match = hasTestTag("page") and hasText(title)
        ui.waitUntil(20_000) { ui.onAllNodes(match).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(match).performScrollTo().assertIsDisplayed()
    }

    @Test fun homeCheckInDiaryAndBack() {
        page("Home")
        ui.onNodeWithText(", Aruna.", substring = true).assertIsDisplayed()
        val inst = InstrumentationRegistry.getInstrumentation()
        if (InstrumentationRegistry.getArguments().getString("captureDemo") == "yes") {
            check(BuildConfig.CALMA_MODE == "demo" && inst.targetContext.applicationContext is DemoApplication)
            ui.waitForIdle()
            val automation = inst.uiAutomation
            check(automation.rootInActiveWindow?.packageName == inst.targetContext.packageName)
            val shot = checkNotNull(automation.takeScreenshot())
            File(inst.targetContext.cacheDir, "h1-1-home.png").outputStream().use {
                check(shot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            shot.recycle()
        }
        val help = ui.onNodeWithText("Butuh bantuan segera? ›")
        help.performScrollTo()
        ui.onNode(hasScrollAction() and hasAnyDescendant(hasTestTag("page"))).performTouchInput { swipeUp() }
        val last = help.fetchSemanticsNode().boundsInRoot
        val tab = ui.onNode(isSelected() and hasText("Home")).fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue("Bantuan harus di atas navbar", last.bottom <= tab.top)
        for ((action, title) in listOf("Mulai check-in ›" to "Daily Check-in", "Diary" to "Diary pribadi",
            "Care" to "Calma Care", "Skrining" to "Mind")) {
            ui.onNode(hasText(action) and hasClickAction()).performScrollTo().performClick()
            page(title)
            ui.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            page("Home")
        }
    }
}
