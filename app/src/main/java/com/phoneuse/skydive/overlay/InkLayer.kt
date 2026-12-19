package com.phoneuse.skydive.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phoneuse.skydive.InkPoint

/** Skydive's drawing over the app: lines first, then the words about them. The layer covers the whole screen from (0, 0). */
@Composable
internal fun InkLayer(scene: InkScene, leaving: Boolean, taken: () -> Box?, busyness: (Box) -> Int, onPlaced: (Long, Box) -> Unit) {
    val fade = remember { Animatable(1f) }
    LaunchedEffect(leaving) { if (leaving) fade.animateTo(0f, tween(LEAVE_MS)) else fade.snapTo(1f) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
        val strokes = scene.strokes
        // Erasing clears pixels, so the lines need a surface of their own.
        val surface = if (strokes.any { it.erase }) Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen } else Modifier
        Box(Modifier.fillMaxSize().then(surface)) {
            for (stroke in strokes) key(stroke.id) { InkStroke(stroke) }
        }
        Callouts(scene.callouts, strokes.filterNot { it.erase }, taken, busyness, onPlaced)
    }
}

/** A pen line that draws itself, with a faint edge so it still reads on its own colour. */
@Composable
private fun InkStroke(stroke: InkItem.Stroke) {
    val density = LocalDensity.current
    val outline = remember(stroke) { InkGeometry.outline(stroke.points, with(density) { 8.dp.toPx() }, with(density) { 24.dp.toPx() }) }
    val path = remember(outline) { outline.toPath() }
    val measure = remember(path) { PathMeasure().apply { setPath(path, false) } }
    val drawn = remember(stroke) { Animatable(if (stroke.erase) 1f else 0f) }
    LaunchedEffect(stroke) {
        val screens = measure.length / with(density) { 400.dp.toPx() }
        drawn.animateTo(1f, tween((180 + 260 * screens).toInt().coerceAtMost(520), easing = FastOutSlowInEasing))
    }
    val color = Color(stroke.color)
    val casing = if (color.luminance() < 0.12f) Color.White.copy(alpha = 0.45f) else Color(0xFF0B0C0F).copy(alpha = 0.16f)
    Canvas(Modifier.fillMaxSize()) {
        if (stroke.erase) {
            drawPath(path, Color.Black, style = line(stroke.width), blendMode = BlendMode.Clear)
            if (stroke.points.size == 1) drawCircle(Color.Black, stroke.width / 2, outline.start.offset(), blendMode = BlendMode.Clear)
            return@Canvas
        }
        val p = drawn.value
        if (measure.length == 0f) {
            drawCircle(casing, stroke.width / 2 * p + 1.dp.toPx(), outline.start.offset())
            drawCircle(color, stroke.width / 2 * p, outline.start.offset())
            return@Canvas
        }
        val shown = if (p >= 1f) path else Path().also { measure.getSegment(0f, measure.length * p, it, true) }
        drawPath(shown, casing, style = line(stroke.width + 2.dp.toPx()))
        drawPath(shown, color, style = line(stroke.width))
    }
}

private fun line(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun InkPoint.offset() = Offset(x, y)

private fun StrokeOutline.toPath() = Path().also { path ->
    path.moveTo(start.x, start.y)
    for (t in turns) {
        path.lineTo(t.enter.x, t.enter.y)
        if (t.enter != t.leave) path.quadraticTo(t.at.x, t.at.y, t.leave.x, t.leave.y)
    }
    path.lineTo(end.x, end.y)
    if (closed) path.close()
}

@Composable
private fun Callouts(callouts: List<InkItem.Callout>, drawn: List<InkItem.Stroke>, taken: () -> Box?, busyness: (Box) -> Int, onPlaced: (Long, Box) -> Unit) {
    if (callouts.isEmpty()) return
    val density = LocalDensity.current
    val safe = WindowInsets.safeDrawing
    val placed = remember { mutableStateMapOf<Long, Box>() }
    Canvas(Modifier.fillMaxSize()) {
        for (callout in callouts) {
            val box = placed[callout.id] ?: continue
            if (callout.within != null && callout.within.contains(box)) continue
            val from = callout.anchor
            val to = box.nearest(from)
            if (InkGeometry.distance(from, to) < 6.dp.toPx()) continue
            val color = Color(callout.color)
            drawLine(color, from.offset(), to.offset(), 1.5.dp.toPx(), StrokeCap.Round)
            drawCircle(color, 3.dp.toPx(), from.offset())
        }
    }
    Layout(content = { for (callout in callouts) key(callout.id) { CalloutChip(callout) } }, Modifier.fillMaxSize()) { measurables, constraints ->
        val margin = 10.dp.roundToPx()
        val room = Box(
            safe.getLeft(density, layoutDirection) + margin, safe.getTop(density) + margin,
            constraints.maxWidth - safe.getRight(density, layoutDirection) - margin, constraints.maxHeight - safe.getBottom(density) - margin,
        )
        val chips = measurables.map { it.measure(Constraints(maxWidth = minOf(260.dp.roundToPx(), room.width.coerceAtLeast(1)))) }
        val used = listOfNotNull(taken()).toMutableList()
        val boxes = callouts.indices.map { i ->
            val callout = callouts[i]
            val chip = chips[i]
            // One that has its place keeps it, unless something was drawn there since: words that jump are hard to read.
            val before = placed[callout.id]?.takeIf { box ->
                box.width == chip.width && box.height == chip.height && room.contains(box) && used.none(box::intersects) &&
                    drawn.none { it.id > callout.id && InkGeometry.sweeps(it.points, it.width, box) }
            }
            (before ?: CalloutPlacement.place(callout.anchor, chip.width, chip.height, 16.dp.roundToPx(), room, used, callout.within, drawn.map { it.points }, busyness)).also {
                used += it
                if (before == null) {
                    placed[callout.id] = it
                    onPlaced(callout.id, it)
                }
            }
        }
        layout(constraints.maxWidth, constraints.maxHeight) { chips.forEachIndexed { i, chip -> chip.place(boxes[i].left, boxes[i].top) } }
    }
}

@Composable
private fun CalloutChip(callout: InkItem.Callout) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier
            .graphicsLayer {
                val s = 0.86f + 0.14f * grow.value
                scaleX = s
                scaleY = s
                alpha = grow.value.coerceIn(0f, 1f)
            }
            .clip(shape)
            .background(Color(callout.color))
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        Text(
            callout.text, color = Color.White, style = Reading.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
            maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
    }
}

internal const val LEAVE_MS = 200
