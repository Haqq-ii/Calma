package com.fantasticefive.calma

import android.graphics.Bitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.fantasticefive.calma.showcase.ShowcaseActivity
import org.junit.Rule
import org.junit.Test
import java.io.File

// Capture only on the dedicated synthetic AVD with an explicit runner argument.
private fun ComposeTestRule.record(name: String, root: SemanticsMatcher = isRoot()) {
    val target = InstrumentationRegistry.getInstrumentation().targetContext
    check(BuildConfig.CALMA_MODE == "demo" && target.applicationContext is DemoApplication)
    waitForIdle()
    onNode(root).assertExists()
    if (InstrumentationRegistry.getArguments().getString("captureDemo") != "yes") return
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    // The emulator compositor can trail Compose semantics by a transition.
    // Wait for two identical app frames, allowing for a clock change.
    fun frame(): Bitmap {
        android.os.SystemClock.sleep(450)
        check(automation.rootInActiveWindow?.packageName == target.packageName)
        return checkNotNull(automation.takeScreenshot())
    }
    android.os.SystemClock.sleep(800)
    var previous = frame()
    var stable = false
    for (attempt in 1..10) {
        val next = frame()
        // The gallery deliberately contains an indeterminate progress indicator.
        stable = if (name == "system") {
            fun header(image: Bitmap) = Bitmap.createBitmap(image, 0, 0, image.width, image.height / 4)
            header(next).sameAs(header(previous))
        } else next.sameAs(previous)
        previous.recycle()
        previous = next
        if (stable) break
    }
    check(stable) { "Unstable demo frame: $name" }
    check(automation.rootInActiveWindow?.packageName == target.packageName)
    val bitmap = previous
    File(target.cacheDir, "qa-$name.png").outputStream().use {
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
    }
    bitmap.recycle()
}

@DemoSuite
class VisualEvidenceTest {
    @get:Rule(order = 0) val guest = DemoSessionRule()
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    private fun await(m: SemanticsMatcher) {
        ui.waitUntil(20_000) { ui.onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }

    private fun tap(label: String) {
        val node = hasText(label) and hasClickAction()
        await(node)
        ui.onNode(node).performScrollTo().performClick()
    }

    @Test fun foundationScreens() {
        await(hasText("Mulai"))
        ui.record("splash")
        tap("Mulai")
        await(hasText("Lewati"))
        ui.record("welcome")
        tap("Lewati")
        await(hasTestTag("email"))
        ui.record("login")
        for ((role, title, file) in listOf(
            Triple("mahasiswa", "Home", "home"),
            Triple("psikolog", "Dashboard", "psych"),
            Triple("admin", "Ringkasan operasional", "admin"),
        )) {
            ui.onNodeWithTag("email").performTextReplacement("$role@example.test")
            ui.onNodeWithTag("password").performTextReplacement(ui.activity.getString(R.string.app_name) + "Demo3!")
            ui.onNodeWithTag("submit").performScrollTo().performClick()
            if (role == "mahasiswa") {
                tap("Saya memahami informasi privasi")
                tap("Saya setuju membuat akun")
                tap("Setuju & lanjut")
            }
            await(hasTestTag("page") and hasText(title))
            ui.record(file)
            if (role == "mahasiswa") {
                val tab = hasText("Explore") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                ui.onNode(tab).performClick()
                await(tab and isSelected())
                ui.record("navbar")
            }
            ui.onNodeWithContentDescription("Profil").performClick()
            tap("Keluar")
            await(hasText("Ya, keluar"))
            ui.onNodeWithText("Ya, keluar").performClick()
            await(hasTestTag("email"))
        }
    }
}

@DemoSuite
class ShowcaseEvidenceTest {
    @get:Rule val ui = createAndroidComposeRule<ShowcaseActivity>()

    @Test fun demoComponents() {
        ui.record("showcase")
        ui.onNodeWithText("Galeri komponen").performScrollTo().performClick()
        ui.record("system")
        ui.onNodeWithText("Kurangi animasi").performScrollTo().performClick().assertIsOn()
        ui.onNodeWithText("Buka dialog").performScrollTo().performClick()
        ui.record("dialog", isDialog())
        ui.onNodeWithText("Batal").performClick()
    }
}
