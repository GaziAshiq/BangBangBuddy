package io.github.gaziashiq.buddy.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
private fun whatIsSent() = tr(
    "Once a day the app can send its version, your Android version, language and country, and which pages you opened. " +
        "Never your name, your heroes or what you search for.",
    "দিনে একবার app-এর version, তোমার Android version, ভাষা, দেশ আর কোন কোন পাতা খুলেছ, এটুকু পাঠাতে পারে। " +
        "তোমার নাম, তোমার hero বা কী search করো, এসব কখনো না।",
)

/** Asked once, above the tabs. Both answers are equally easy, and nothing is sent before one is given. */
@Composable
fun UsageQuestion(onAnswer: (Boolean) -> Unit) = Column(
    Modifier.fillMaxWidth().background(Palette.Raised).padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    Text(
        tr("Help count who uses the app?", "কতজন app চালায়, গুনতে সাহায্য করবে?"),
        style = Type.Label, color = Palette.Moonlight, modifier = Modifier.semantics { heading() },
    )
    Text(whatIsSent(), style = Type.Small, color = Palette.Haze)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val button = Modifier.weight(1f).heightIn(min = 48.dp)
        OutlinedButton({ onAnswer(false) }, button, shape = PortraitShape) { Text(tr("No thanks", "না, থাক"), style = Type.Label, color = Palette.Moonlight) }
        OutlinedButton({ onAnswer(true) }, button, shape = PortraitShape) { Text(tr("Yes, count me", "হ্যাঁ, গোনো"), style = Type.Label, color = Palette.Moonlight) }
    }
}

/** The same choice, to change at any time. */
@Composable
fun UsageSwitch(on: Boolean, onChange: (Boolean) -> Unit) = Column {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("Count me anonymously", "নাম ছাড়া আমাকে গোনো"), style = Type.Text, color = Palette.Moonlight, modifier = Modifier.weight(1f))
        Switch(
            on, onCheckedChange = null,
            colors = SwitchDefaults.colors(uncheckedThumbColor = Palette.Haze, uncheckedBorderColor = Palette.Haze),
        )
    }
    Text(whatIsSent(), style = Type.Small, color = Palette.Haze)
}
