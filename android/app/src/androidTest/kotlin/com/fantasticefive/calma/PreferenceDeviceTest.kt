package com.fantasticefive.calma

import android.os.Process
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.fantasticefive.calma.core.preferences.*
import com.fantasticefive.calma.feature.auth.data.DemoSnapshot
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.auth.ui.AuthViewModel
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@DemoSuite
class PreferenceDeviceTest {
    @get:Rule val ui = createEmptyComposeRule()

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as DemoApplication

    @Test fun realFilesReopenAndCorruption() = runBlocking {
        val root = File(app.cacheDir, "qa-" + UUID.randomUUID())
        suspend fun open(mode: String, test: suspend (PreferencesRepository) -> Unit) {
            val job = SupervisorJob()
            try {
                test(openPreferences(root, mode, CoroutineScope(job + Dispatchers.IO)))
            } finally {
                job.cancelAndJoin()
            }
        }
        open("demo") {
            assertEquals(AppSettings(), it.settings.first())
            assertNull(it.setReducedMotion(true))
            assertNull(it.setOnboardingCompleted(true))
        }
        for (mode in listOf("test", "dev")) open(mode) {
            assertEquals(AppSettings(), it.settings.first())
        }
        open("demo") { assertEquals(AppSettings(true, true), it.settings.first()) }
        val damaged = File(root, "demo-app.preferences_pb")
        val invalid = byteArrayOf(10, 127, 1)
        damaged.writeBytes(invalid)
        open("demo") {
            assertEquals(StorageProblem.Corrupt, it.settings.first().problem)
            assertEquals(StorageProblem.Corrupt, it.setReducedMotion(false))
        }
        assertArrayEquals(invalid, damaged.readBytes())
    }

    // Two adb instrumentation invocations exercise a fresh process with the same QA-only files.
    @Test fun sessionAndPreferences() {
        val repo = PreferenceProvider.get(app)
        val stage = InstrumentationRegistry.getArguments().getString("restartStage")
        val marker = File(app.cacheDir, "qa-process-marker")
        val user = "mahasiswa@example.test"
        if (stage == "restore") {
            assertNotEquals(marker.readText().trim(), Process.myPid().toString())
        } else {
            app.write(DemoSnapshot(accepted = setOf(user), current = user, instance = UUID.randomUUID().toString()))
            runBlocking {
                assertNull(repo.setReducedMotion(true))
                assertNull(repo.setOnboardingCompleted(true))
            }
        }
        fun home() {
            ui.waitUntil(20_000) { ui.onAllNodes(hasText("Home") and hasTestTag("page")).fetchSemanticsNodes().size == 1 }
        }
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            home()
            lateinit var model: AuthViewModel
            activity.onActivity { model = ViewModelProvider(it)[AuthViewModel::class.java] }
            val session = model.session
            runBlocking {
                assertEquals(AppSettings(true, true), repo.settings.first())
                if (stage != "restore") assertNull(repo.completeTour(session.value as Session.Active, session))
                assertTrue(repo.tour(session).first().completed)
            }
            activity.recreate()
            home()
            ui.onNodeWithContentDescription("Profil").performClick()
            ui.onNodeWithText("Kurangi animasi").assertIsOn()
            if (stage == "seed") {
                marker.writeText(Process.myPid().toString())
                return
            }
            val previous = session.value
            ui.onNodeWithText("Keluar").performScrollTo().performClick()
            ui.onNodeWithText("Ya, keluar").performClick()
            ui.waitUntil(20_000) { session.value == Session.Guest && !model.ui.value.busy }
            runBlocking {
                assertFalse(repo.tour(kotlinx.coroutines.flow.MutableStateFlow(previous)).first().completed)
                assertEquals(AppSettings(true, true), repo.settings.first())
            }
        }
    }
}
