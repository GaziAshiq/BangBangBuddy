package io.github.gaziashiq.buddy.ui.learn

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.HeroRepository
import io.github.gaziashiq.buddy.data.Language
import io.github.gaziashiq.buddy.data.Lesson
import io.github.gaziashiq.buddy.data.LessonLink
import io.github.gaziashiq.buddy.data.Preferences
import io.github.gaziashiq.buddy.data.Updates
import io.github.gaziashiq.buddy.data.Words
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.LanguageButton
import io.github.gaziashiq.buddy.ui.LocalLanguage
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Reading
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.sectionStyle
import io.github.gaziashiq.buddy.ui.UsageSwitch
import io.github.gaziashiq.buddy.ui.tr

private val RowTitle @Composable get() = Type.Text.copy(fontWeight = FontWeight.Bold)

/** Short lessons on playing the game. [onLink] opens the part of the app a lesson points to. */
@Composable
fun LearnScreen(
    repository: HeroRepository,
    preferences: Preferences,
    updates: Updates,
    canCount: Boolean,
    /** Opens the way to the heroes' stories. */
    stories: @Composable () -> Unit,
    onLink: (Lesson) -> Unit,
) {
    // Read again when a newer edition of the text arrives.
    val edition by repository.patches.collectAsStateWithLifecycle()
    val lessons by produceState(emptyList<Lesson>(), edition) { value = repository.lessons() }
    val lanes by preferences.laneOrder.collectAsStateWithLifecycle()
    val practised by preferences.practised.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val ordered = remember(lessons, lanes) { Lesson.ordered(lessons, lanes) }
    val open = ordered.firstOrNull { it.id == openId }
    val list = rememberLazyListState()
    val share = rememberShareApp()

    BackHandler(enabled = open != null) { openId = null }
    Column(Modifier.fillMaxSize().background(Palette.Night).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = if (open == null) 16.dp else 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (open == null) {
                Text("Learn", style = Type.Title, color = Palette.Moonlight, modifier = Modifier.weight(1f).semantics { heading() })
            } else {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { openId = null },
                    contentAlignment = Alignment.Center,
                ) { AppIcon(R.drawable.ic_back, tr("Back to lessons", "Lesson-গুলোতে ফিরে যাও")) }
                Box(Modifier.weight(1f))
            }
            LanguageButton(preferences::setLanguage)
            if (open == null) Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = share),
                contentAlignment = Alignment.Center,
            ) { AppIcon(R.drawable.ic_share, tr("Share this app", "এই app share করো")) }
        }
        if (open == null) {
            LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
                if (ordered.isNotEmpty()) item("progress") {
                    val done = ordered.count { it.id in practised }
                    Text(
                        if (done == 0) tr(
                            "Read one, then practise it in your next match.",
                            "একটা পড়ো, তারপর পরের ম্যাচে practice করো।",
                        ) else tr("Practised $done of ${ordered.size}", "${ordered.size}টার মধ্যে ${done}টা practice করেছ"),
                        style = Type.Small, color = Palette.Haze,
                    )
                }
                item("stories") { stories() }
                ordered.groupBy { it.topic }.forEach { (topic, inTopic) ->
                    item(topic.name) { Heading(topic.title.say(LocalLanguage.current)) }
                    items(inTopic, key = { it.id }, contentType = { "lesson" }) { lesson ->
                        LessonRow(lesson, lesson.id in practised) { openId = lesson.id }
                    }
                }
                if (ordered.isNotEmpty()) item("about") {
                    val mayCount by preferences.mayCount.collectAsStateWithLifecycle()
                    About(updates, share, if (canCount) ({ UsageSwitch(mayCount == true, preferences::setMayCount) }) else null)
                }
            }
        } else key(open.id) {
            LessonPage(
                open, open.id in practised,
                next = ordered.getOrNull(ordered.indexOf(open) + 1),
                onPractised = { preferences.togglePractised(open.id) },
                onNext = { openId = it.id },
                onLink = { onLink(open) },
            )
        }
    }
}

@Composable
private fun LessonRow(lesson: Lesson, practised: Boolean, onOpen: () -> Unit) {
    val language = LocalLanguage.current
    Row(
        Modifier.fillMaxWidth().clip(PortraitShape).clickable(onClick = onOpen).heightIn(min = 60.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(lesson.title.say(language), style = RowTitle, color = Palette.Moonlight)
            Text(lesson.summary.say(language), style = Type.Small, color = Palette.Haze)
        }
        if (practised) AppIcon(R.drawable.ic_check, tr("Practised", "Practice করেছ"), Palette.Up)
    }
}

@Composable
private fun LessonPage(
    lesson: Lesson,
    practised: Boolean,
    next: Lesson?,
    onPractised: () -> Unit,
    onNext: (Lesson) -> Unit,
    onLink: () -> Unit,
) {
    val language = LocalLanguage.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
        Text(
            lesson.title.say(language), color = Palette.Moonlight,
            style = if (language == Language.BANGLA) Type.SectionBangla else Type.Title,
            modifier = Modifier.semantics { heading() },
        )
        Text(lesson.summary.say(language), style = Type.Text, color = Palette.Haze)
        if (lesson.moments.isNotEmpty()) {
            Heading(tr("On the match clock", "ম্যাচের ঘড়িতে"))
            lesson.moments.forEachIndexed { index, moment -> MomentRow(moment, last = index == lesson.moments.lastIndex) }
        }
        lesson.parts.forEach { part ->
            Heading(part.title.say(language))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                part.points.forEach { Marked(it) }
            }
        }
        Practice(lesson.practice, practised, onPractised)
        lesson.link?.let { link ->
            Go(
                when (link) {
                    LessonLink.LANE -> tr("Best ${lesson.lane?.label} heroes now", "এখনকার সেরা ${lesson.lane?.label} hero")
                    LessonLink.MINE -> tr("See bans for your heroes", "তোমার hero-দের জন্য কাকে ban করবে দেখো")
                    LessonLink.COUNTER -> tr("Items against the enemy team", "Enemy team-এর বিরুদ্ধে কোন item")
                    LessonLink.ITEMS -> tr("See what each item does", "কোন item কী করে দেখো")
                },
                onLink,
            )
        }
        next?.let { Go(tr("Next: ${it.title.english}", "পরের lesson: ${it.title.bangla}")) { onNext(it) } }
        Text(
            tr(
                "BangBangBuddy's advice, not official. Times were checked in December 2026 and can change after a patch.",
                "এটা BangBangBuddy-এর tip, official না। সময়গুলো December 2026-এ দেখা হয়েছে, patch-এর পর বদলাতে পারে।",
            ),
            style = Type.Small, color = Palette.Haze, modifier = Modifier.padding(top = 16.dp),
        )
    }
}

/** A stop on the match clock, joined to the next one by a line. */
@Composable
private fun MomentRow(moment: Lesson.Moment, last: Boolean) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(moment.time, style = Type.Figure, color = Palette.Sunrise, modifier = Modifier.width(50.dp))
        Column(Modifier.fillMaxHeight().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(9.dp).background(Palette.Sunrise, CircleShape))
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(Palette.Line))
        }
        Marked(moment.text, Modifier.weight(1f).padding(bottom = if (last) 0.dp else 14.dp))
    }
}

/** The one thing to do in the next match. */
@Composable
private fun Practice(practice: Words, done: Boolean, onToggle: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp).clip(PortraitShape).background(Palette.Raised),
    ) {
        Text(
            tr("Practise in your next match", "পরের ম্যাচে practice করো"), style = sectionStyle, color = Palette.Sunrise,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).semantics { heading() },
        )
        Marked(practice, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        Row(
            Modifier.fillMaxWidth().toggleable(done, role = Role.Checkbox) { onToggle() }
                .heightIn(min = 52.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(26.dp).background(if (done) Palette.Up else Palette.Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (done) AppIcon(R.drawable.ic_check, null, Palette.Night, 18.dp) }
            Text(tr("I practised this", "এটা practice করেছি"), style = Type.Label, color = if (done) Palette.Up else Palette.Moonlight)
        }
    }
}

@Composable
internal fun Go(label: String, onClick: () -> Unit) = Text(
    label, style = Type.Label, color = Palette.Sunrise,
    modifier = Modifier.fillMaxWidth().clip(PortraitShape).clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp).padding(vertical = 14.dp),
)

@Composable
internal fun Heading(text: String) = Text(
    text, style = sectionStyle, color = Palette.Moonlight,
    modifier = Modifier.padding(top = 22.dp, bottom = 6.dp).semantics { heading() },
)

@Composable
private fun Marked(words: Words, modifier: Modifier = Modifier) = Reading(words.say(LocalLanguage.current), modifier)
