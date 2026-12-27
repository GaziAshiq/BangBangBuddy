package io.github.gaziashiq.buddy.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Feedback
import io.github.gaziashiq.buddy.data.Feedback.Kind

/** Opens the feedback page. It is told what the player was looking at, or null for the app as a whole. */
val LocalFeedback = staticCompositionLocalOf<(about: String?) -> Unit> { {} }

/** A quiet way to report something wrong with what is on screen. */
@Composable
fun ReportMistake(about: String, modifier: Modifier = Modifier) {
    val open = LocalFeedback.current
    Text(
        tr("Something wrong? Tell us", "ভুল দেখেছ? জানাও"), style = Type.Small, color = Palette.Haze,
        modifier = modifier.clip(PortraitShape).clickable(role = Role.Button) { open(about) }.heightIn(min = 48.dp).padding(vertical = 14.dp),
    )
}

/** Writes a message and hands it to the player's email app, GitHub or the clipboard. */
@Composable
fun FeedbackScreen(about: String?, version: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var kind by rememberSaveable { mutableStateOf(if (about == null) Kind.IDEA else Kind.MISTAKE) }
    var message by rememberSaveable { mutableStateOf("") }
    var withPhone by rememberSaveable { mutableStateOf(true) }
    val phone = "BangBangBuddy $version, Android ${Build.VERSION.RELEASE}, ${Build.MODEL}, ${LocalLanguage.current.name.lowercase()}"
    val feedback = Feedback(kind, message, about, phone.takeIf { withPhone })
    val ready = message.isNotBlank()
    val copied = tr("Copied", "Copy হয়েছে")
    val paste = tr("Too long for a link, so it was copied. Paste it on GitHub.", "লেখাটা link-এর জন্য বড়, তাই copy করে দিয়েছি। GitHub-এ paste করো।")

    Column(Modifier.fillMaxSize().background(Palette.Night).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { AppIcon(R.drawable.ic_back, tr("Back", "ফিরে যাও")) }
            Text(
                tr("Tell us what you think", "মতামত দাও"), style = sectionStyle, color = Palette.Moonlight,
                modifier = Modifier.padding(start = 8.dp).semantics { heading() },
            )
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kind.entries.forEach { KindTile(it, it == kind, Modifier.weight(1f)) { kind = it } }
            }
            about?.let { Text(tr("About: $it", "যা নিয়ে: $it"), style = Type.Text, color = Palette.Moonlight, modifier = Modifier.padding(top = 16.dp)) }
            val hint = kind.hint
            BasicTextField(
                value = message,
                onValueChange = { message = it },
                textStyle = Type.Text.copy(color = Palette.Moonlight),
                cursorBrush = SolidColor(Palette.Sunrise),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).semantics { contentDescription = hint },
                decorationBox = { field ->
                    Box(Modifier.fillMaxWidth().clip(PortraitShape).background(Palette.Raised).heightIn(min = 160.dp).padding(16.dp)) {
                        if (message.isEmpty()) Text(hint, style = Type.Text, color = Palette.Haze)
                        field()
                    }
                },
            )
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp).toggleable(withPhone, role = Role.Checkbox) { withPhone = it }.heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(26.dp).background(if (withPhone) Palette.Up else Palette.Line, CircleShape), contentAlignment = Alignment.Center) {
                    if (withPhone) AppIcon(R.drawable.ic_check, null, Palette.Night, 18.dp)
                }
                Column {
                    Text(tr("Add this to help find the problem", "সমস্যা খুঁজতে এটাও জুড়ে দাও"), style = Type.Label, color = Palette.Moonlight)
                    Text(phone, style = Type.Small, color = Palette.Haze)
                }
            }
            Button(
                { openLink(context, feedback.email(EMAIL), EMAIL) }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = ready, shape = PortraitShape,
            ) { Text(tr("Send by email", "Email-এ পাঠাও"), style = Type.Label) }
            Text(
                tr(
                    "Your email app opens with this text. Nothing is sent until you press Send there. $DEVELOPER will see your email address.",
                    "তোমার email app-এ লেখাটা বসানো থাকবে। ওখানে Send চাপলে তবেই যাবে। $DEVELOPER তোমার email ঠিকানা দেখতে পাবে।",
                ),
                style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
            Way(tr("Post on GitHub", "GitHub-এ লেখো"), tr("Needs an account. Everyone can read it.", "Account লাগবে। লেখাটা সবাই দেখতে পাবে।"), ready) {
                val issue = feedback.issue()
                if (issue == null) {
                    copy(context, feedback.text)
                    Toast.makeText(context, paste, Toast.LENGTH_LONG).show()
                }
                openLink(context, issue ?: feedback.emptyIssue())
            }
            Way(tr("Copy the text", "লেখাটা copy করো"), tr("To send it on Instagram or anywhere else.", "Instagram বা অন্য কোথাও পাঠাতে চাইলে।"), ready) {
                copy(context, feedback.text)
                // Newer Androids say so themselves.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private val Kind.hint
    @Composable get() = when (this) {
        Kind.PROBLEM -> tr("What went wrong? Which page were you on, and what did you tap?", "কী সমস্যা হলো? কোন পাতায় ছিলে, আর কী চাপার পর হলো?")
        Kind.IDEA -> tr("What would you like the app to do?", "App-এ কী থাকলে তোমার ভালো লাগত?")
        Kind.MISTAKE -> tr("What is wrong, and what should it say?", "কোনটা ভুল, আর ঠিকটা কী হবে?")
    }

@Composable
private fun KindTile(kind: Kind, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) = Box(
    modifier.clip(PortraitShape).background(if (selected) Palette.Sunrise else Palette.Raised)
        .selectable(selected, role = Role.RadioButton, onClick = onSelect).heightIn(min = 52.dp).padding(horizontal = 6.dp),
    contentAlignment = Alignment.Center,
) {
    Text(
        when (kind) {
            Kind.PROBLEM -> tr("Problem", "সমস্যা")
            Kind.IDEA -> tr("New idea", "নতুন আইডিয়া")
            Kind.MISTAKE -> tr("Wrong info", "ভুল তথ্য")
        },
        style = Type.Label, color = if (selected) Palette.Night else Palette.Moonlight,
    )
}

@Composable
private fun Way(name: String, about: String, enabled: Boolean, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(PortraitShape).clickable(enabled, role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = 8.dp),
) {
    Text(name, style = Type.Label, color = if (enabled) Palette.Sunrise else Palette.Haze)
    Text(about, style = Type.Small, color = Palette.Haze)
}

private fun copy(context: Context, text: String) =
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("BangBangBuddy", text))
