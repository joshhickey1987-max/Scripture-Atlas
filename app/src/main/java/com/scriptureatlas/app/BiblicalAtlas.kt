package com.scriptureatlas.app

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

internal data class AtlasPlace(
    val id: String,
    val name: String,
    val modern: String,
    val coordinate: Offset,
    val alternatives: Int,
    val slug: String,
    val refs: List<Address>,
    val approximate: Boolean,
    val possible: Boolean
)

internal data class AtlasContent(val places: List<AtlasPlace>, val land: List<List<List<Offset>>>) {
    companion object {
        @Volatile private var cached: AtlasContent? = null

        fun load(context: Context): AtlasContent {
            cached?.let { return it }
            val root = JSONObject(context.assets.open("atlas.json").bufferedReader().use { it.readText() })
            val places = root.getJSONArray("places").read { i ->
                val entry = getJSONObject(i)
                AtlasPlace(
                    entry.getString("id"), entry.getString("name"), entry.getString("modern"),
                    Offset(entry.getDouble("lon").toFloat(), entry.getDouble("lat").toFloat()),
                    entry.getInt("alternatives"), entry.getString("slug"),
                    entry.getJSONArray("refs").read { index ->
                        val verse = getJSONArray(index)
                        Address(verse.getInt(0), verse.getInt(1), verse.getInt(2))
                    }, entry.getBoolean("approximate"), entry.getBoolean("possible")
                )
            }
            val land = root.getJSONArray("land").read { index ->
                getJSONArray(index).read { ring ->
                    getJSONArray(ring).read { point ->
                        val value = getJSONArray(point)
                        Offset(value.getDouble(0).toFloat(), value.getDouble(1).toFloat())
                    }
                }
            }
            return AtlasContent(places, land).also { cached = it }
        }
    }
}

private fun <T> JSONArray.read(value: JSONArray.(Int) -> T) = List(length()) { value(it) }

internal fun atlasPoint(coordinate: Offset, focus: Offset, viewport: Size, zoom: Float): Offset {
    val scale = atlasScale(viewport, zoom)
    return Offset(
        viewport.width / 2f + (coordinate.x - focus.x) * scale * .84f,
        viewport.height / 2f - (coordinate.y - focus.y) * scale
    )
}

internal fun atlasScale(viewport: Size, zoom: Float): Float =
    minOf(viewport.width / 59f, viewport.height / 38f) * zoom

internal data class JourneyStop(val name: String, val passage: String)
internal data class AtlasJourney(val id: String, val title: String, val stops: List<JourneyStop>)

internal val atlasJourneys = listOf(
    AtlasJourney("journey", "Paul in Macedonia and Greece", listOf(
        JourneyStop("Troas", "Acts 16:8"), JourneyStop("Neapolis", "Acts 16:11"),
        JourneyStop("Philippi", "Acts 16:12"), JourneyStop("Thessalonica", "Acts 17:1"),
        JourneyStop("Berea", "Acts 17:10"), JourneyStop("Athens", "Acts 17:15"), JourneyStop("Corinth", "Acts 18:1")
    )),
    AtlasJourney("journey-cyprus", "Paul and Barnabas in Cyprus", listOf(
        JourneyStop("Antioch 1", "Acts 13:1"), JourneyStop("Seleucia", "Acts 13:4"),
        JourneyStop("Salamis", "Acts 13:5"), JourneyStop("Paphos", "Acts 13:6"), JourneyStop("Perga", "Acts 13:13")
    )),
    AtlasJourney("journey-rome", "Paul’s Voyage to Rome", listOf(
        JourneyStop("Malta", "Acts 28:1"), JourneyStop("Puteoli", "Acts 28:13"), JourneyStop("Rome", "Acts 28:16")
    )),
    AtlasJourney("journey-peter", "Peter Visits Joppa and Caesarea", listOf(
        JourneyStop("Joppa", "Acts 9:38"), JourneyStop("Caesarea", "Acts 10:24")
    )),
    AtlasJourney("journey-childhood", "Jesus’ Early Years", listOf(
        JourneyStop("Nazareth", "Luke 2:4"), JourneyStop("Bethlehem 1", "Luke 2:4"),
        JourneyStop("Jerusalem", "Luke 2:22"), JourneyStop("Nazareth", "Luke 2:39")
    ))
)

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun BiblicalAtlas(bible: Scripture, destination: String?, open: (Address) -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("atlas_places", 0) }
    var data by remember { mutableStateOf<AtlasContent?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(context) {
        val content = withContext(Dispatchers.IO) {
            try { AtlasContent.load(context) } catch (_: java.io.IOException) { null } catch (_: org.json.JSONException) { null }
        }
        data = content
        failed = content == null
    }
    var layer by rememberSaveable {
        mutableStateOf(
            AtlasLayer.entries.find { it.name == prefs.getString("layer", null) } ?: AtlasLayer.HYBRID
        )
    }
    var parchmentBlend by rememberSaveable { mutableFloatStateOf(0.22f) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var journeyId by rememberSaveable { mutableStateOf(atlasJourneys.firstOrNull { it.id == destination }?.id) }
    var journeyMenu by remember { mutableStateOf(false) }
    var touring by rememberSaveable { mutableStateOf(false) }
    val route = atlasJourneys.firstOrNull { it.id == journeyId }
    val journey = route != null
    val stops = route?.stops.orEmpty()
    var stop by rememberSaveable { mutableIntStateOf(0) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(prefs.getStringSet("saved", emptySet()).orEmpty().toSet()) }
    var lon by rememberSaveable { mutableFloatStateOf(22.5f) }
    var lat by rememberSaveable { mutableFloatStateOf(33.5f) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var viewport by remember { mutableStateOf(Size(1f, 1f)) }
    var clusterIds by remember { mutableStateOf(emptyList<String>()) }
    var tileVersion by remember { mutableIntStateOf(0) }
    var tilesOffline by remember { mutableStateOf(false) }
    val places = data?.places.orEmpty()

    fun select(place: AtlasPlace, level: Float = 5f) {
        keyboard?.hide()
        clusterIds = emptyList()
        selectedId = place.id
        lon = place.coordinate.x
        lat = place.coordinate.y
        zoom = level
    }

    LaunchedEffect(data, destination) {
        if (selectedId == null && destination != null) {
            places.firstOrNull { it.name.equals(stops.firstOrNull()?.name ?: destination, true) }
                ?.let { select(it) }
        }
    }

    // Animated stop-to-stop fly-through when Tour is playing
    LaunchedEffect(touring, journeyId, places) {
        if (!touring || stops.isEmpty() || places.isEmpty()) return@LaunchedEffect
        while (touring) {
            val currentStop = stops[stop.coerceIn(stops.indices)]
            places.firstOrNull { it.name == currentStop.name }?.let { target ->
                selectedId = target.id
                clusterIds = emptyList()
                val startLon = lon
                val startLat = lat
                val startZoom = zoom
                val endZoom = 6f
                val steps = 16
                for (frame in 1..steps) {
                    val t = frame / steps.toFloat()
                    val ease = t * t * (3f - 2f * t)
                    lon = startLon + (target.coordinate.x - startLon) * ease
                    lat = startLat + (target.coordinate.y - startLat) * ease
                    zoom = startZoom + (endZoom - startZoom) * ease
                    delay(28)
                }
            }
            delay(3000)
            if (stop < stops.lastIndex) {
                stop++
            } else {
                touring = false
            }
        }
    }

    val focus = Offset(lon, lat)
    val neededTiles = remember(layer, focus, viewport, zoom) {
        if (layer == AtlasLayer.PARCHMENT) emptyList()
        else visibleMapTiles(focus, viewport, zoom)
    }

    LaunchedEffect(neededTiles, layer) {
        if (layer == AtlasLayer.PARCHMENT || neededTiles.isEmpty()) {
            tilesOffline = false
            return@LaunchedEffect
        }
        delay(80)
        var anyFailed = false
        var anyLoaded = false
        for (key in neededTiles) {
            if (AtlasTileCache.peek(key) != null) {
                anyLoaded = true
                continue
            }
            launch {
                val bmp = AtlasTileCache.load(context, key)
                if (bmp != null) {
                    anyLoaded = true
                    tilesOffline = false
                    tileVersion++
                } else {
                    anyFailed = true
                    if (!anyLoaded) tilesOffline = true
                }
            }
        }
        if (anyFailed && !anyLoaded) tilesOffline = true
    }

    val transform = rememberTransformableState { change, drag, _ ->
        touring = false
        val scale = atlasScale(viewport, zoom).coerceAtLeast(.001f)
        lon = (lon - drag.x / (.84f * scale)).coerceIn(-12f, 57f)
        lat = (lat + drag.y / scale).coerceIn(15f, 52f)
        zoom = (zoom * change).coerceIn(1f, 18f)
    }
    val matching = remember(places, filter, query, saved) {
        val q = query.trim()
        places.filter { place ->
            (place.name.contains(q, true) || place.modern.contains(q, true)) && when (filter) {
                "OT" -> place.refs.any { it.book < 40 }
                "NT" -> place.refs.any { it.book >= 40 }
                "Saved" -> place.id in saved
                else -> true
            }
        }
    }
    val selected = places.firstOrNull { it.id == selectedId }
    val journeyPlaces = remember(places, route) {
        stops.mapNotNull { s -> places.firstOrNull { it.name == s.name } }
    }
    val landPaths = remember(data) {
        data?.land.orEmpty().map { polygon ->
            Path().apply {
                fillType = PathFillType.EvenOdd
                for (ring in polygon) {
                    ring.forEachIndexed { i, point ->
                        if (i == 0) moveTo(point.x * .84f, -point.y)
                        else lineTo(point.x * .84f, -point.y)
                    }
                    close()
                }
            }
        }
    }
    val measurer = rememberTextMeasurer()
    val showQuickResults = query.isNotBlank() && !journey
    LaunchedEffect(selectedId, clusterIds) {
        if (!journey && (selectedId != null || clusterIds.isNotEmpty())) listState.scrollToItem(1)
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            CenteredHeading("Biblical Atlas")
            OutlinedTextField(
                query, { query = it; journeyId = null; touring = false; selectedId = null; clusterIds = emptyList() },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search Places") },
                trailingIcon = {
                    if (query.isNotEmpty()) TextButton(onClick = { query = ""; clusterIds = emptyList() }) { Text("Clear") }
                }
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for ((option, label) in listOf(
                    "All" to "All Places", "OT" to "Old Testament",
                    "NT" to "New Testament", "Saved" to "Saved Places"
                )) {
                    FilterChip(filter == option, {
                        filter = option; journeyId = null; touring = false; selectedId = null; clusterIds = emptyList()
                        keyboard?.hide()
                    }, label = { Text(label) })
                }
            }
            if (showQuickResults && selected == null && data != null) {
                if (matching.isEmpty()) Text("No places match. Try a different name or filter.")
                else for (place in matching.take(4)) {
                    Entry(place.name, if (place.modern == place.name) "Show on Map" else place.modern) { select(place) }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    OutlinedButton(onClick = { journeyMenu = true }) {
                        Text(route?.title ?: "Choose a Journey")
                    }
                    DropdownMenu(expanded = journeyMenu, onDismissRequest = { journeyMenu = false }) {
                        DropdownMenuItem(text = { Text("Browse All Places") }, onClick = {
                            journeyId = null; touring = false; selectedId = null; clusterIds = emptyList(); journeyMenu = false
                        })
                        for (option in atlasJourneys) DropdownMenuItem(text = { Text(option.title) }, onClick = {
                            journeyId = option.id; stop = 0; touring = false; query = ""; filter = "All"
                            selectedId = null; clusterIds = emptyList(); journeyMenu = false
                            places.firstOrNull { it.name == option.stops.first().name }?.let { select(it) }
                        })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AtlasLayer.entries.forEach { option ->
                        FilterChip(
                            selected = layer == option,
                            onClick = {
                                layer = option
                                prefs.edit().putString("layer", option.name).apply()
                            },
                            label = { Text(option.label) }
                        )
                    }
                }
            }
            if (layer == AtlasLayer.HYBRID) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Then & Now Blend", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = parchmentBlend,
                        onValueChange = { parchmentBlend = it },
                        valueRange = 0f..0.75f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (failed) Text("The offline atlas could not be opened.")
            else if (data == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else {
                val markers = if (journey) journeyPlaces else matching
                val density = LocalDensity.current
                val clusterRadius = with(density) { maxOf(12.dp.toPx(), 12.sp.toPx()) }
                val markerSpacing = 2 * clusterRadius + with(density) { 6.dp.toPx() }
                val clusters = remember(markers, focus, viewport, zoom, markerSpacing, selectedId) {
                    markerClusters(markers, focus, viewport, zoom, markerSpacing, selectedId)
                }
                val renderedTiles: List<Pair<MapTileKey, ImageBitmap>> = remember(neededTiles, tileVersion) {
                    neededTiles.mapNotNull { key -> AtlasTileCache.peek(key)?.let { key to it } }
                }
                val mapDescription = "Interactive Biblical Atlas in ${layer.label} view showing ${markers.size} place identifications. Use the searchable list below to select any place."
                Box(Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(18.dp))) {
                    Canvas(
                        Modifier.fillMaxSize().background(Color(0xFF143444))
                            .semantics { contentDescription = mapDescription }
                            .onSizeChanged { viewport = Size(it.width.toFloat(), it.height.toFloat()) }
                            .pointerInput(clusters, journeyId, zoom) {
                                detectTapGestures { tap ->
                                    touring = false
                                    val cluster = clusters.minByOrNull { (it.point - tap).getDistanceSquared() }
                                        ?.takeIf { (it.point - tap).getDistance() < maxOf(24.dp.toPx(), clusterRadius) }
                                    if (cluster != null && cluster.places.size == 1) {
                                        val place = cluster.places.single()
                                        if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                                        select(place, zoom)
                                    } else if (cluster != null) {
                                        selectedId = null
                                        clusterIds = cluster.places.map { it.id }
                                    } else {
                                        clusterIds = emptyList()
                                    }
                                }
                            }.transformable(transform, canPan = { zoom > 1f || abs(it.x) > abs(it.y) })
                    ) {
                        val scale = atlasScale(size, zoom)
                        // Always draw Parchment vector land as immediate offline base
                        withTransform({
                            translate(size.width / 2f - focus.x * .84f * scale, size.height / 2f + focus.y * scale)
                            scale(scale, scale, pivot = Offset.Zero)
                        }) {
                            for (shape in landPaths) drawPath(shape, Color(0xFFCBB78A))
                        }

                        // Draw Aerial Sentinel-2 satellite imagery when in Aerial or Hybrid mode
                        if (layer != AtlasLayer.PARCHMENT) {
                            for ((key, bitmap) in renderedTiles) {
                                val b = tileBounds(key)
                                val topLeft = atlasPoint(Offset(b.westLon, b.northLat), focus, size, zoom)
                                val bottomRight = atlasPoint(Offset(b.eastLon, b.southLat), focus, size, zoom)
                                val dstW = ceil(bottomRight.x - topLeft.x).toInt().coerceAtLeast(1) + 1
                                val dstH = ceil(bottomRight.y - topLeft.y).toInt().coerceAtLeast(1) + 1
                                drawImage(
                                    image = bitmap,
                                    dstOffset = IntOffset(floor(topLeft.x).toInt(), floor(topLeft.y).toInt()),
                                    dstSize = IntSize(dstW, dstH)
                                )
                            }
                            // Hybrid "Then & Now" parchment land overlay + coast outline
                            if (layer == AtlasLayer.HYBRID && parchmentBlend > 0.01f) {
                                withTransform({
                                    translate(size.width / 2f - focus.x * .84f * scale, size.height / 2f + focus.y * scale)
                                    scale(scale, scale, pivot = Offset.Zero)
                                }) {
                                    for (shape in landPaths) {
                                        drawPath(shape, Color(0xFFD6C296).copy(alpha = parchmentBlend))
                                        drawPath(
                                            shape,
                                            atlasGold.copy(alpha = (parchmentBlend + 0.25f).coerceAtMost(0.8f)),
                                            style = Stroke(width = (1.2f / scale).coerceAtLeast(0.02f))
                                        )
                                    }
                                }
                            }
                        }

                        if (journey) for ((a, b) in journeyPlaces.zipWithNext()) {
                            drawLine(
                                Color(0xFFAA6548),
                                atlasPoint(a.coordinate, focus, size, zoom),
                                atlasPoint(b.coordinate, focus, size, zoom),
                                3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 5.dp.toPx()))
                            )
                        }
                        for (marker in clusters) {
                            val highlighted = marker.places.any { it.id == selectedId }
                            val multi = marker.places.size > 1
                            drawCircle(atlasIvory, if (multi) clusterRadius else 7.5.dp.toPx(), marker.point)
                            drawCircle(
                                if (highlighted) Color(0xFFAA6548) else atlasInk,
                                if (multi) clusterRadius - 1.5.dp.toPx() else 5.5.dp.toPx(),
                                marker.point
                            )
                            val showLabel = multi || highlighted || (layer == AtlasLayer.HYBRID && zoom >= 4.5f && clusters.size <= 35)
                            if (showLabel) {
                                val text = if (multi) marker.places.size.toString() else marker.places.first().name
                                val layout = measurer.measure(
                                    text,
                                    TextStyle(
                                        color = atlasIvory,
                                        background = if (multi) Color.Transparent else atlasInk.copy(alpha = 0.86f),
                                        fontSize = 10.sp,
                                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                                val shift = if (multi) Offset(-layout.size.width / 2f, -layout.size.height / 2f)
                                else Offset(9.dp.toPx(), -layout.size.height / 2f)
                                drawText(layout, topLeft = marker.point + shift)
                            }
                        }
                    }

                    // Compact floating zoom + reset controls tucked into bottom-right corner
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = atlasInk.copy(alpha = 0.88f),
                        contentColor = atlasIvory,
                        border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.45f))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TextButton(
                                enabled = zoom < 18f,
                                onClick = { touring = false; zoom = (zoom * 1.5f).coerceAtMost(18f) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)
                            ) { Text("+", fontSize = 18.sp) }
                            HorizontalDivider(Modifier.width(28.dp), color = atlasGold.copy(alpha = 0.25f))
                            TextButton(
                                enabled = zoom > 1f,
                                onClick = { touring = false; zoom = (zoom / 1.5f).coerceAtLeast(1f) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)
                            ) { Text("−", fontSize = 18.sp) }
                            HorizontalDivider(Modifier.width(28.dp), color = atlasGold.copy(alpha = 0.25f))
                            TextButton(
                                onClick = { touring = false; lon = 22.5f; lat = 33.5f; zoom = 1f; selectedId = null; clusterIds = emptyList() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasIvory)
                            ) { Text("Reset", fontSize = 10.sp) }
                        }
                    }
                }
                val attribution = when {
                    layer == AtlasLayer.PARCHMENT -> "Offline Parchment Basemap · Natural Earth"
                    tilesOffline -> "Aerial imagery offline · Showing Natural Earth parchment basemap"
                    else -> "Aerial Imagery: Sentinel-2 cloudless by EOX (CC BY 4.0) · Basemap: Natural Earth"
                }
                Text(attribution, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (journey) {
                    Text("Dashed lines connect selected Scripture stops in order.", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Stop " + (stop + 1) + " of " + stops.size + " · " + stops[stop.coerceIn(stops.indices)].name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (!touring && stop >= stops.lastIndex) stop = 0
                            touring = !touring
                        }) { Text(if (touring) "Pause Tour" else "Play Tour") }
                        TextButton(enabled = stop > 0, onClick = {
                            touring = false
                            stop--
                            places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it) }
                        }) { Text("‹ Previous") }
                        TextButton(enabled = stop < stops.lastIndex, onClick = {
                            touring = false
                            stop++
                            places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it) }
                        }) { Text("Next ›") }
                        bible.resolve(stops[stop.coerceIn(stops.indices)].passage)?.let { address ->
                            OutlinedButton(onClick = { touring = false; open(address) }) {
                                Text("Read " + stops[stop.coerceIn(stops.indices)].passage)
                            }
                        }
                    }
                }
            }
        }
        if (clusterIds.isNotEmpty()) item {
            TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("↑ Back to Map") }
            Heading("Places in This Group")
            for (place in places.filter { it.id in clusterIds }) {
                Entry(place.name, place.modern) {
                    if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                    select(place, (zoom * 2f).coerceAtMost(18f))
                }
            }
        }
        selected?.let { place ->
            item {
                Card {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("↑ Back to Map") }
                        CenteredHeading(place.name)
                        Text("Modern Identification · " + place.modern)
                        Text(String.format(Locale.ROOT, "%.4f°, %.4f°", place.coordinate.y, place.coordinate.x),
                            style = MaterialTheme.typography.bodySmall)
                        if (place.approximate) Text("This marker represents a wider area or route.", style = MaterialTheme.typography.bodySmall)
                        if (place.possible) Text("This is a possible identification. See the source for alternatives.", style = MaterialTheme.typography.bodySmall)
                        if (place.alternatives > 1) Text("The source lists " + place.alternatives + " candidate locations.", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                saved = if (place.id in saved) saved - place.id else saved + place.id
                                prefs.edit().putStringSet("saved", saved).apply()
                            }) { Text(if (place.id in saved) "Remove Saved Place" else "Save Place") }
                            TextButton(onClick = {
                                uri.openUri("https://www.google.com/maps/search/?api=1&query=" +
                                    place.coordinate.y + "%2C" + place.coordinate.x)
                            }) { Text("Open in Maps") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (ref in place.refs.asSequence().filter { bible.verse(it) != null }.take(6)) {
                                OutlinedButton(onClick = { open(ref) }) { Text(bible.label(ref)) }
                            }
                        }
                        TextButton(onClick = {
                            uri.openUri("https://www.openbible.info/geo/ancient/" + place.id.substringBefore('/') + "/" + place.slug)
                        }) { Text("Identification Source · OpenBible.info") }
                    }
                }
            }
        }
        item {
            Text(
                matching.size.toString() + " place identifications · OpenBible.info, CC BY 4.0",
                style = MaterialTheme.typography.labelMedium
            )
        }
        items(
            if (journey) journeyPlaces.distinctBy { it.id } else if (showQuickResults && selected == null) matching.drop(4) else matching,
            key = { it.id }
        ) { place ->
            Entry(place.name, place.modern) {
                if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                select(place)
            }
        }
    }
}

internal data class MapCluster(val point: Offset, val places: MutableList<AtlasPlace>)

internal fun markerClusters(
    places: List<AtlasPlace>,
    focus: Offset,
    size: Size,
    zoom: Float,
    spacing: Float,
    selected: String?
): List<MapCluster> {
    val clusters = mutableListOf<MapCluster>()
    for (place in places.sortedBy { it.id != selected }) {
        val point = atlasPoint(place.coordinate, focus, size, zoom)
        if (point.x !in 0f..size.width || point.y !in 0f..size.height) continue
        val nearest = clusters.minByOrNull { (it.point - point).getDistanceSquared() }
        if (nearest != null && (nearest.point - point).getDistanceSquared() < spacing * spacing) {
            nearest.places.add(place)
        } else {
            clusters.add(MapCluster(point, mutableListOf(place)))
        }
    }
    return clusters
}
