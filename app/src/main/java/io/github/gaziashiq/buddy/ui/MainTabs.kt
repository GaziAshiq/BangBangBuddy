package io.github.gaziashiq.buddy.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R

enum class MainTab(val label: String, val icon: Int) {
    HEROES("Heroes", R.drawable.ic_heroes),
    COUNTER("Counter", R.drawable.ic_counter),
    ITEMS("Items", R.drawable.ic_items),
    LEARN("Learn", R.drawable.ic_learn),
}

/** The main screens. Each keeps its place while another is open. [learn] can open the others. [notice] sits above the tabs. */
@Composable
fun MainTabs(
    notice: @Composable () -> Unit,
    heroes: @Composable () -> Unit,
    counter: @Composable () -> Unit,
    items: @Composable () -> Unit,
    learn: @Composable (open: (MainTab) -> Unit) -> Unit,
    onShown: (MainTab) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.HEROES) }
    LaunchedEffect(tab) { onShown(tab) }
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = tab != MainTab.HEROES) { tab = MainTab.HEROES }
    Column(Modifier.fillMaxSize().background(Palette.Night)) {
        Box(Modifier.weight(1f)) {
            saved.SaveableStateProvider(tab.name) {
                when (tab) {
                    MainTab.HEROES -> heroes()
                    MainTab.COUNTER -> counter()
                    MainTab.ITEMS -> items()
                    MainTab.LEARN -> learn { tab = it }
                }
            }
        }
        notice()
        Row(
            Modifier.fillMaxWidth()
                .drawBehind { drawRect(Palette.Line, size = Size(size.width, 1.dp.toPx())) }
                .navigationBarsPadding().selectableGroup(),
        ) {
            MainTab.entries.forEach { item ->
                val color = if (item == tab) Palette.Sunrise else Palette.Haze
                Column(
                    Modifier.weight(1f).selectable(item == tab, role = Role.Tab) { tab = item }
                        .heightIn(min = 58.dp).padding(top = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(item.icon, null, color)
                    Text(item.label, style = Type.Small, color = color)
                }
            }
        }
    }
}
