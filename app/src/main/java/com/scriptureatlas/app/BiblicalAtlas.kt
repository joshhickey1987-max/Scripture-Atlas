package com.scriptureatlas.app

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

internal data class AtlasPlace(val id: String, val name: String, val modern: String, val coordinate: Offset,
                               val alternatives: Int, val slug: String, val refs: List<Address>,
                               val approximate: Boolean, val possible: Boolean)

internal data class AtlasContent(val places: List<AtlasPlace>, val land: List<List<List<Offset>>>) {
    companion object {
        fun load(context: Context): AtlasContent {
            val root = JSONObject(context.assets.open("atlas.json").bufferedReader().use { it.readText() })
            val places = root.getJSONArray("places").read { i ->
                val entry = getJSONObject(i)
                AtlasPlace(entry.getString("id"), entry.getString("name"), entry.getString("modern"),
                    Offset(entry.getDouble("lon").toFloat(), entry.getDouble("lat").toFloat()),
                    entry.getInt("alternatives"), entry.getString("slug"),
                    entry.getJSONArray("refs").read { index ->
                        val verse = getJSONArray(index)
                        Address(verse.getInt(0), verse.getInt(1), verse.getInt(2))
                    }, entry.getBoolean("approximate"), entry.getBoolean("possible"))
            }
            val land = root.getJSONArray("land").read { index ->
                getJSONArray(index).read { ring -> getJSONArray(ring).read { point ->
                    val value = getJSONArray(point)
                    Offset(value.getDouble(0).toFloat(), value.getDouble(1).toFloat())
                } }
            }
            return AtlasContent(places, land)
        }
    }
}

private fun <T> JSONArray.read(value: JSONArray.(Int) -> T) = List(length()) { value(it) }

internal fun atlasPoint(coordinate: Offset, focus: Offset, viewport: Size, zoom: Float): Offset {
    val scale = atlasScale(viewport, zoom)
    return Offset(viewport.width / 2f + (coordinate.x - focus.x) * scale * .84f,
        viewport.height / 2f - (coordinate.y - focus.y) * scale)
}

internal fun atlasScale(viewport: Size, zoom: Float): Float =
    minOf(viewport.width / 59f, viewport.height / 38f) * zoom

internal data class JourneyStop(val name: String, val passage: String)
internal data class AtlasJourney(val id: String, val title: String, val stops: List<JourneyStop>)

internal val atlasJourneys = listOf(
    AtlasJourney("journey", "Paul in Macedonia and Greece", listOf(
        JourneyStop("Troas", "Acts 16:8"), JourneyStop("Neapolis", "Acts 16:11"),
        JourneyStop("Philippi", "Acts 16:12"), JourneyStop("Thessalonica", "Acts 17:1"),
        JourneyStop("Berea", "Acts 17:10"), JourneyStop("Athens", "Acts 17:15"), JourneyStop("Corinth", "Acts 18:1"))),
    AtlasJourney("journey-cyprus", "Paul and Barnabas in Cyprus", listOf(
        JourneyStop("Antioch 1", "Acts 13:1"), JourneyStop("Seleucia", "Acts 13:4"),
        JourneyStop("Salamis", "Acts 13:5"), JourneyStop("Paphos", "Acts 13:6"), JourneyStop("Perga", "Acts 13:13"))),
    AtlasJourney("journey-rome", "Paul’s Voyage to Rome", listOf(
        JourneyStop("Malta", "Acts 28:1"), JourneyStop("Puteoli", "Acts 28:13"), JourneyStop("Rome", "Acts 28:16"))),
    AtlasJourney("journey-peter", "Peter Visits Joppa and Caesarea", listOf(
        JourneyStop("Joppa", "Acts 9:38"), JourneyStop("Caesarea", "Acts 10:24"))),
    AtlasJourney("journey-childhood", "Jesus’ Early Years", listOf(
        JourneyStop("Nazareth", "Luke 2:4"), JourneyStop("Bethlehem 1", "Luke 2:4"),
        JourneyStop("Jerusalem", "Luke 2:22"), JourneyStop("Nazareth", "Luke 2:39")))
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
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var journeyId by rememberSaveable { mutableStateOf(atlasJourneys.firstOrNull { it.id == destination }?.id) }
    var journeyMenu by remember { mutableStateOf(false) }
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
    val transform = rememberTransformableState { change, drag, _ ->
        val scale = atlasScale(viewport, zoom).coerceAtLeast(.001f)
        lon = (lon - drag.x / (.84f * scale)).coerceIn(-12f, 57f)
        lat = (lat + drag.y / scale).coerceIn(15f, 52f)
        zoom = (zoom * change).coerceIn(1f, 18f)
    }
    val matching = remember(places, filter, query, saved) {
        places.filter { place ->
            (place.name.contains(query.trim(), true) || place.modern.contains(query.trim(), true)) && when (filter) {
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
            OutlinedTextField(query, { query = it; journeyId = null; selectedId = null; clusterIds = emptyList() }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search Places") },
                trailingIcon = {
                    if (query.isNotEmpty()) TextButton(onClick = { query = ""; clusterIds = emptyList() }) { Text("Clear") }
                })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for ((option, label) in listOf("All" to "All Places", "OT" to "Old Testament",
                    "NT" to "New Testament", "Saved" to "Saved Places")) {
                    FilterChip(filter == option, {
                        filter = option; journeyId = null; selectedId = null; clusterIds = emptyList()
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
            Box {
                OutlinedButton(onClick = { journeyMenu = true }) {
                    Text(route?.title ?: "Choose a Journey")
                }
                DropdownMenu(expanded = journeyMenu, onDismissRequest = { journeyMenu = false }) {
                    DropdownMenuItem(text = { Text("Browse All Places") }, onClick = {
                        journeyId = null; selectedId = null; clusterIds = emptyList(); journeyMenu = false
                    })
                    for (option in atlasJourneys) DropdownMenuItem(text = { Text(option.title) }, onClick = {
                        journeyId = option.id; stop = 0; query = ""; filter = "All"
                        selectedId = null; clusterIds = emptyList(); journeyMenu = false
                        places.firstOrNull { it.name == option.stops.first().name }?.let { select(it) }
                    })
                }
            }
            if (failed) Text("The offline atlas could not be opened.")
            else if (data == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else {
                val focus = Offset(lon, lat)
                val markers = if (journey) journeyPlaces else matching
                val density = LocalDensity.current
                val clusterRadius = with(density) { maxOf(12.dp.toPx(), 12.sp.toPx()) }
                val markerSpacing = 2 * clusterRadius + with(density) { 6.dp.toPx() }
                val clusters = remember(markers, focus, viewport, zoom, markerSpacing, selectedId) {
                    markerClusters(markers, focus, viewport, zoom, markerSpacing, selectedId)
                }
                Text("Tap a place or a numbered group. Pinch to zoom.",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
                Canvas(Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF193E50))
                    .onSizeChanged { viewport = Size(it.width.toFloat(), it.height.toFloat()) }
                    .pointerInput(clusters, journeyId, zoom) {
                        detectTapGestures { tap ->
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
                    }.transformable(transform, canPan = { zoom > 1f || abs(it.x) > abs(it.y) })) {
                    val scale = atlasScale(size, zoom)
                    withTransform({
                        translate(size.width / 2f - focus.x * .84f * scale, size.height / 2f + focus.y * scale)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        for (shape in landPaths) drawPath(shape, Color(0xFFCBB78A))
                    }
                    if (journey) for ((a, b) in journeyPlaces.zipWithNext()) {
                        drawLine(Color(0xFF793F28), atlasPoint(a.coordinate, focus, size, zoom),
                            atlasPoint(b.coordinate, focus, size, zoom), 2.7.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 5.dp.toPx())))
                    }
                    for (marker in clusters) {
                        val highlighted = marker.places.any { it.id == selectedId }
                        val multi = marker.places.size > 1
                        drawCircle(atlasIvory, if (multi) clusterRadius else 7.dp.toPx(), marker.point)
                        drawCircle(if (highlighted) Color(0xFF8A3D26) else atlasInk,
                            if (multi) clusterRadius - 1.dp.toPx() else 5.dp.toPx(), marker.point)
                        if (multi || highlighted) {
                            val text = if (multi) marker.places.size.toString() else marker.places.first().name
                            val layout = measurer.measure(text, TextStyle(color = atlasIvory,
                                background = if (highlighted) atlasInk else Color.Transparent, fontSize = 10.sp))
                            val shift = if (multi) Offset(-layout.size.width / 2f, -layout.size.height / 2f)
                                else Offset(9.dp.toPx(), -layout.size.height / 2f)
                            drawText(layout, topLeft = marker.point + shift)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(enabled = zoom > 1f, onClick = { zoom = (zoom / 1.5f).coerceAtLeast(1f) }) { Text("Zoom Out") }
                    OutlinedButton(enabled = zoom < 18f, onClick = { zoom = (zoom * 1.5f).coerceAtMost(18f) }) { Text("Zoom In") }
                    TextButton(onClick = { lon = 22.5f; lat = 33.5f; zoom = 1f; selectedId = null; clusterIds = emptyList() }) { Text("Reset View") }
                }
                Text("Geographic Basemap · Made with Natural Earth", style = MaterialTheme.typography.labelSmall)
                if (journey) {
                    Text("Dashed lines link selected stops from Scripture. They show the order of stops.")
                    Text("Stop " + (stop + 1) + " of " + stops.size + " · " + stops[stop.coerceIn(stops.indices)].name,
                        style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(enabled = stop > 0, onClick = {
                            stop--
                            places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it) }
                        }) { Text("Previous Stop") }
                        TextButton(enabled = stop < stops.lastIndex, onClick = {
                            stop++
                            places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it) }
                        }) { Text("Next Stop") }
                    }
                    bible.resolve(stops[stop.coerceIn(stops.indices)].passage)?.let { address ->
                        TextButton(onClick = { open(address) }) { Text(stops[stop.coerceIn(stops.indices)].passage) }
                    }
                }
            }
        }
        if (clusterIds.isNotEmpty()) item {
            TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("Back to Map") }
            Heading("Places in This Group")
            for (place in places.filter { it.id in clusterIds }) {
                Entry(place.name, place.modern) {
                    if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                    select(place, (zoom * 2f).coerceAtMost(18f))
                }
            }
        }
        selected?.let { place -> item {
            Card {
                Column(Modifier.padding(15.dp)) {
                    TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("Back to Map") }
                    CenteredHeading(place.name)
                    Text("Modern Identification · " + place.modern)
                    Text(String.format(Locale.ROOT, "%.4f°, %.4f°", place.coordinate.y, place.coordinate.x))
                    if (place.approximate) Text("This marker represents a wider area or route.")
                    if (place.possible) Text("This is a possible identification. See the source for alternatives.")
                    if (place.alternatives > 1) Text("The source lists " + place.alternatives + " candidate locations.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            saved = if (place.id in saved) saved - place.id else saved + place.id
                            prefs.edit().putStringSet("saved", saved).apply()
                        }) { Text(if (place.id in saved) "Remove Saved Place" else "Save Place") }
                        TextButton(onClick = { uri.openUri("https://www.google.com/maps/search/?api=1&query=" +
                            place.coordinate.y + "%2C" + place.coordinate.x) }) { Text("Open in Maps") }
                    }
                    for (ref in place.refs.asSequence().filter { bible.verse(it) != null }.take(6)) {
                        TextButton(onClick = { open(ref) }) { Text(bible.label(ref)) }
                    }
                    TextButton(onClick = {
                        uri.openUri("https://www.openbible.info/geo/ancient/" + place.id.substringBefore('/') + "/" + place.slug)
                    }) { Text("Identification Source · OpenBible.info") }
                }
            }
        } }
        item {
            Text(matching.size.toString() + " place identifications · OpenBible.info, CC BY 4.0",
                style = MaterialTheme.typography.labelMedium)
        }
        items(if (journey) journeyPlaces.distinctBy { it.id } else if (showQuickResults && selected == null) matching.drop(4) else matching, key = { it.id }) { place ->
            Entry(place.name, place.modern) {
                if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                select(place)
            }
        }
    }
}

internal data class MapCluster(val point: Offset, val places: MutableList<AtlasPlace>)

internal fun markerClusters(places: List<AtlasPlace>, focus: Offset, size: Size, zoom: Float,
                            spacing: Float, selected: String?): List<MapCluster> {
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

