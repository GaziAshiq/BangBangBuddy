package io.github.gaziashiq.buddy.ui.story

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gaziashiq.buddy.data.Region
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val WIDTH = 100f
private const val HEIGHT = 84f

/** A region's coast and the small drawings on it, on a grid of [WIDTH] by [HEIGHT]. */
private class Shape(val coasts: List<List<Offset>>, val label: Offset, val marks: List<List<Offset>>, val land: Color) {
    val bounds: Rect = coasts.flatten().let { all ->
        Rect(all.minOf { it.x }, all.minOf { it.y }, all.maxOf { it.x }, all.maxOf { it.y })
    }
}

private fun line(vararg xy: Number) = xy.toList().chunked(2) { Offset(it[0].toFloat(), it[1].toFloat()) }

// Small drawings, each standing on the point given.
private fun peak(x: Float, y: Float, size: Float = 1f) = listOf(
    line(x - 3.4f * size, y, x, y - 5f * size, x + 3.4f * size, y), line(x - 1.2f * size, y - 3.2f * size, x, y - 2.4f * size, x + 1.2f * size, y - 3.2f * size),
)
private fun tree(x: Float, y: Float) = listOf(line(x, y, x, y - 1.2f), line(x - 1.7f, y - 1.2f, x, y - 5f, x + 1.7f, y - 1.2f, x - 1.7f, y - 1.2f))
private fun dune(x: Float, y: Float) = listOf(line(x - 3.5f, y, x - 1.6f, y - 1.6f, x, y - 2f, x + 1.4f, y - 1.2f, x + 3.5f, y))
private fun tower(x: Float, y: Float) = listOf(
    line(x - 2.6f, y, x - 2.6f, y - 4f, x - 1.3f, y - 4f, x - 1.3f, y - 2.8f, x + 1.3f, y - 2.8f, x + 1.3f, y - 4f, x + 2.6f, y - 4f, x + 2.6f, y),
    line(x, y - 2.8f, x, y - 6f, x + 2f, y - 5.2f, x, y - 4.5f),
)
private fun pagoda(x: Float, y: Float) = listOf(
    line(x - 3f, y - 2f, x, y - 3.8f, x + 3f, y - 2f), line(x - 2.2f, y - 4.2f, x, y - 6f, x + 2.2f, y - 4.2f),
    line(x - 1.6f, y, x - 1.6f, y - 2.4f), line(x + 1.6f, y, x + 1.6f, y - 2.4f),
)
private fun wave(x: Float, y: Float) = line(x - 2.4f, y, x - 1.2f, y - 0.8f, x, y, x + 1.2f, y - 0.8f, x + 2.4f, y)
private fun palm(x: Float, y: Float) = listOf(line(x, y, x + 0.4f, y - 3.4f), line(x - 1.8f, y - 2.6f, x + 0.4f, y - 3.6f, x + 2.4f, y - 2.4f), line(x - 1f, y - 4.4f, x + 0.4f, y - 3.6f, x + 1.8f, y - 4.4f))
private fun star(x: Float, y: Float, size: Float) = listOf(line(x - size, y, x + size, y), line(x, y - size, x, y + size))
private fun gear(x: Float, y: Float, size: Float) = (0 until 8).map { tooth ->
    val turn = tooth * PI.toFloat() / 4
    line(x + cos(turn) * size, y + sin(turn) * size, x + cos(turn) * size * 1.5f, y + sin(turn) * size * 1.5f)
} + listOf((0..16).map { Offset(x + cos(it * PI.toFloat() / 8) * size, y + sin(it * PI.toFloat() / 8) * size) })

/** Drawn for this app from written descriptions of where the lands lie, so distances are only a rough guide. */
private val Shapes = mapOf(
    Region.NORTHERN_VALE to Shape(
        listOf(line(29, 11, 40, 3, 54, 5, 65, 4, 72, 13, 62, 22, 48, 20, 35, 22)), Offset(51f, 16f),
        peak(38f, 11f) + peak(45f, 9.5f, 1.3f) + peak(53f, 10f) + peak(63f, 11f, 1.2f), Color(0xFF42537F),
    ),
    Region.MONIYAN to Shape(
        listOf(line(35, 27, 48, 24, 62, 27, 70, 33, 67, 45, 53, 48, 41, 46, 34, 38)), Offset(53f, 40f),
        tower(52f, 34f) + tree(43f, 34f) + tree(62f, 34f) + tree(65f, 37f), Color(0xFF4A5080),
    ),
    Region.AGELTA to Shape(
        listOf(line(5, 34, 16, 27, 25, 29, 31, 40, 39, 48, 35, 60, 22, 67, 9, 61, 3, 47)), Offset(20f, 51f),
        dune(12f, 38f) + dune(18f, 42f) + dune(11f, 57f) + dune(24f, 61f) + palm(29f, 56f), Color(0xFF75625A),
    ),
    Region.BARREN to Shape(
        listOf(line(41, 49, 53, 51, 56, 58, 49, 64, 38, 61)), Offset(47f, 57f), emptyList(), Color(0xFF514A60),
    ),
    Region.ABYSS to Shape(
        listOf(line(35, 66, 47, 67, 58, 63, 62, 73, 50, 82, 36, 77)), Offset(49f, 76f),
        listOf(line(39, 69, 43, 71.5, 46, 69, 51, 71.5, 56, 68), line(43, 71.5, 44, 74), line(51, 71.5, 50, 73)), Color(0xFF3A2A58),
    ),
    Region.AZRYA to Shape(
        listOf(line(57, 50, 69, 46, 78, 52, 76, 64, 64, 65, 58, 59)), Offset(68f, 60f),
        tree(62f, 54f) + tree(66.5f, 53f) + tree(71f, 54f) + tree(74.5f, 56f), Color(0xFF38596B),
    ),
    Region.CADIA to Shape(
        listOf(line(79, 21, 89, 14, 98, 22, 97, 40, 89, 48, 80, 40)), Offset(88f, 36f),
        pagoda(88f, 26f) + peak(93.5f, 28f, 0.7f) + peak(83f, 28f, 0.7f), Color(0xFF446270),
    ),
    Region.VONETIS to Shape(
        listOf(line(67, 71, 74, 69, 76, 75, 69, 77), line(80, 66, 88, 65, 89, 71, 81, 72), line(89, 75, 96, 74, 96, 81, 90, 82)),
        Offset(81f, 77f), palm(71.5f, 75f) + palm(85f, 70f) + palm(93f, 80f), Color(0xFF3F6A7A),
    ),
    Region.BEYOND to Shape(
        listOf(line(6, 13, 13, 11, 22, 13, 19, 18, 14, 22, 9, 18)), Offset(14f, 16f),
        star(4f, 6f, 1.4f) + star(24f, 5f, 1f) + star(12f, 4f, 0.8f) + star(26f, 19f, 0.8f) + star(18f, 7.5f, 1.2f), Color(0xFF5A4F8C),
    ),
    // Last, so that it lies over the two lands it stands between.
    Region.ERUDITIO to Shape(
        listOf(line(25, 26, 32, 24, 37, 28, 36, 35, 29, 37, 24, 32)), Offset(30.5f, 34f), gear(30.5f, 28.5f, 2f), Color(0xFF4C6B78),
    ),
)
private val Waves = listOf(wave(8f, 74f), wave(18f, 78f), wave(26f, 73f), wave(76f, 8f), wave(86f, 7f), wave(75f, 27f), wave(94f, 55f), wave(86f, 57f), wave(6f, 28f), wave(66f, 81f))

private val LabelStyle = Type.Name.copy(fontSize = 15.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)

/** The world. The chosen region lights up. */
@Composable
fun StoryMap(selected: Region, onRegion: (Region) -> Unit, modifier: Modifier = Modifier) {
    val light = remember { Animatable(1f) }
    LaunchedEffect(selected) { light.snapTo(0f); light.animateTo(1f, tween(500)) }
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(WIDTH / HEIGHT).selectableGroup().drawWithCache {
        val unit = size.width / WIDTH
        val coasts = Shapes.mapValues { (_, shape) -> Path().apply { shape.coasts.forEach { addCoast(it, unit) } } }
        val marks = Shapes.mapValues { (_, shape) -> Path().apply { shape.marks.forEach { addLine(it, unit) } } }
        val fills = Shapes.mapValues { (_, shape) ->
            Brush.verticalGradient(
                listOf(lerp(shape.land, Color.White, 0.1f), lerp(shape.land, Palette.Night, 0.35f)), shape.bounds.top * unit, shape.bounds.bottom * unit,
            )
        }
        val waves = Path().apply { Waves.forEach { addLine(it, unit) } }
        val shallow = Stroke(10.dp.toPx(), join = StrokeJoin.Round)
        val border = Stroke(1.2.dp.toPx(), join = StrokeJoin.Round)
        val chosen = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round)
        val glow = Stroke(9.dp.toPx(), join = StrokeJoin.Round)
        val pen = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        onDrawBehind {
            drawPath(waves, Palette.Line, style = pen)
            coasts.forEach { (region, path) -> if (region != Region.BEYOND) drawPath(path, Palette.Raised, style = shallow) }
            Shapes.keys.forEach { region ->
                val coast = coasts.getValue(region)
                val current = region == selected
                if (current) drawPath(coast, Palette.Sunrise, alpha = 0.35f * light.value, style = glow)
                drawPath(coast, fills.getValue(region))
                if (current) drawPath(coast, Palette.Sunrise, alpha = 0.16f * light.value)
                drawPath(coast, if (current) Palette.Sunrise else Palette.Haze, alpha = if (current) 1f else 0.6f, style = if (current) chosen else border)
                drawPath(marks.getValue(region), if (current) Palette.Sunrise else Palette.Moonlight, alpha = if (current) 0.95f else 0.45f, style = pen)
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
                    region.label.replace(' ', '\n'), style = LabelStyle, softWrap = false,
                    color = if (region == selected) Palette.Sunrise else Palette.Moonlight,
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
