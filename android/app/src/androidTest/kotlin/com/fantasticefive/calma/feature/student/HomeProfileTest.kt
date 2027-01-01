package com.fantasticefive.calma.feature.student

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.fantasticefive.calma.DemoSuite
import com.fantasticefive.calma.feature.auth.data.*
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

@DemoSuite
class HomeProfileTest {
    @get:Rule val ui = createComposeRule()

    @Test fun switchingClearsPriorNameWhileLoadingAndAfterFailure() {
        val a = Session.Active("fixture-a", Role.Student, "one")
        val b = Session.Active("fixture-b", Role.Student, "two")
        val current = mutableStateOf(a)
        val second = CompletableDeferred<Profile>()
        ui.setContent {
            val session = current.value
            val name = homeDisplayName(session, demo = false) {
                when (session) {
                    a -> Profile(a.account, "student", "Ayu")
                    b -> second.await()
                    else -> throw AuthFailure(AuthIssue.Offline)
                }
            }
            Text(homeGreeting(LocalDateTime.of(2027, 1, 1, 9, 0), name))
        }
        ui.onNodeWithText("Selamat pagi, Ayu.").assertIsDisplayed()
        ui.runOnIdle { current.value = b }
        ui.onNodeWithText("Selamat pagi.").assertIsDisplayed()
        ui.onNodeWithText("Ayu", substring = true).assertDoesNotExist()
        second.complete(Profile(b.account, "student", "Bima"))
        ui.waitUntil(5000) { ui.onAllNodesWithText("Selamat pagi, Bima.").fetchSemanticsNodes().isNotEmpty() }
        ui.runOnIdle { current.value = a.copy(instance = "three") }
        ui.onNodeWithText("Selamat pagi.").assertIsDisplayed()
        ui.onNodeWithText("Bima", substring = true).assertDoesNotExist()
    }
}
