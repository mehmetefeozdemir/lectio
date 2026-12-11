package org.lectio.android.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Where feedback goes: the address on the support page (web/support.html). */
private const val FEEDBACK_ADDRESS = "mehmetefecan@gmail.com"

/** Share, rate, help, feedback, the welcome tour and the question before closing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    askBeforeClosing: Boolean,
    onAskBeforeClosingChange: (Boolean) -> Unit,
    onShowTour: () -> Unit,
    onOpenHelp: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to lectures") }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            Section("Spread the word")
            Link(Icons.Filled.Share, "Share Lectio", "Send a link to friends and classmates", "settings.share") { shareApp(context) }
            Link(Icons.Filled.StarRate, "Rate Lectio", "Leave a rating on Google Play", "settings.rate") { rateApp(context) }
            HorizontalDivider()
            Section("Help")
            Link(Icons.AutoMirrored.Filled.HelpOutline, "Help and questions", "How recording, transcripts and sharing work", "settings.help", onOpenHelp)
            Link(Icons.Filled.Feedback, "Send feedback", "Report a problem or suggest an idea by email", "settings.feedback") { sendFeedback(context) }
            Link(Icons.Filled.Explore, "Show the welcome tour", null, "settings.tour", onShowTour)
            HorizontalDivider()
            Section("While using Lectio")
            ListItem(
                headlineContent = { Text("Ask before closing") },
                supportingContent = { Text("Ask before the Back button closes Lectio") },
                trailingContent = { Switch(checked = askBeforeClosing, onCheckedChange = null) },
                modifier = Modifier
                    .toggleable(value = askBeforeClosing, role = Role.Switch, onValueChange = onAskBeforeClosingChange)
                    .testTag("settings.askBeforeClosing"),
            )
            Text(
                "Lectio ${versionName(context)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun Link(icon: ImageVector, title: String, detail: String?, tag: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = if (detail != null) { { Text(detail) } } else null,
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag(tag),
    )
}

private val HELP = listOf(
    "How do notes link to the recording?" to
        "Start recording, then write. Each note is stamped with the moment you started typing it. " +
        "Tap a note's time to play the lecture from there.",
    "Does Lectio keep recording with the screen off?" to
        "Yes. A notification shows while it records, with a Stop button. A phone call pauses the recording, " +
        "and it carries on in the same file afterwards.",
    "How do I get a transcript?" to
        "Open a lecture's Transcript tab. The first time, Lectio downloads a speech model once. After that, " +
        "transcription runs on your device, without the internet.",
    "How do I add slides?" to
        "In the Slides tab, import the lecture's PDF. You can link notes to a page, draw with the pen or " +
        "highlighter, and add a slide to your notes.",
    "How do I share notes with classmates?" to
        "Open the lecture and tap the share button at the top. Choose PDF, Word or Markdown, with or without " +
        "the transcript, and send it with any app.",
    "How do I study from a lecture?" to
        "Label notes as Definition to get a quiz and flashcards in the Study tab. The outline and questions " +
        "are written by a small study model that runs on your device.",
    "Where are my notes kept?" to
        "Only on this device. Lectio has no account and sends nothing to the developer. " +
        "Export the lectures you want to keep somewhere else too.",
    "Something isn't working" to
        "Settings › Send feedback opens an email with your Lectio and Android versions filled in. " +
        "Say what you did and what happened.",
)

/** Short answers to the questions a new user asks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Help and questions", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Settings") }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize().testTag("help.list")) {
            items(HELP) { (question, answer) ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(question, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
                HorizontalDivider()
            }
        }
    }
}

private fun storeLink(context: Context) = "https://play.google.com/store/apps/details?id=${context.packageName}"

private fun versionName(context: Context): String = try {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    info.versionName.orEmpty()
} catch (e: PackageManager.NameNotFoundException) {
    ""
}

private fun shareApp(context: Context) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, "Lectio: Lecture Notes")
        .putExtra(
            Intent.EXTRA_TEXT,
            "I take my lecture notes with Lectio. It records the class and links every note to the moment it was written: ${storeLink(context)}",
        )
    open(context, Intent.createChooser(send, "Share Lectio"), "No app here can share a link.")
}

/** The Play Store app when it's there, the store's web page otherwise. */
private fun rateApp(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
    try {
        context.startActivity(market)
    } catch (e: ActivityNotFoundException) {
        open(context, Intent(Intent.ACTION_VIEW, Uri.parse(storeLink(context))), "No app here can open Google Play.")
    }
}

/** An email with the versions filled in, so a problem report says where it happened. */
private fun sendFeedback(context: Context) {
    val version = versionName(context)
    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_ADDRESS))
        .putExtra(Intent.EXTRA_SUBJECT, "Lectio feedback (Android $version)")
        .putExtra(Intent.EXTRA_TEXT, "\n\n---\nLectio $version, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}")
    open(context, mail, "No email app here. Write to $FEEDBACK_ADDRESS.")
}

private fun open(context: Context, intent: Intent, otherwise: String) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, otherwise, Toast.LENGTH_LONG).show()
    }
}
