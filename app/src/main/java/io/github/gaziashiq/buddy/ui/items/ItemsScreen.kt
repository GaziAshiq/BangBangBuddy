package io.github.gaziashiq.buddy.ui.items

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.data.Armory
import io.github.gaziashiq.buddy.data.ItemType
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.ui.Downloaded
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.home.LaneTab
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.tr

@Composable
fun ItemsScreen(loadArmory: suspend () -> Armory, onLanguage: (Language) -> Unit) {
    var type by rememberSaveable { mutableStateOf(ItemType.ATTACK) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Items", style = Type.Title, color = Palette.Moonlight, modifier = Modifier.weight(1f).semantics { heading() })
            LanguageButton(onLanguage)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp).selectableGroup()) {
            ItemType.entries.forEach { LaneTab(it.label, it == type) { type = it } }
        }
        Downloaded(loadArmory) { armory ->
            key(type) { ItemGrid(armory, type) { open = it } }
            open?.let { id -> ItemSheet(armory, id, { open = it }, { open = null }) }
        }
    }
}

@Composable
private fun ItemGrid(armory: Armory, type: ItemType, onItem: (Int) -> Unit) {
    val (parts, full) = remember(armory, type) {
        // Potions and one-ally switches have no stats, so they go last.
        armory.items.filter { it.type == type }.sortedWith(compareBy({ it.stats.isEmpty() }, { it.name })).partition { it.isPart }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(80.dp),
        state = rememberLazyGridState(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item("note", span = { GridItemSpan(maxLineSpan) }) {
            Text(note(type), style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp))
        }
        items(full, key = { it.id }, contentType = { "item" }) { ItemTile(it, 60.dp, onItem) }
        if (parts.isNotEmpty()) {
            item("parts", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    tr("Parts for bigger items", "এগুলো দিয়ে বড় item হয়"),
                    style = sectionStyle, color = Palette.Moonlight,
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
                )
            }
            items(parts, key = { it.id }, contentType = { "item" }) { ItemTile(it, 48.dp, onItem) }
        }
    }
}

@Composable
private fun note(type: ItemType): String = when (type) {
    ItemType.JUNGLE -> tr(
        "Boots for the Jungle player. Each kind can become any pair from the Boots tab.",
        "Jungle player-এর boots। যেটাই নাও, পরে Boots tab-এর যেকোনোটায় upgrade করতে পারবে।",
    )
    ItemType.ROAM -> tr(
        "Boots for the Roam player. Each kind can become any pair from the Boots tab.",
        "Roam player-এর boots। যেটাই নাও, পরে Boots tab-এর যেকোনোটায় upgrade করতে পারবে।",
    )
    else -> tr("Tap an item to see what it does and when to buy it.", "কোনো item-এ tap করো, সেটা কী করে আর কখন কিনবে দেখে নাও।")
}
