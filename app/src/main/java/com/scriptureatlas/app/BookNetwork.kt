package com.scriptureatlas.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
internal fun BookNetwork(books: List<Book>, links: List<Connection>, path: List<Connection>, from: Int, to: Int,
                         choose: (Int) -> Unit) {
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    val transform = rememberTransformableState { change, pan, _ ->
        zoom = (zoom * change).coerceIn(1f, 4f)
        panX = (panX + pan.x).coerceIn(-1100f, 1100f)
        panY = (panY + pan.y).coerceIn(-1100f, 1100f)
    }
    val measurer = rememberTextMeasurer(cacheSize = 66)
    val onChoose by rememberUpdatedState(choose)
    val fromName = books.getOrNull(from - 1)?.name.orEmpty()
    val toName = books.getOrNull(to - 1)?.name.orEmpty()
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        listOf(
            "Old Testament" to Color(0xFFACC3A0),
            "New Testament" to Color(0xFF89BCC6),
            "Selected Path" to atlasGold
        ).forEach { (label, tint) ->
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tint))
                Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
            }
        }
    }
    Canvas(Modifier.fillMaxWidth().height(345.dp).clip(RoundedCornerShape(18.dp)).background(atlasInk)
        .semantics {
            contentDescription = "Circular Scripture connections wheel highlighting path from $fromName to $toName across 66 books. Use the From and To pickers or Connected Books list below for accessible navigation."
        }
        .pointerInput(zoom, panX, panY, books) {
            detectTapGestures { point ->
                val center = Offset(size.width / 2f + panX, size.height / 2f + panY)
                val radius = minOf(size.width, size.height) * .36f * zoom
                val nearest = books.minByOrNull { (point - networkPoint(it.id, center, radius)).getDistanceSquared() }
                if (nearest != null && (point - networkPoint(nearest.id, center, radius)).getDistance() < 26.dp.toPx()) {
                    onChoose(nearest.id)
                }
            }
        }.transformable(transform)) {
        val origin = center + Offset(panX, panY)
        val radius = minOf(size.width, size.height) * .36f * zoom
        drawCircle(atlasGold.copy(alpha = .18f), radius, origin,
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        for (edge in links + path) {
            val start = networkPoint(edge.source, origin, radius)
            val end = networkPoint(edge.target, origin, radius)
            val active = edge in path
            val curve = Path().apply { moveTo(start.x, start.y); quadraticTo(origin.x, origin.y, end.x, end.y) }
            val width = (sqrt(edge.count.toFloat()) / 22f).coerceIn(.6f, 2.8f)
            drawPath(curve, atlasGold.copy(alpha = if (active) .95f else .23f),
                style = androidx.compose.ui.graphics.drawscope.Stroke((if (active) width + 1 else width).dp.toPx()))
        }
        for (book in books) {
            val point = networkPoint(book.id, origin, radius)
            val active = book.id == from || book.id == to
            val color = if (active) atlasGold else if (book.id <= 39) Color(0xFFACC3A0) else Color(0xFF89BCC6)
            drawCircle(color, if (active) 5.dp.toPx() else 2.7.dp.toPx(), point)
            if (zoom >= 1.45f || active || book.id % 4 == 1) {
                val label = measurer.measure(book.abbreviation, TextStyle(color = color, fontSize = if (active) 12.sp else 9.sp))
                val position = networkPoint(book.id, origin, radius + 17.dp.toPx())
                drawText(label, topLeft = position - Offset(label.size.width / 2f, label.size.height / 2f))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = { zoom = (zoom - .4f).coerceAtLeast(1f) }) { Text("Zoom Out") }
        TextButton(onClick = { zoom = (zoom + .4f).coerceAtMost(4f) }) { Text("Zoom In") }
        TextButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }) { Text("Reset View") }
    }
}

private fun networkPoint(id: Int, center: Offset, radius: Float): Offset {
    val angle = (id - 1) * 2 * Math.PI / 66 - Math.PI / 2
    return center + Offset(cos(angle).toFloat() * radius, sin(angle).toFloat() * radius)
}

