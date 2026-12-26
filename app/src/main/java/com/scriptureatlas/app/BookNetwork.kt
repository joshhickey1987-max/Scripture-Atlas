package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val otNodeColor = Color(0xFF9AC2A0)
private val ntNodeColor = Color(0xFF7CB8D4)
private val landmarkBookIds = setOf(1, 2, 9, 19, 23, 27, 39, 40, 44, 45, 58, 66)

/**
 * Places the 39 Old Testament books along the right hemisphere arc (-76°..+76°)
 * and the 27 New Testament books along the left hemisphere arc (+104°..+256°),
 * leaving clean architectural gaps at 12 o'clock and 6 o'clock so Genesis and Revelation
 * never collide and OT↔NT bridges sweep cleanly across the center.
 */
internal fun networkAngleRadians(bookId: Int): Double {
    val deg = if (bookId <= 39) {
        val t = (bookId - 1) / 38.0
        -76.0 + t * 152.0
    } else {
        val t = (bookId - 40) / 26.0
        104.0 + t * 152.0
    }
    return Math.toRadians(deg)
}

internal fun networkPoint(id: Int, center: Offset, radius: Float): Offset {
    val angle = networkAngleRadians(id)
    return center + Offset(cos(angle).toFloat() * radius, sin(angle).toFloat() * radius)
}

@Composable
internal fun BookNetwork(
    books: List<Book>,
    links: List<Connection>,
    path: List<Connection>,
    from: Int,
    to: Int,
    choose: (Int) -> Unit
) {
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    val transform = rememberTransformableState { change, pan, _ ->
        zoom = (zoom * change).coerceIn(1f, 3.5f)
        panX = (panX + pan.x).coerceIn(-600f, 600f)
        panY = (panY + pan.y).coerceIn(-600f, 600f)
    }
    val measurer = rememberTextMeasurer(cacheSize = 80)
    val onChoose by rememberUpdatedState(choose)
    val fromName = books.getOrNull(from - 1)?.name.orEmpty()
    val toName = books.getOrNull(to - 1)?.name.orEmpty()
    val pathBookIds = remember(path, from, to) {
        buildSet {
            add(from)
            add(to)
            path.forEach { add(it.source); add(it.target) }
        }
    }
    val topLinks = remember(links) { links.sortedByDescending { it.count }.take(14) }
    val maxLinkCount = remember(topLinks) { (topLinks.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "Old Testament" to otNodeColor,
                "New Testament" to ntNodeColor,
                "Active Path" to atlasGold
            ).forEach { (label, tint) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(350.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A2C3B), atlasInk)
                    )
                )
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics {
                        contentDescription =
                            "Split-hemisphere Scripture connections wheel showing Old Testament on the right and New Testament on the left, highlighting path from $fromName to $toName."
                    }
                    .pointerInput(zoom, panX, panY, books) {
                        detectTapGestures { tap ->
                            val center = Offset(size.width / 2f + panX, size.height / 2f + panY)
                            val radius = minOf(size.width, size.height) * 0.34f * zoom
                            val nearest = books.minByOrNull { (tap - networkPoint(it.id, center, radius)).getDistanceSquared() }
                            if (nearest != null && (tap - networkPoint(nearest.id, center, radius)).getDistance() < 26.dp.toPx()) {
                                onChoose(nearest.id)
                            }
                        }
                    }
                    .transformable(transform)
            ) {
                val origin = center + Offset(panX, panY)
                val radius = minOf(size.width, size.height) * 0.34f * zoom

                // Subtle dual-arc guide rails (OT right, NT left)
                val arcRectTopLeft = origin - Offset(radius, radius)
                val arcSize = Size(radius * 2f, radius * 2f)
                drawArc(
                    color = otNodeColor.copy(alpha = 0.22f),
                    startAngle = -76f,
                    sweepAngle = 152f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ntNodeColor.copy(alpha = 0.22f),
                    startAngle = 104f,
                    sweepAngle = 152f,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle NT / OT hemisphere labels when unzoomed
                if (zoom < 1.6f) {
                    val otTag = measurer.measure("OT", TextStyle(color = otNodeColor.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    val ntTag = measurer.measure("NT", TextStyle(color = ntNodeColor.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    drawText(otTag, topLeft = origin + Offset(radius * 0.42f - otTag.size.width / 2f, -otTag.size.height / 2f))
                    drawText(ntTag, topLeft = origin + Offset(-radius * 0.42f - ntTag.size.width / 2f, -ntTag.size.height / 2f))
                }

                // Draw top 14 strongest non-path connections cleanly (decluttered)
                for (edge in topLinks) {
                    if (edge in path) continue
                    val start = networkPoint(edge.source, origin, radius)
                    val end = networkPoint(edge.target, origin, radius)
                    val weight = (edge.count.toFloat() / maxLinkCount).coerceIn(0.15f, 1f)
                    val pull = 0.28f
                    val ctrl = Offset(
                        origin.x * (1f - pull) + ((start.x + end.x) / 2f) * pull,
                        origin.y * (1f - pull) + ((start.y + end.y) / 2f) * pull
                    )
                    val curve = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                    }
                    drawPath(
                        curve,
                        color = atlasGold.copy(alpha = 0.10f + weight * 0.24f),
                        style = Stroke(width = (0.8f + weight * 1.6f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw illuminated active path with soft outer glow + sharp golden core
                for (edge in path) {
                    val start = networkPoint(edge.source, origin, radius)
                    val end = networkPoint(edge.target, origin, radius)
                    val ctrl = Offset(
                        origin.x * 0.72f + ((start.x + end.x) / 2f) * 0.28f,
                        origin.y * 0.72f + ((start.y + end.y) / 2f) * 0.28f
                    )
                    val curve = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                    }
                    val width = (sqrt(edge.count.toFloat()) / 20f).coerceIn(2.2f, 4.2f)
                    drawPath(curve, atlasGold.copy(alpha = 0.25f), style = Stroke(width = (width + 5f).dp.toPx(), cap = StrokeCap.Round))
                    drawPath(curve, atlasGold, style = Stroke(width = width.dp.toPx(), cap = StrokeCap.Round))
                }

                // Draw all 66 book nodes
                val placedLabelCenters = mutableListOf<Offset>()
                val activeBooks = books.filter { it.id in pathBookIds }
                val otherBooks = books.filter { it.id !in pathBookIds }

                for (book in otherBooks) {
                    val point = networkPoint(book.id, origin, radius)
                    val color = if (book.id <= 39) otNodeColor else ntNodeColor
                    drawCircle(color.copy(alpha = 0.85f), 2.8.dp.toPx(), point)
                }

                // Draw active path nodes + crisp pill badges first so they always win label placement
                for (book in activeBooks) {
                    val point = networkPoint(book.id, origin, radius)
                    val isEndpoint = book.id == from || book.id == to
                    val nodeColor = if (book.id == to) atlasTerracotta else atlasGold
                    drawCircle(nodeColor.copy(alpha = 0.30f), (if (isEndpoint) 10.dp else 7.dp).toPx(), point)
                    drawCircle(atlasIvory, (if (isEndpoint) 6.dp else 4.5.dp).toPx(), point)
                    drawCircle(nodeColor, (if (isEndpoint) 4.2.dp else 3.dp).toPx(), point)

                    val labelLayout = measurer.measure(
                        book.abbreviation,
                        TextStyle(color = atlasInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    val radialPos = networkPoint(book.id, origin, radius + 24.dp.toPx())
                    val padH = 5.dp.toPx()
                    val padV = 2.dp.toPx()
                    val boxW = labelLayout.size.width + padH * 2
                    val boxH = labelLayout.size.height + padV * 2
                    val topLeft = radialPos - Offset(boxW / 2f, boxH / 2f)
                    drawRoundRect(
                        color = if (book.id == to) Color(0xFFE7A287) else atlasGold,
                        topLeft = topLeft,
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawText(labelLayout, topLeft = topLeft + Offset(padH, padV))
                    placedLabelCenters.add(radialPos)
                }

                // Draw landmark (or zoomed) labels with strict collision avoidance so text NEVER overlaps
                val minGapPx = 30.dp.toPx()
                for (book in otherBooks) {
                    val showCandidate = book.id in landmarkBookIds || zoom >= 1.8f
                    if (!showCandidate) continue
                    val labelPos = networkPoint(book.id, origin, radius + 19.dp.toPx())
                    if (placedLabelCenters.any { (it - labelPos).getDistance() < minGapPx }) continue
                    val color = if (book.id <= 39) otNodeColor else ntNodeColor
                    val labelLayout = measurer.measure(
                        book.abbreviation,
                        TextStyle(color = color.copy(alpha = 0.88f), fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                    )
                    drawText(labelLayout, topLeft = labelPos - Offset(labelLayout.size.width / 2f, labelLayout.size.height / 2f))
                    placedLabelCenters.add(labelPos)
                }
            }

            // Subtle tap hint top-left
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = atlasInk.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.25f))
            ) {
                Text(
                    "Tap any book on ring to inspect",
                    color = atlasIvory.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Floating compact zoom controls matching the Atlas style
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                shape = RoundedCornerShape(12.dp),
                color = atlasInk.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.45f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(
                        enabled = zoom < 3.5f,
                        onClick = { zoom = (zoom + 0.5f).coerceAtMost(3.5f) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasGold, disabledContentColor = atlasGold.copy(alpha = 0.35f))
                    ) { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                    HorizontalDivider(Modifier.width(24.dp), color = atlasGold.copy(alpha = 0.25f))
                    TextButton(
                        enabled = zoom > 1f,
                        onClick = { zoom = (zoom - 0.5f).coerceAtLeast(1f) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasGold, disabledContentColor = atlasGold.copy(alpha = 0.35f))
                    ) { Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                    HorizontalDivider(Modifier.width(24.dp), color = atlasGold.copy(alpha = 0.25f))
                    TextButton(
                        onClick = { zoom = 1f; panX = 0f; panY = 0f },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasIvory)
                    ) { Text("Reset", fontSize = 10.sp) }
                }
            }
        }
    }
}
