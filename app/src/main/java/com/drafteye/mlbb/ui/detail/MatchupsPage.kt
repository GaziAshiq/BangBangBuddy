package com.drafteye.mlbb.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.drafteye.mlbb.data.PairEffect
import com.drafteye.mlbb.data.RankMeta
import com.drafteye.mlbb.ui.Change
import com.drafteye.mlbb.ui.Palette
import com.drafteye.mlbb.ui.Portrait
import com.drafteye.mlbb.ui.PortraitShape
import com.drafteye.mlbb.ui.Type

internal fun LazyListScope.matchupsPage(state: DetailState, onHeroClick: (Int) -> Unit) {
    val name = state.standing.hero.name
    val learning = state.learning
    val pairs = state.standing.pairs
    pairSection(
        "weak", "Avoid against", "Change in $name\u2019s win rate, in points, when facing them.",
        learning?.guide?.weak?.text, pairs.worst.filter { it.change < 0 }, state.meta, onHeroClick,
    )
    pairSection(
        "strong", "Pick into", "Change in $name\u2019s win rate, in points, when facing them.",
        learning?.guide?.strong?.text, pairs.best.filter { it.change > 0 }, state.meta, onHeroClick,
    )
    if (learning != null) {
        pairSection(
            "partners", "Play with", "Change in $name\u2019s win rate, in points, on the same team.",
            learning.guide.partners.text, learning.teammates, state.meta, onHeroClick,
        )
    }
}

private fun LazyListScope.pairSection(
    key: String,
    title: String,
    note: String,
    advice: String?,
    pairs: List<PairEffect>,
    meta: RankMeta,
    onHeroClick: (Int) -> Unit,
) {
    item(key) {
        Section(title, note) {
            Column {
                pairs.forEach { PairRow(it, meta, onHeroClick) }
                if (pairs.isEmpty()) Text("No clear result this week.", style = Type.Text, color = Palette.Haze)
                if (!advice.isNullOrBlank()) {
                    Text(advice, style = Type.Text, color = Palette.Moonlight, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun PairRow(pair: PairEffect, meta: RankMeta, onHeroClick: (Int) -> Unit) {
    val hero = meta[pair.heroId]?.hero ?: return
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable { onHeroClick(hero.id) }
            .heightIn(min = 60.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Portrait(hero, 48.dp)
        Text(hero.name, style = Type.Name, color = Palette.Moonlight, modifier = Modifier.weight(1f))
        Change(pair.change, Type.Figure)
    }
}
