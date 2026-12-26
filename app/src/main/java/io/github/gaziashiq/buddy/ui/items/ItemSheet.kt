package io.github.gaziashiq.buddy.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.Item
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.skillText
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr

@Composable
fun RoundIcon(url: String, size: Dp, modifier: Modifier = Modifier) = AsyncImage(
    model = url,
    contentDescription = null,
    modifier = modifier.size(size).clip(CircleShape).background(Palette.Line),
)

@Composable
fun ItemTile(item: Item, iconSize: Dp, onItem: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(PortraitShape).clickable { onItem(item.id) }.padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoundIcon(item.iconUrl, iconSize)
        Text(
            item.name,
            style = Type.Small,
            color = Palette.Moonlight,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** What an item does and when to buy it. [onItem] moves to a part or an upgrade. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(armory: Armory, itemId: Int, onItem: (Int) -> Unit, onDismiss: () -> Unit) {
    val item = armory.item(itemId) ?: return
    ModalBottomSheet(
        onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.Raised,
        contentColor = Palette.Moonlight,
    ) {
        val scroll = rememberScrollState()
        LaunchedEffect(itemId) { scroll.scrollTo(0) }
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RoundIcon(item.iconUrl, 64.dp)
                Column {
                    Text(item.name, style = Type.Title, color = Palette.Moonlight, modifier = Modifier.semantics { heading() })
                    item.stats.forEach { Text(it, style = Type.Label, color = Palette.Sunrise) }
                }
            }
            val language = LocalLanguage.current
            armory.advice(item.id, language)?.let { advice ->
                // A hero's own item is never bought.
                Heading(if (item.type == null) tr("How to use it", "কীভাবে ব্যবহার করবে") else tr("When to buy it", "কখন কিনবে"))
                Text(remember(advice) { skillText(advice) }, style = Type.Text, color = Palette.Moonlight)
                Text(tr("BangBangBuddy's tip, not official", "এটা BangBangBuddy-এর tip, official না"), style = Type.Small, color = Palette.Haze)
            }
            Heading(tr("What it does", "এটা কী করে"))
            Effects(item.effects.map { armory.effect(it, language) })
            if (item.effects.isEmpty()) {
                Text(
                    when {
                        item.type == null -> tr("The official item list does not describe it.", "Official list-এ এর কথা লেখা নেই।")
                        else -> tr("Only gives the stats above.", "উপরের stat ছাড়া আর কিছু দেয় না।")
                    },
                    style = Type.Text, color = Palette.Haze,
                )
            }
            Related(tr("Made from", "যা দিয়ে বানাতে হয়"), armory.madeFrom(item), onItem)
            Related(tr("Builds into", "যা বানানো যায়"), armory.buildsInto(item), onItem)
        }
    }
}

@Composable
fun Effects(lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEach { line -> Text(remember(line) { skillText(line) }, style = Type.Text, color = Palette.Moonlight) }
    }
}

@Composable
private fun Heading(text: String) = Text(
    text, style = sectionStyle, color = Palette.Moonlight,
    modifier = Modifier.padding(top = 20.dp, bottom = 4.dp).semantics { heading() },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Related(title: String, items: List<Item>, onItem: (Int) -> Unit) {
    if (items.isEmpty()) return
    Heading(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { ItemTile(it, 44.dp, onItem, Modifier.width(76.dp)) }
    }
}
