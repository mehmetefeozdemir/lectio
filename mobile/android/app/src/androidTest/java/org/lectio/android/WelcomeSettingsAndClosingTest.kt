package org.lectio.android

import android.Manifest
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the Testers Community report asked for (ADR-042): the welcome tour on
 * the first launch, Settings with share, rate, help and feedback, and the
 * question before the Back button closes Lectio (plainly, over a recording,
 * and over a note that hasn't been added). Saves a screenshot of each.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class WelcomeSettingsAndClosingTest {
    @get:Rule val compose = createEmptyComposeRule()

    @get:Rule val permissions: GrantPermissionRule = GrantPermissionRule.grant(
        *listOfNotNull(Manifest.permission.RECORD_AUDIO, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null).toTypedArray(),
    )

    @Test
    fun tourSettingsHelpAndTheQuestionsBeforeClosing() {
        val app = ApplicationProvider.getApplicationContext<LectioApplication>()
        app.startForTests()
        val graph = app.graph!!
        graph.preferences.hasSeenWelcome = false
        graph.preferences.askBeforeClosing = true
        val cells = graph.library.addSession(graph.library.addCourse("Biology"), "Cells")

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            // Wait for the screen to settle after each Back, as a person would.
            fun back() {
                compose.waitForIdle()
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                compose.waitForIdle()
            }
            fun settle(name: String) {
                compose.waitForIdle()
                Thread.sleep(SETTLE_MS)
                screenshot(name)
            }

            // The tour: four pages, then the lecture list.
            compose.waitUntilExactlyOneExists(hasTestTag("welcome.next"), WAIT_MS)
            settle("update-01-welcome-1")
            for (page in 2..4) {
                compose.onNodeWithTag("welcome.next").performClick()
                settle("update-01-welcome-$page")
            }
            compose.onNodeWithText("Get started").performClick()
            compose.waitUntilAtLeastOneExists(hasText("Cells"), WAIT_MS)
            assertTrue(graph.preferences.hasSeenWelcome)

            // Settings and Help.
            compose.onNodeWithTag("home.settings").performClick()
            compose.waitUntilExactlyOneExists(hasTestTag("settings.share"), WAIT_MS)
            settle("update-02-settings")
            compose.onNodeWithTag("settings.help").performClick()
            compose.waitUntilExactlyOneExists(hasTestTag("help.list"), WAIT_MS)
            settle("update-03-help")
            back()
            compose.waitUntilExactlyOneExists(hasTestTag("settings.share"), WAIT_MS)
            back()
            compose.waitUntilAtLeastOneExists(hasText("Cells"), WAIT_MS)

            // Back on the list asks first, and Stay keeps Lectio open.
            back()
            compose.waitUntilExactlyOneExists(hasTestTag("exit.dialog"), WAIT_MS)
            settle("update-04-close-question")
            compose.onNodeWithTag("exit.stay").performClick()
            compose.waitUntilDoesNotExist(hasTestTag("exit.dialog"), WAIT_MS)

            // While recording, it says so and offers to stop first.
            var started = false
            scenario.onActivity { started = graph.recorder.start(cells) }
            assertTrue("the test recording didn't start", started)
            compose.waitForIdle()
            back()
            compose.waitUntilExactlyOneExists(hasTestTag("exit.keepRecording"), WAIT_MS)
            settle("update-05-still-recording")
            compose.onNodeWithTag("exit.stay").performClick()
            compose.waitUntilDoesNotExist(hasTestTag("exit.dialog"), WAIT_MS)
            scenario.onActivity { graph.recorder.stop() }
            compose.waitForIdle()

            // A note that hasn't been added: asked even with the setting off.
            compose.onNodeWithTag("home.settings").performClick()
            compose.onNodeWithTag("settings.askBeforeClosing").performClick()
            assertEquals(false, graph.preferences.askBeforeClosing)
            back()
            compose.onNodeWithText("Cells").performClick()
            compose.waitUntilExactlyOneExists(hasTestTag("composer.text"), WAIT_MS)
            compose.onNodeWithTag("composer.text").performTextInput("Mitochondria")
            compose.waitForIdle()
            back()
            // On a phone the first Back returns to the list; on a tablet the list is already showing.
            if (compose.onAllNodes(hasTestTag("exit.dialog")).fetchSemanticsNodes().isEmpty()) back()
            compose.waitUntilExactlyOneExists(hasTestTag("exit.dialog"), WAIT_MS)
            settle("update-06-unsaved-note")
            compose.onNodeWithTag("exit.close").performClick()
            val deadline = SystemClock.elapsedRealtime() + WAIT_MS
            while (scenario.state != Lifecycle.State.DESTROYED && SystemClock.elapsedRealtime() < deadline) Thread.sleep(100)
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
    }

    private companion object {
        const val WAIT_MS = 15_000L
        const val SETTLE_MS = 600L
    }
}
