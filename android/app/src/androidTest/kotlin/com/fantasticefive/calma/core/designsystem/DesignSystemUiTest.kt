package com.fantasticefive.calma.core.designsystem

import com.fantasticefive.calma.DemoSuite
import com.fantasticefive.calma.DemoSessionRule
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.MainActivity
import com.fantasticefive.calma.showcase.ShowcaseActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@DemoSuite
class DesignSystemUiTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun compactNavbarScalesAndAnnouncesSelectionWithReducedMotion() {
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                CalmaTheme(reducedMotion = true) {
                    check(LocalReducedMotion.current)
                    var selected by remember { mutableStateOf(CapsuleItem.Home) }
                    CalmaCapsule(CalmaRole.Student, selected, { selected = it }, Modifier.width(280.dp))
                }
            }
        }
        val tabs = SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.Role,
            androidx.compose.ui.semantics.Role.Tab,
        )
        ui.onAllNodes(tabs).assertCountEquals(4)
        for (label in listOf("Home", "Mind", "Explore", "Space")) {
            ui.onNode(tabs and hasText(label)).assertIsDisplayed().assertHasClickAction()
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
                .performClick().assertIsSelected()
            ui.onAllNodes(tabs and isSelected()).assertCountEquals(1)
        }
    }

    @Test
    fun inputSelectionAndLoadingStates() {
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                var selected by remember { mutableStateOf(false) }
                var query by remember { mutableStateOf("") }
                Column {
                    CalmaSearchField(query, { query = it }, {})
                    CalmaCheckbox("Ingat", selected, { selected = it })
                    CalmaRadioButton("Harian", selected, { selected = true })
                    CalmaChip("Pilihan", selected, { selected = !selected })
                    CalmaButton("Simpan", {}, loading = true)
                    CalmaButton("Berikutnya", {}, enabled = false)
                }
            }
        }
        ui.onNode(hasSetTextAction()).performTextInput("Demo")
        ui.onNodeWithContentDescription("Hapus pencarian").performClick()
        ui.onNodeWithText("Demo").assertDoesNotExist()
        ui.onNodeWithText("Ingat").performClick().assertIsOn()
        ui.onNodeWithText("Harian").assertIsSelected()
        ui.onNodeWithText("Pilihan").performClick()
        ui.onNodeWithText("Ingat").assertIsOff()
        ui.onNodeWithText("Simpan").assertIsNotEnabled()
        ui.onNodeWithText("Berikutnya").assertIsNotEnabled()
    }

    @Test
    fun passwordSliderAndRetryExposeActions() {
        ui.setContent {
            CalmaTheme {
                var value by remember { mutableIntStateOf(2) }
                var failed by remember { mutableStateOf(true) }
                Column {
                    CalmaPasswordField("demo", {})
                    CalmaSlider("Energi", value, { value = it })
                    if (failed) ErrorState("Data belum tersedia", { failed = false })
                }
            }
        }
        ui.onNodeWithText("Lihat").performClick()
        ui.onNodeWithText("Tutup").performClick()
        ui.onNodeWithText("Lihat").assertIsDisplayed()
        ui.onNodeWithContentDescription("Energi")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(4f) }
        ui.onNodeWithText("Energi · 4 / 5").assertIsDisplayed()
        ui.onNodeWithText("Coba lagi").performClick()
        ui.onNodeWithText("Data belum tersedia").assertDoesNotExist()
    }

    @Test
    fun moodFacesDifferWithoutBodyColors() {
        ui.setContent {
            CalmaTheme(reducedMotion = true) {
                Row(Modifier.background(Ocean.surface)) {
                    Mood.entries.forEach { MoodIcon(it, Modifier.testTag(it.name)) }
                }
            }
        }
        // Keep only dark facial strokes. Ignore the five body colors, background and labels.
        val masks = Mood.entries.associateWith { mood ->
            val pixels = ui.onNodeWithTag(mood.name).captureToImage().toPixelMap()
            buildSet {
                for (y in 0 until pixels.height) {
                    for (x in 0 until pixels.width) {
                        val c = pixels[x, y]
                        if (c.alpha > .8f && maxOf(c.red, c.green, c.blue) < .50f) {
                            add(y * pixels.width + x)
                        }
                    }
                }
            }
        }
        for ((mood, mask) in masks) {
            assertTrue("Missing facial strokes for $mood", mask.isNotEmpty())
            for ((other, second) in masks) {
                if (mood.level >= other.level) continue
                val overlap = mask.intersect(second).size
                val union = mask.size + second.size - overlap
                assertTrue("$mood and $other have nearly identical faces", overlap < union * .9f)
            }
        }
    }

    @Test
    fun allMoodLabelsSelectTheirOwnOption() {
        ui.setContent {
            CalmaTheme {
                var selected by remember { mutableStateOf<Mood?>(null) }
                MoodSelector(selected, { selected = it })
            }
        }
        val labels = listOf("Sangat berat", "Kurang baik", "Biasa saja", "Baik", "Sangat baik")
        for (label in labels) {
            ui.onNodeWithText(label).assertIsDisplayed().performClick().assertIsSelected()
            ui.onAllNodes(isSelected()).assertCountEquals(1)
        }
    }

    @Test
    fun moodReflowsAtLargeFontAndSupportsSelection() {
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                CalmaTheme {
                    var selected by remember { mutableStateOf<Mood?>(null) }
                    MoodSelector(selected, { selected = it }, Modifier.width(300.dp))
                }
            }
        }
        ui.onNodeWithText("Sangat baik").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp).performClick().assertIsSelected()
        ui.onNodeWithText("Baik").performClick().assertIsSelected()
        ui.onNodeWithText("Sangat baik").assertIsNotSelected()
    }

    @Test
    fun chartExplainsGapsAndEmptyData() {
        ui.setContent {
            CalmaTheme {
                Column {
                    MoodChart("Tren", listOf(MoodDay("Sen", Mood.Low), MoodDay("Sel", null)))
                    MoodChart("Bulan lalu", emptyList())
                }
            }
        }
        ui.onNodeWithContentDescription("Sen · 2. Sel · Tidak ada catatan").assertExists()
        ui.onNodeWithText("Belum ada catatan").assertExists()
    }
}

@DemoSuite
class ShowcaseUiTest {
    @get:Rule val ui = createAndroidComposeRule<ShowcaseActivity>()

    private fun selectTab(label: String) {
        val tab = hasText(label) and SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.Role,
            androidx.compose.ui.semantics.Role.Tab,
        )
        ui.onNode(tab).performClick().assertIsSelected()
    }

    @Test
    fun rolePickerAndCapsules() {
        selectTab("Mind")
        selectTab("Explore")
        selectTab("Space")
        ui.onNodeWithContentDescription("Profil").performClick()
        ui.onNodeWithText("Psikolog").performClick()
        ui.waitForIdle()
        selectTab("Pasien")
        ui.onNodeWithContentDescription("Profil").performClick()
        ui.onNodeWithText("Administrator").performClick()
        ui.onNodeWithText("Ringkasan operasional").assertIsDisplayed()
        selectTab("Kelola")
    }

    @Test
    fun galleryShowsDialogAndSheet() {
        ui.onNodeWithText("Galeri komponen").performScrollTo().performClick()
        ui.onNodeWithText("Kurangi animasi").performClick().assertIsOn()
        ui.onNodeWithText("Buka dialog").performScrollTo().performClick()
        ui.onNodeWithText("Batal").performClick()
        ui.onNodeWithText("Lanjutkan?").assertDoesNotExist()
        ui.onNodeWithText("Buka panel").performScrollTo().performClick()
        ui.onNodeWithText("Panel informasi").assertIsDisplayed()
    }
}

@DemoSuite
class BaselineRegressionTest {
    @get:Rule(order = 0) val guest = DemoSessionRule()
    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    @Test
    fun infoToggleStillWorks() {
        ui.waitUntil(20_000) { ui.onAllNodesWithText("Mulai").fetchSemanticsNodes().size == 1 }
        ui.onNodeWithText("Tentang Calma").performScrollTo().performClick()
        ui.onNodeWithText("Calma").assertIsDisplayed()
        ui.onNodeWithText("Info aplikasi").performClick()
        ui.onNodeWithText("Versi ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        ui.onNodeWithText("Tutup info").performClick()
        ui.onNodeWithText("Versi ${BuildConfig.VERSION_NAME}").assertDoesNotExist()
    }
}
