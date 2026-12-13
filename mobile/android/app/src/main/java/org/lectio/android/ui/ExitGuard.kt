package org.lectio.android.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lectio.android.AppGraph
import org.lectio.android.audio.RecorderController

/** Why the Back button stopped before closing Lectio. */
private sealed interface CloseQuestion {
    /** A lecture is recording: it would carry on in the background. */
    data class Recording(val title: String) : CloseQuestion
    /** A note was being written in this lecture and hasn't been added. */
    data class Draft(val title: String) : CloseQuestion
    /** Nothing would be lost; asked because the setting is on. */
    data object Plain : CloseQuestion
}

/**
 * The Back button on the lecture list (or anywhere on a tablet, where the list
 * is always showing) would close Lectio. Before it does, this asks: always
 * when a recording is running or a note hasn't been added, and otherwise only
 * while "Ask before closing" is on in Settings.
 */
@Composable
fun ExitGuard(graph: AppGraph, enabled: Boolean, askBeforeClosing: Boolean) {
    val activity = LocalActivity.current
    val recorder by graph.recorder.state.collectAsStateWithLifecycle()
    val drafts by graph.drafts.sessions.collectAsStateWithLifecycle()
    val recording = recorder.phase != RecorderController.Phase.IDLE
    var question by remember { mutableStateOf<CloseQuestion?>(null) }

    fun titleOf(sessionId: String?): String? =
        sessionId?.let { id -> runCatching { graph.library.session(id).info.title }.getOrNull() }

    BackHandler(enabled = enabled && (askBeforeClosing || recording || drafts.isNotEmpty())) {
        // Read the live state: a recording or a note may have started since
        // the last recomposition (P-077).
        val recorderNow = graph.recorder.state.value
        val recordingNow = recorderNow.phase != RecorderController.Phase.IDLE
        val draftTitle = graph.drafts.sessions.value.firstNotNullOfOrNull { titleOf(it) }
        question = when {
            recordingNow -> CloseQuestion.Recording(titleOf(recorderNow.sessionId) ?: "This lecture")
            draftTitle != null -> CloseQuestion.Draft(draftTitle)
            askBeforeClosing -> CloseQuestion.Plain
            else -> null
        }
        if (question == null) activity?.finish()
    }

    val asked = question ?: return
    val stay: () -> Unit = { question = null }
    val close: () -> Unit = {
        question = null
        activity?.finish()
    }
    when (asked) {
        is CloseQuestion.Recording -> AlertDialog(
            onDismissRequest = stay,
            title = { Text("Lectio is still recording") },
            text = {
                Text(
                    "“${asked.title}” keeps recording after Lectio closes, with a notification to stop it. " +
                        "Stop now to save the recording before you close.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.recorder.stop()
                        close()
                    },
                    modifier = Modifier.testTag("exit.stopAndClose"),
                ) { Text("Stop and close") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = stay, modifier = Modifier.testTag("exit.stay")) { Text("Stay") }
                    TextButton(onClick = close, modifier = Modifier.testTag("exit.keepRecording")) { Text("Keep recording") }
                }
            },
            modifier = Modifier.testTag("exit.dialog"),
        )
        is CloseQuestion.Draft -> AlertDialog(
            onDismissRequest = stay,
            title = { Text("Close Lectio?") },
            text = { Text("The note you were writing in “${asked.title}” hasn't been added yet. It will be lost if Lectio closes.") },
            confirmButton = { TextButton(onClick = close, modifier = Modifier.testTag("exit.close")) { Text("Close anyway") } },
            dismissButton = { TextButton(onClick = stay, modifier = Modifier.testTag("exit.stay")) { Text("Stay") } },
            modifier = Modifier.testTag("exit.dialog"),
        )
        CloseQuestion.Plain -> AlertDialog(
            onDismissRequest = stay,
            title = { Text("Close Lectio?") },
            text = { Text("You can turn this question off in Settings.") },
            confirmButton = { TextButton(onClick = close, modifier = Modifier.testTag("exit.close")) { Text("Close") } },
            dismissButton = { TextButton(onClick = stay, modifier = Modifier.testTag("exit.stay")) { Text("Stay") } },
            modifier = Modifier.testTag("exit.dialog"),
        )
    }
}
