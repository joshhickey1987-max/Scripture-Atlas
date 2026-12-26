package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

internal enum class HistoryTrack(val label: String, val tint: Color) {
    EVENTS("Events", Color(0xFFF1C989)),
    RULERS("Rulers", Color(0xFF8DC0D0)),
    EMPIRES("Empires", Color(0xFF9BC69B)),
    PEOPLE("People", Color(0xFFE4A695)),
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
internal fun TimelineStudio(
    bible: Scripture,
    open: (Address) -> Unit,
    navigate: (String) -> Unit,
    initialQuery: String
) {
    val initialBookId = remember(initialQuery) {
        if (initialQuery.startsWith("book:")) initialQuery.removePrefix("book:").toIntOrNull() else null
    }
    val initialSearchText = remember(initialQuery) {
        if (initialQuery.startsWith("book:")) "" else initialQuery
    }
    var viewMode by rememberSaveable(initialQuery) {
        mutableStateOf(if (initialSearchText.isNotBlank()) "Events" else "Books")
    }
    var selectedEraName by rememberSaveable(initialQuery) {
        mutableStateOf(initialBookId?.let { bookChronology(it)?.era?.name } ?: "ALL")
    }
    var selectedBookId by rememberSaveable(initialQuery) {
        mutableStateOf(initialBookId)
    }

    var year by rememberSaveable { mutableIntStateOf(-699) }
    var focus by rememberSaveable(initialQuery) {
        mutableFloatStateOf(
            historyEvents.firstOrNull {
                initialSearchText.isNotBlank() &&
                    (it.person.equals(initialSearchText, true) || it.name.contains(initialSearchText, true))
            }?.start?.toFloat() ?: -200f
        )
    }
    var span by rememberSaveable { mutableFloatStateOf(1100f) }
    var filter by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable(initialQuery) { mutableStateOf(initialSearchText) }
    var bce by rememberSaveable { mutableStateOf(false) }
    var jump by rememberSaveable { mutableStateOf("") }
    var chartVisible by rememberSaveable { mutableStateOf(true) }
    var selectedEventName by rememberSaveable { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val uri = LocalUriHandler.current

    val activeEvents = remember(query, filter, year) {
        val q = query.trim()
        historyEvents.filter { e ->
            (q.isEmpty() || e.name.contains(q, true) || e.description.contains(q, true) ||
                e.person?.contains(q, true) == true) && when (filter) {
                "Undated" -> e.start == null
                "Time Machine" -> historicalOverlap(e.start, e.end, year, year)
                "All" -> true
                else -> e.track.label == filter
            }
        }
    }

    val trackRows = HistoryTrack.entries.filter { track -> activeEvents.any { it.start != null && it.track == track } }
    val records = trackRows.associateWith { track ->
        activeEvents.filter {
            it.track == track && historicalOverlap(
                it.start, it.end,
                (focus - span / 2).toInt(), (focus + span / 2).toInt()
            )
        }
    }
    val hasVisibleRecords = records.values.any { it.isNotEmpty() }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    var width by remember { mutableFloatStateOf(1f) }
    val transform = rememberTransformableState { zoom, pan, _ ->
        focus = (focus - pan.x * span / width.coerceAtLeast(1f)).coerceIn(-1000f, 400f)
        span = (span / zoom).coerceIn(24f, 1500f)
    }
    val selectedEvent = activeEvents.firstOrNull { it.name == selectedEventName }
    LaunchedEffect(selectedEventName) {
        if (viewMode == "Events" && selectedEventName != null && selectedEvent != null) {
            listState.scrollToItem(1)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CenteredHeading("Biblical Timeline")
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = viewMode == "Books",
                    onClick = { viewMode = "Books" },
                    label = { Text("Books in Time (66)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = viewMode == "Events",
                    onClick = { viewMode = "Events" },
                    label = { Text("Events & Overlap") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (viewMode == "Books") {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; selectedBookId = null },
                    label = { Text("Find a Book or Era") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedEraName == "ALL",
                        onClick = { selectedEraName = "ALL" },
                        label = { Text("All 7 Eras") }
                    )
                    BiblicalEra.entries.forEach { era ->
                        FilterChip(
                            selected = selectedEraName == era.name,
                            onClick = { selectedEraName = era.name },
                            label = { Text(era.title) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BookCategory.entries.forEach { category ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(category.color))
                            Text(category.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text(
                    "Each era aligns books by story setting and historical overlap. Tap any book bar to see what happened alongside it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            val selectedEntry = selectedBookId?.let(::bookChronology)
            if (selectedEntry != null) {
                item(key = "selected-book-${selectedEntry.bookId}") {
                    BookInTimeDetailCard(
                        entry = selectedEntry,
                        bible = bible,
                        open = open,
                        navigate = navigate,
                        onSelectBook = { nextId ->
                            selectedBookId = nextId
                            bookChronology(nextId)?.era?.name?.let { eraName ->
                                if (selectedEraName != "ALL") selectedEraName = eraName
                            }
                        },
                        onClose = { selectedBookId = null }
                    )
                }
            }

            val q = query.trim()
            val visibleEras = BiblicalEra.entries.filter { era ->
                selectedEraName == "ALL" || selectedEraName == era.name
            }
            visibleEras.forEach { era ->
                val eraBooks = bookChronologies.filter { entry ->
                    entry.era == era && (q.isEmpty() ||
                        bible.books[entry.bookId - 1].name.contains(q, true) ||
                        entry.settingLabel.contains(q, true) ||
                        entry.summary.contains(q, true) ||
                        era.title.contains(q, true))
                }
                if (eraBooks.isNotEmpty()) {
                    item(key = "era-${era.name}") {
                        EraAlignmentBoard(
                            era = era,
                            entries = eraBooks,
                            bible = bible,
                            selectedBookId = selectedBookId,
                            onSelect = { id ->
                                keyboard?.hide()
                                selectedBookId = if (selectedBookId == id) null else id
                                scope.launch { listState.animateScrollToItem(1) }
                            }
                        )
                    }
                }
            }
        } else {
            item {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("All", "Time Machine", "Undated") + HistoryTrack.entries.map { it.label }).forEach {
                        FilterChip(filter == it, { filter = it; selectedEventName = null }, label = { Text(it) })
                    }
                }
                OutlinedTextField(
                    query, { query = it }, label = { Text("Search Events, Rulers, or People") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        jump, { jump = it.filter(Char::isDigit).take(4) }, label = { Text("Year") },
                        modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    FilterChip(
                        bce, { bce = !bce }, label = { Text(if (bce) "BCE" else "CE") },
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((label, date) in listOf("Monarchy" to -960, "Assyria" to -700, "Babylonian Exile" to -585, "First Century" to 50)) {
                        OutlinedButton(onClick = {
                            year = date; focus = date.toFloat(); span = 150f
                            filter = "All"; query = ""; selectedEventName = null
                            keyboard?.hide()
                        }) { Text(label) }
                    }
                    val target = timelineYear(jump, bce)
                    Button(enabled = target != null, onClick = {
                        target?.let {
                            year = it; focus = it.toFloat(); span = 130f
                            query = ""
                            if (filter != "Time Machine") filter = "All"
                            selectedEventName = null
                            keyboard?.hide()
                        }
                    }) { Text("Go to Year") }
                }
                if (filter == "Time Machine") {
                    Text("Time Machine · " + yearLabel(year), style = MaterialTheme.typography.titleMedium)
                    Slider(year.toFloat(), { year = it.toInt(); focus = it; selectedEventName = null }, valueRange = -999f..400f)
                }
                if (trackRows.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            trackRows.forEach { track ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(track.tint))
                                    Text(track.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        TextButton(onClick = { chartVisible = !chartVisible }) {
                            Text(if (chartVisible) "Hide Chart" else "Show Chart")
                        }
                    }
                }
                if (chartVisible && hasVisibleRecords) {
                    Text(
                        "Drag left or right to scrub through history. Tap any labeled bar for details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val widthPixels = with(density) { maxWidth.toPx() }
                        SideEffect { width = widthPixels }
                        val tapMargin = span * 26f / maxWidth.value.coerceAtLeast(1f)
                        val rows = trackRows.flatMap { track ->
                            packTimelineLanes(records.getValue(track), 2 * tapMargin).mapIndexed { index, lane ->
                                (if (index == 0) track else null) to lane
                            }
                        }
                        val headerDp = 34f
                        val laneDp = 54f
                        val chartHeight = (headerDp + rows.size * laneDp + 8f).dp
                        val chartDescription = "Interactive historical overlap chart showing ${rows.sumOf { it.second.size }} dated records around ${yearLabel(focus.toInt())}. Choose any record from the list below for accessible details."
                        Canvas(
                            Modifier.fillMaxWidth().height(chartHeight)
                                .clip(MaterialTheme.shapes.large)
                                .background(atlasInk)
                                .semantics { contentDescription = chartDescription }
                                .pointerInput(rows, focus, span, tapMargin) {
                                    detectTapGestures { tap ->
                                        val y = tap.y / 1.dp.toPx()
                                        val row = ((y - headerDp) / laneDp).toInt().takeIf { y >= headerDp }
                                        val date = focus + (tap.x / size.width - .5f) * span
                                        val record = row?.let { rows.getOrNull(it)?.second }?.firstOrNull {
                                            date >= it.start!! - tapMargin && date <= it.end!! + tapMargin
                                        }
                                        if (record != null) {
                                            selectedEventName = record.name
                                            keyboard?.hide()
                                        }
                                    }
                                }
                                .transformable(transform, canPan = { abs(it.x) > abs(it.y) })
                        ) {
                            fun x(date: Int) = ((date - focus) / span + .5f) * size.width
                            val headerPx = headerDp.dp.toPx()
                            val lanePx = laneDp.dp.toPx()

                            // Top axis bar
                            drawRect(Color(0xFF1A2B3C), topLeft = Offset.Zero, size = Size(size.width, headerPx))
                            val step = when {
                                span >= 650f -> 200
                                span >= 260f -> 100
                                span >= 110f -> 50
                                else -> 20
                            }
                            val ticks = (-1200..600 step step).filter { x(it) in 0f..size.width }
                            var labelRight = 0f
                            for (tick in ticks) {
                                val tickX = x(tick)
                                drawLine(atlasGold.copy(alpha = .18f), Offset(tickX, headerPx), Offset(tickX, size.height))
                                val label = measurer.measure(
                                    yearLabel(tick),
                                    TextStyle(color = atlasIvory, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                )
                                val left = tickX - label.size.width / 2f
                                if (left >= labelRight && left + label.size.width <= size.width - 4.dp.toPx()) {
                                    drawText(label, topLeft = Offset(left, (headerPx - label.size.height) / 2f))
                                    labelRight = left + label.size.width + 8.dp.toPx()
                                }
                            }

                            for ((index, row) in rows.withIndex()) {
                                val (track, lane) = row
                                val topY = headerPx + index * lanePx
                                if (index % 2 == 1) {
                                    drawRect(
                                        Color.White.copy(alpha = 0.04f),
                                        topLeft = Offset(0f, topY),
                                        size = Size(size.width, lanePx)
                                    )
                                }
                                if (track != null) {
                                    val tag = measurer.measure(
                                        track.label.uppercase(),
                                        TextStyle(color = track.tint.copy(alpha = 0.9f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                    )
                                    drawText(tag, topLeft = Offset(8.dp.toPx(), topY + 4.dp.toPx()))
                                }
                                val barY = topY + 20.dp.toPx()
                                val barHeight = 22.dp.toPx()
                                for (record in lane) {
                                    val leftRaw = x(record.start!!)
                                    val rightRaw = x(record.end!!)
                                    if (rightRaw < -12f || leftRaw > size.width + 12f) continue
                                    val barLeft = leftRaw.coerceAtLeast(4.dp.toPx())
                                    val barRight = maxOf(rightRaw.coerceAtMost(size.width - 4.dp.toPx()), barLeft + 12.dp.toPx())
                                    val isSelected = record.name == selectedEventName
                                    val fillColor = if (isSelected) Color.White else record.track.tint
                                    drawRoundRect(
                                        color = fillColor,
                                        topLeft = Offset(barLeft, barY),
                                        size = Size(barRight - barLeft, barHeight),
                                        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                                    )
                                    val labelStyle = TextStyle(
                                        color = if (isSelected || (barRight - barLeft) >= 72.dp.toPx()) atlasInk else atlasIvory,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val measured = measurer.measure(
                                        record.name,
                                        style = labelStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        constraints = androidx.compose.ui.unit.Constraints(
                                            maxWidth = (size.width * 0.55f).toInt().coerceAtLeast(40)
                                        )
                                    )
                                    val insideWidth = barRight - barLeft - 12.dp.toPx()
                                    val textY = barY + (barHeight - measured.size.height) / 2f
                                    if (insideWidth >= 56.dp.toPx()) {
                                        val fit = measurer.measure(
                                            record.name,
                                            style = TextStyle(color = atlasInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            constraints = androidx.compose.ui.unit.Constraints(maxWidth = insideWidth.toInt())
                                        )
                                        drawText(fit, topLeft = Offset(barLeft + 6.dp.toPx(), barY + (barHeight - fit.size.height) / 2f))
                                    } else {
                                        val besideX = barRight + 6.dp.toPx()
                                        if (besideX + measured.size.width <= size.width - 4.dp.toPx()) {
                                            drawText(measured, topLeft = Offset(besideX, textY))
                                        } else {
                                            val beforeX = (barLeft - measured.size.width - 6.dp.toPx()).coerceAtLeast(4.dp.toPx())
                                            drawText(measured, topLeft = Offset(beforeX, textY))
                                        }
                                    }
                                }
                            }
                            if (filter == "Time Machine" && x(year) in 0f..size.width) {
                                drawLine(Color.White, Offset(x(year), headerPx), Offset(x(year), size.height), 1.5.dp.toPx())
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { focus = (focus - span / 3).coerceAtLeast(-1000f) }) { Text("‹ Earlier") }
                        OutlinedButton(onClick = { focus = (focus + span / 3).coerceAtMost(400f) }) { Text("Later ›") }
                        TextButton(onClick = { span = (span / 1.6f).coerceAtLeast(24f) }) { Text("Zoom In") }
                        TextButton(onClick = { span = (span * 1.6f).coerceAtMost(1500f) }) { Text("Zoom Out") }
                        TextButton(onClick = {
                            focus = -200f; span = 1100f; year = -699; selectedEventName = null
                            filter = "All"; query = ""; jump = ""; bce = false
                        }) { Text("Reset") }
                    }
                }
                if (chartVisible && trackRows.isNotEmpty() && !hasVisibleRecords) {
                    TextButton(onClick = { focus = activeEvents.firstNotNullOf { it.start }.toFloat() }) {
                        Text("Center on Matching Dates")
                    }
                }
                if (activeEvents.isEmpty()) Text("No installed records match this selection.")
            }

            selectedEvent?.let {
                item(key = "selected-event") {
                    TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("↑ Back to Timeline Chart") }
                    HistoricalCard(it, bible, open, navigate) { source -> uri.openUri(source) }
                }
            }

            val groupedEvents = activeEvents
                .sortedWith(compareBy<HistoryEvent> { it.start ?: Int.MAX_VALUE }.thenBy { it.name })
                .filterNot { it == selectedEvent }
                .groupBy(::eraForEvent)

            BiblicalEra.entries.forEach { era ->
                val eraItems = groupedEvents[era].orEmpty()
                if (eraItems.isNotEmpty()) {
                    item(key = "event-era-${era.name}") {
                        Text(
                            era.title + " · " + era.spanLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(eraItems, key = { it.name }) { record ->
                        Surface(
                            onClick = {
                                selectedEventName = record.name
                                record.start?.let { focus = it.toFloat() }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(Modifier.size(9.dp).clip(CircleShape).background(record.track.tint))
                                    Text(
                                        record.date(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "· " + record.track.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(record.name, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                                Text(
                                    record.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EraAlignmentBoard(
    era: BiblicalEra,
    entries: List<BookChronology>,
    bible: Scripture,
    selectedBookId: Int?,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    era.title,
                    fontFamily = FontFamily.Serif,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        era.spanLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                era.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entries.forEach { entry ->
                    val book = bible.books[entry.bookId - 1]
                    val isSelected = selectedBookId == entry.bookId
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                else Color.Transparent
                            )
                            .clickable(role = Role.Button) { onSelect(entry.bookId) }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                book.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                entry.settingLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        ) {
                            val barStartFraction = entry.barStart.coerceIn(0f, 0.9f)
                            val barWidthFraction = (entry.barEnd - entry.barStart).coerceIn(0.10f, 1f - barStartFraction)
                            Box(
                                Modifier
                                    .offset(x = maxWidth * barStartFraction)
                                    .width(maxWidth * barWidthFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(entry.category.color)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookInTimeDetailCard(
    entry: BookChronology,
    bible: Scripture,
    open: (Address) -> Unit,
    navigate: (String) -> Unit,
    onSelectBook: (Int) -> Unit,
    onClose: () -> Unit
) {
    val book = bible.books[entry.bookId - 1]
    val relatedEvents = remember(entry.bookId) {
        historyEvents.filter { ev ->
            ev.passages.any { bible.parser.parse(it)?.book == entry.bookId }
        }
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = atlasInk,
        contentColor = atlasIvory,
        border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.7f))
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.era.title + " · " + entry.category.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = atlasGold
                )
                TextButton(onClick = onClose, colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)) {
                    Text("Close")
                }
            }
            Text(book.name, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.headlineMedium, color = atlasIvory)
            Text(entry.settingLabel, style = MaterialTheme.typography.labelLarge, color = entry.category.color)
            Text(entry.summary, style = MaterialTheme.typography.bodyMedium, color = atlasIvory)
            if (entry.alongside.isNotEmpty()) {
                Text("Happening Alongside", style = MaterialTheme.typography.labelLarge, color = atlasGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entry.alongside.forEach { otherId ->
                        val otherName = bible.books[otherId - 1].name
                        OutlinedButton(
                            onClick = { onSelectBook(otherId) },
                            border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                        ) {
                            Text(otherName)
                        }
                    }
                }
            }
            if (relatedEvents.isNotEmpty()) {
                Text("Key Events Linked to " + book.name, style = MaterialTheme.typography.labelLarge, color = atlasGold)
                relatedEvents.take(3).forEach { ev ->
                    Text("• " + ev.name + " (" + ev.date() + ")", style = MaterialTheme.typography.bodySmall, color = atlasIvory.copy(alpha = 0.9f))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { open(Address(entry.bookId, 1, 1)) },
                    colors = ButtonDefaults.buttonColors(containerColor = atlasGold, contentColor = atlasInk)
                ) { Text("Read " + book.name) }
                entry.place?.let { place ->
                    OutlinedButton(
                        onClick = { navigate("Biblical Atlas/" + place) },
                        border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                    ) { Text("View on Map") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoricalCard(
    event: HistoryEvent,
    bible: Scripture,
    open: (Address) -> Unit,
    navigate: (String) -> Unit,
    source: (String) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(event.date() + " · " + event.dating, style = MaterialTheme.typography.labelMedium)
            CenteredHeading(event.name)
            Text(event.description, Modifier.padding(vertical = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (passage in event.passages) bible.resolve(passage)?.let { address ->
                    OutlinedButton(onClick = { open(address) }) { Text(passage) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                event.place?.let { place ->
                    TextButton(onClick = { navigate("Biblical Atlas/" + place) }) { Text("View on Map") }
                }
                event.person?.let { person ->
                    TextButton(onClick = { navigate("People/" + person) }) { Text("View " + person) }
                }
                event.source?.let {
                    TextButton(onClick = { source(it) }) { Text("Historical Source") }
                }
            }
            val contemporaries = event.start?.let { start ->
                historyEvents.filter { it != event && historicalOverlap(it.start, it.end, start, event.end ?: start) }
            }.orEmpty()
            if (contemporaries.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("What else was happening?", style = MaterialTheme.typography.titleMedium)
                for (record in contemporaries) Text("• " + record.name + " (" + record.date() + ")", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
