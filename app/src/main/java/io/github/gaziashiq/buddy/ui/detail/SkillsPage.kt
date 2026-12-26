package io.github.gaziashiq.buddy.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.gaziashiq.buddy.data.Combo
import io.github.gaziashiq.buddy.data.HeroLearning
import io.github.gaziashiq.buddy.data.Skill
import io.github.gaziashiq.buddy.ui.Keyword
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.NotDownloaded
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.Waiting
import io.github.gaziashiq.buddy.ui.skillText
import io.github.gaziashiq.buddy.ui.tr

internal fun LazyListScope.skillsPage(state: DetailState, onRetry: () -> Unit) {
    val learning = state.learning
    if (learning == null) {
        item("waiting") { WaitOrRetry(state.failed.texts, onRetry) }
        return
    }
    val forms = learning.guide.forms
    item("legend") { Legend() }
    forms.forEachIndexed { index, skills ->
        item("skills-$index") {
            Section(
                if (forms.size == 1) "Skills" else tr("Skills, form ${index + 1}", "Skills, রূপ ${index + 1}"),
                tr("Tap a skill to read it.", "যে skill-এর কথা জানতে চাও, সেটাতে tap করো।"),
            ) {
                SkillReader(skills, learning)
            }
        }
    }
    learning.combos.forEachIndexed { index, combo ->
        item("combo-$index") { ComboSection(combo, learning) }
    }
}

@Composable
internal fun WaitOrRetry(failed: Boolean, onRetry: () -> Unit) =
    if (failed) NotDownloaded(Modifier.fillMaxWidth(), onRetry) else Waiting(Modifier.fillMaxWidth())

/** What the highlight colours mean. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(
        Modifier.padding(horizontal = 20.dp).padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(tr("Skill to use", "কোন skill"), style = Type.Small, fontWeight = FontWeight.Bold, color = Keyword.Press)
        Text("Crowd control", style = Type.Small, fontWeight = FontWeight.Bold, color = Keyword.Control)
        Text(tr("Healing, shield", "Heal, shield"), style = Type.Small, fontWeight = FontWeight.Bold, color = Keyword.Save)
    }
}

@Composable
private fun SkillReader(skills: List<Skill>, learning: HeroLearning) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val skill = skills[selected.coerceIn(skills.indices)]
    val language = LocalLanguage.current
    Column {
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            skills.forEachIndexed { index, item ->
                val current = index == selected
                Box(
                    Modifier.clip(CircleShape)
                        .selectable(current, role = Role.Tab) { selected = index }
                        .semantics { contentDescription = item.name }
                        .border(3.dp, if (current) Palette.Sunrise else Color.Transparent, CircleShape)
                        .padding(6.dp),
                ) { SkillIcon(item.iconUrl, 50.dp) }
            }
        }
        Text(skill.name, style = Type.Section, color = Palette.Moonlight, modifier = Modifier.padding(top = 14.dp))
        Text(
            listOfNotNull(
                "Passive".takeIf { selected == 0 },
                skill.cost.takeIf { it.isNotEmpty() }?.replace("CD:", "Cooldown"),
            ).joinToString("  "),
            style = Type.Label,
            color = Palette.Haze,
        )
        Text(
            remember(skill, language) { skillText(learning.say(skill.description, language)) },
            style = Type.Text,
            color = Palette.Moonlight,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboSection(combo: Combo, learning: HeroLearning) {
    Section(combo.title) {
        Column {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                combo.iconUrls.forEachIndexed { index, url ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SkillIcon(url, 44.dp)
                        if (index < combo.iconUrls.lastIndex) {
                            Text("\u203A", style = Type.Section, color = Palette.Haze)
                        }
                    }
                }
            }
            val language = LocalLanguage.current
            Text(remember(combo, language) { skillText(learning.say(combo.description, language)) }, style = Type.Text, color = Palette.Moonlight, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun SkillIcon(url: String, size: Dp) = AsyncImage(
    model = url,
    contentDescription = null,
    modifier = Modifier.size(size).clip(CircleShape).background(Palette.Raised),
)
