package com.scriptureatlas.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch

internal enum class HistoryTrack(val label: String, val tint: Color) {
    EVENTS("Events", Color(0xFFF1C989)), RULERS("Rulers", Color(0xFF8DC0D0)),
    EMPIRES("Empires", Color(0xFF9BC69B)), PEOPLE("People", Color(0xFFE4A695)),
    JOURNEYS("Journeys", Color(0xFFC6B3E2))
}

internal fun historicalOverlap(start: Int?, end: Int?, from: Int, to: Int): Boolean =
    start != null && end != null && from <= to && start <= to && end >= from

internal fun timelineYear(input: String, bce: Boolean): Int? =
    input.trim().toIntOrNull()?.takeIf { it in 1..(if (bce) 1000 else 400) }
        ?.let { if (bce) 1 - it else it }

internal fun packTimelineLanes(records: List<HistoryEvent>, gapYears: Float): List<List<HistoryEvent>> {
    val lanes = mutableListOf<MutableList<HistoryEvent>>()
    val dated = records.filter { it.start != null && it.end != null }.sortedBy { it.start }
    for (record in dated) {
        val available = lanes.firstOrNull { record.start!! > it.last().end!! + gapYears }
        if (available != null) available.add(record) else lanes.add(mutableListOf(record))
    }
    return lanes
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun TimelineStudio(bible: Scripture, open: (Address) -> Unit, navigate: (String) -> Unit, initialQuery: String) {
    var year by rememberSaveable { mutableIntStateOf(-699) }
    var focus by rememberSaveable { mutableFloatStateOf(historyEvents.firstOrNull { it.person == initialQuery }?.start?.toFloat() ?: -200f) }
    var span by rememberSaveable { mutableFloatStateOf(1100f) }
    var filter by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var bce by rememberSaveable { mutableStateOf(false) }
    var jump by rememberSaveable { mutableStateOf("") }
    var chartVisible by rememberSaveable { mutableStateOf(true) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val uri = LocalUriHandler.current
    val active = historyEvents.filter { e ->
        e.name.contains(query.trim(), true) && when (filter) {
            "Undated" -> e.start == null
            "Time Machine" -> historicalOverlap(e.start, e.end, year, year)
            "All" -> true
            else -> e.track.label == filter
        }
    }
    val trackRows = HistoryTrack.entries.filter { track -> active.any { it.start != null && it.track == track } }
    val records = trackRows.associateWith { track ->
        active.filter { it.track == track && historicalOverlap(it.start, it.end,
            (focus - span / 2).toInt(), (focus + span / 2).toInt()) }
    }
    val hasVisibleRecords = records.values.any { it.isNotEmpty() }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    var width by remember { mutableFloatStateOf(1f) }
    val transform = rememberTransformableState { zoom, pan, _ ->
        focus = (focus - pan.x * span / width.coerceAtLeast(1f)).coerceIn(-1000f, 400f)
        span = (span / zoom).coerceIn(24f, 1500f)
    }
    val event = active.firstOrNull { it.name == selected }
    LaunchedEffect(selected) {
        if (selected != null && event != null) listState.scrollToItem(1)
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            CenteredHeading("Biblical Timeline")
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("All", "Time Machine", "Undated") + HistoryTrack.entries.map { it.label }).forEach {
                    FilterChip(filter == it, { filter = it; selected = null }, label = { Text(it) })
                }
            }
            OutlinedTextField(query, { query = it }, label = { Text("Search Timeline") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(jump, { jump = it.filter(Char::isDigit).take(4) }, label = { Text("Year") },
                    modifier = Modifier.weight(1f), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                FilterChip(bce, { bce = !bce }, label = { Text(if (bce) "BCE" else "CE") },
                    modifier = Modifier.padding(top = 8.dp))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, date) in listOf("First Century" to 50, "Babylonian Exile" to -585)) {
                    OutlinedButton(onClick = {
                        year = date; focus = date.toFloat(); span = 130f
                        filter = "All"; query = ""; selected = null
                        keyboard?.hide()
                    }) { Text(label) }
                }
                val target = timelineYear(jump, bce)
                Button(enabled = target != null, onClick = {
                    target?.let {
                        year = it; focus = it.toFloat(); span = 130f
                        query = ""
                        if (filter != "Time Machine") filter = "All"
                        selected = null
                        keyboard?.hide()
                    }
                }) { Text("Go to Year") }
            }
            if (filter == "Time Machine") {
                Text(yearLabel(year), style = MaterialTheme.typography.titleMedium)
                Slider(year.toFloat(), { year = it.toInt(); focus = it; selected = null }, valueRange = -999f..400f)
            }
            if (trackRows.isNotEmpty()) {
                TextButton(onClick = { chartVisible = !chartVisible }) {
                    Text(if (chartVisible) "Hide Timeline Chart" else "Show Timeline Chart")
                }
            }
            if (chartVisible && hasVisibleRecords) {
                Text("Drag left or right to move through time. Tap a marker or choose a record below.",
                    style = MaterialTheme.typography.bodyMedium)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val widthPixels = with(density) { maxWidth.toPx() }
                    SideEffect { width = widthPixels }
                    val tapMargin = span * 24f / maxWidth.value.coerceAtLeast(1f)
                    val rows = trackRows.flatMap { track ->
                        packTimelineLanes(records.getValue(track), 2 * tapMargin).mapIndexed { index, lane ->
                            (if (index == 0) track else null) to lane
                        }
                    }
                    val chartHeight = (32 + rows.size * 48).dp
                    Canvas(Modifier.fillMaxWidth().height(chartHeight).clip(MaterialTheme.shapes.large).background(atlasInk)
                        .pointerInput(rows, focus, span, tapMargin) {
                            detectTapGestures { tap ->
                                val y = tap.y / 1.dp.toPx()
                                val row = ((y - 32f) / 48f).toInt().takeIf { y >= 32f }
                                val date = focus + (tap.x / size.width - .5f) * span
                                val record = row?.let { rows.getOrNull(it)?.second }?.firstOrNull {
                                    date >= it.start!! - tapMargin && date <= it.end!! + tapMargin
                                }
                                if (record != null) {
                                    selected = record.name
                                    keyboard?.hide()
                                }
                            }
                        }.transformable(transform, canPan = { abs(it.x) > abs(it.y) })) {
                        fun x(date: Int) = ((date - focus) / span + .5f) * size.width
                        val step = if (span >= 420f) 200 else if (span >= 100f) 50 else 10
                        val ticks = (-1200..600 step step).filter { x(it) in 0f..size.width }
                        var labelRight = 0f
                        for (tick in ticks) {
                            val tickX = x(tick)
                            drawLine(atlasGold.copy(alpha = .23f), Offset(tickX, 26.dp.toPx()), Offset(tickX, size.height))
                            val label = measurer.measure(yearLabel(tick), TextStyle(color = atlasIvory, fontSize = 9.sp))
                            val left = tickX - label.size.width / 2f
                            if (left >= labelRight && left + label.size.width <= size.width) {
                                drawText(label, topLeft = Offset(left, 7.dp.toPx()))
                                labelRight = left + label.size.width + 6.dp.toPx()
                            }
                        }
                        for ((index, row) in rows.withIndex()) {
                            val (track, lane) = row
                            val y = (32 + index * 48).dp.toPx()
                            if (track != null) {
                                drawText(measurer.measure(track.label, TextStyle(color = track.tint, fontSize = 11.sp)),
                                    topLeft = Offset(10.dp.toPx(), y + 3.dp.toPx()))
                            }
                            val lineY = y + 27.dp.toPx()
                            for (record in lane) {
                                val left = x(record.start!!)
                                val right = x(record.end!!)
                                if (right < 0 || left > size.width) continue
                                val tint = if (record.name == selected) Color.White else record.track.tint
                                drawLine(tint, Offset(left.coerceAtLeast(0f), lineY), Offset(right.coerceAtMost(size.width), lineY),
                                    strokeWidth = 5.dp.toPx())
                                if (left in 0f..size.width) drawCircle(tint, 6.dp.toPx(), Offset(left, lineY))
                            }
                        }
                        if (filter == "Time Machine" && x(year) in 0f..size.width) {
                            drawLine(Color.White, Offset(x(year), 25.dp.toPx()), Offset(x(year), size.height), 1.dp.toPx())
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { focus = (focus - span / 3).coerceAtLeast(-1000f) }) { Text("Earlier") }
                    OutlinedButton(onClick = { focus = (focus + span / 3).coerceAtMost(400f) }) { Text("Later") }
                    TextButton(onClick = { span = (span / 1.6f).coerceAtLeast(24f) }) { Text("Zoom In") }
                    TextButton(onClick = { span = (span * 1.6f).coerceAtMost(1500f) }) { Text("Zoom Out") }
                    TextButton(onClick = { focus = -200f; span = 1100f; year = -699; selected = null; filter = "All"; query = ""; jump = ""; bce = false }) { Text("Reset View") }
                }
            }
            if (chartVisible && trackRows.isNotEmpty() && !hasVisibleRecords) {
                TextButton(onClick = { focus = active.firstNotNullOf { it.start }.toFloat() }) { Text("Show Matching Dates") }
            }
            if (active.isEmpty()) Text("No installed records match this selection.")
        }
        event?.let { item {
            TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("Back to Timeline") }
            HistoricalCard(it, bible, open, navigate) { source -> uri.openUri(source) }
        } }
        items(active.sortedBy { it.start ?: Int.MAX_VALUE }.filterNot { it == event }, key = { it.name }) { record ->
            Entry(record.name, record.date() + " · " + record.track.label) {
                selected = record.name
                record.start?.let { focus = it.toFloat() }
            }
        }
    }
}

@Composable
private fun HistoricalCard(event: HistoryEvent, bible: Scripture, open: (Address) -> Unit,
                           navigate: (String) -> Unit, source: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(event.date() + " · " + event.dating, style = MaterialTheme.typography.labelMedium)
            CenteredHeading(event.name)
            Text(event.description, Modifier.padding(vertical = 8.dp))
            for (passage in event.passages) bible.resolve(passage)?.let { address ->
                TextButton(onClick = { open(address) }) { Text(passage) }
            }
            event.place?.let { place -> TextButton(onClick = { navigate("Biblical Atlas/" + place) }) { Text("View on Map") } }
            event.person?.let { person -> TextButton(onClick = { navigate("People/" + person) }) { Text("View " + person) } }
            val contemporaries = event.start?.let { start ->
                historyEvents.filter { it != event && historicalOverlap(it.start, it.end, start, event.end ?: start) }
            }.orEmpty()
            if (contemporaries.isNotEmpty()) {
                Text("What else was happening?", style = MaterialTheme.typography.titleMedium)
                for (record in contemporaries) Text(record.name + " · " + record.date())
            }
            event.source?.let { TextButton(onClick = { source(it) }) { Text("Historical Source") } }
        }
    }
}

