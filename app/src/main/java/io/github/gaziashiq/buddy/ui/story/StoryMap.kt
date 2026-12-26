package io.github.gaziashiq.buddy.ui.story

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gaziashiq.buddy.data.Region
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import kotlin.random.Random

private const val WIDTH = 100f
private const val HEIGHT = 78f

/** A region's coast and the small drawing on it, on a grid of [WIDTH] by [HEIGHT]. */
private class Shape(val coasts: List<List<Offset>>, val label: Offset, val marks: List<List<Offset>>, val land: Color) {
    val bounds: Rect = coasts.flatten().let { all ->
        Rect(all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y })
    }
}

private fun line(vararg xy: Int) = xy.toList().chunked(2) { Offset(it[0].toFloat(), it[1].toFloat()) }

/** Drawn for this app from written descriptions of where the lands lie, so distances are only a rough guide. */
private val Shapes = mapOf(
    Region.NORTHERN_VALE to Shape(
        listOf(line(27, 9, 38, 2, 52, 4, 63, 3, 70, 12, 60, 20, 46, 18, 33, 20)), Offset(48f, 14f),
        listOf(line(37, 9, 41, 4, 45, 9), line(43, 7, 47, 3, 52, 9), line(50, 7, 54, 4, 58, 9)), Color(0xFF3D4C78),
    ),
    Region.MONIYAN to Shape(
        listOf(line(33, 24, 46, 21, 60, 24, 68, 30, 65, 41, 51, 44, 39, 42, 32, 34)), Offset(50f, 35f),
        listOf(line(44, 31, 44, 26, 46, 26, 46, 28, 49, 28, 49, 25, 51, 25, 51, 28, 54, 28, 54, 26, 56, 26, 56, 31)), Color(0xFF454A74),
    ),
    Region.AGELTA to Shape(
        listOf(line(5, 31, 16, 24, 29, 26, 30, 36, 37, 44, 33, 55, 21, 62, 8, 56, 3, 43)), Offset(18f, 45f),
        listOf(line(8, 37, 12, 33, 17, 37), line(14, 35, 20, 31, 26, 36), line(13, 55, 18, 51, 24, 55)), Color(0xFF6B5A55),
    ),
    Region.BARREN to Shape(
        listOf(line(39, 45, 51, 47, 54, 54, 46, 59, 36, 56)), Offset(45f, 52f), emptyList(), Color(0xFF4A4358),
    ),
    Region.ABYSS to Shape(
        listOf(line(33, 60, 45, 62, 56, 58, 60, 68, 48, 76, 34, 71)), Offset(47f, 70f),
        listOf(line(38, 64, 43, 66, 46, 63, 51, 66, 56, 63)), Color(0xFF33264F),
    ),
    Region.AZRYA to Shape(
        listOf(line(55, 46, 67, 42, 76, 48, 74, 59, 62, 60, 56, 54)), Offset(66f, 55f),
        listOf(line(60, 50, 62, 46, 64, 50), line(64, 49, 66, 44, 68, 49), line(68, 50, 70, 46, 72, 50)), Color(0xFF35566A),
    ),
    Region.CADIA to Shape(
        listOf(line(78, 19, 88, 13, 98, 20, 97, 36, 88, 44, 79, 36)), Offset(88f, 32f),
        listOf(line(83, 23, 88, 19, 93, 23), line(85, 23, 85, 26, 91, 26, 91, 23)), Color(0xFF3F5A66),
    ),
    Region.VONETIS to Shape(
        listOf(line(66, 66, 72, 64, 74, 69, 68, 71), line(79, 61, 86, 60, 87, 66, 80, 67), line(88, 70, 95, 69, 95, 75, 89, 76)),
        Offset(79f, 72f), emptyList(), Color(0xFF3A6272),
    ),
)

private val LabelStyle = Type.Name.copy(fontSize = 15.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)

/** The world. Regions in [open] have stories to read. */
@Composable
fun StoryMap(selected: Region, open: Set<Region>, onRegion: (Region) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(WIDTH / HEIGHT).selectableGroup().drawWithCache {
        val unit = size.width / WIDTH
        val coasts = Shapes.mapValues { (_, shape) -> Path().apply { shape.coasts.forEach { addCoast(it, unit) } } }
        val marks = Shapes.mapValues { (_, shape) -> Path().apply { shape.marks.forEach { addLine(it, unit) } } }
        val shallow = Stroke(9.dp.toPx(), join = StrokeJoin.Round)
        val border = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round)
        val chosen = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)
        val pen = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind {
            coasts.values.forEach { drawPath(it, Palette.Raised, style = shallow) }
            Shapes.forEach { (region, shape) ->
                val current = region == selected
                val ink = if (region in open) Palette.Sunrise else Palette.Haze
                drawPath(coasts.getValue(region), shape.land)
                drawPath(
                    coasts.getValue(region), if (current || region in open) ink else Palette.Night,
                    style = if (current) chosen else border,
                )
                drawPath(marks.getValue(region), ink, alpha = if (current) 0.9f else 0.45f, style = pen)
            }
        }
    }) {
        val unit = maxWidth / WIDTH
        Shapes.forEach { (region, shape) ->
            val area = shape.bounds
            Box(
                Modifier.offset(unit * area.left, unit * area.top).size(unit * area.width, unit * area.height)
                    .selectable(
                        region == selected, interactionSource = remember { MutableInteractionSource() }, indication = null,
                        role = Role.Tab,
                    ) { onRegion(region) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    region.label.replace(' ', '\n'), style = LabelStyle,
                    color = if (region == selected || region in open) Palette.Moonlight else Palette.Haze,
                    modifier = Modifier.offset(unit * (shape.label.x - area.center.x), unit * (shape.label.y - area.center.y)),
                )
            }
        }
    }
}

/** A closed coast through the points, roughened the same way every time. */
private fun Path.addCoast(points: List<Offset>, unit: Float) {
    val random = Random(points.first().hashCode())
    moveTo(points.first().x * unit, points.first().y * unit)
    points.forEachIndexed { index, point -> addShore(point, points[(index + 1) % points.size], unit, random, depth = 4) }
    close()
}

/** Bends the way from [a] to [b] at its middle, then does the same to both halves. */
private fun Path.addShore(a: Offset, b: Offset, unit: Float, random: Random, depth: Int) {
    if (depth == 0) return lineTo(b.x * unit, b.y * unit)
    val way = b - a
    val bend = (random.nextFloat() - 0.5f) * 0.36f
    val middle = (a + b) / 2f + Offset(-way.y, way.x) * bend
    addShore(a, middle, unit, random, depth - 1)
    addShore(middle, b, unit, random, depth - 1)
}

private fun Path.addLine(points: List<Offset>, unit: Float) = points.forEachIndexed { index, point ->
    if (index == 0) moveTo(point.x * unit, point.y * unit) else lineTo(point.x * unit, point.y * unit)
}
