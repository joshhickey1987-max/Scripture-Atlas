package com.scriptureatlas.app

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.pow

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
internal fun BiblicalAtlas(
    bible: Scripture,
    destination: String?,
    open: (Address) -> Unit,
    back: () -> Unit = {}
) {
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
            when (val savedLayer = prefs.getString("layer", null)) {
                "PARCHMENT" -> AtlasLayer.OFFLINE
                else -> AtlasLayer.entries.find { it.name == savedLayer } ?: AtlasLayer.SATELLITE
            }
        )
    }
    var fullScreen by rememberSaveable { mutableStateOf(false) }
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
    var lon by rememberSaveable { mutableFloatStateOf(35.23f) }
    var lat by rememberSaveable { mutableFloatStateOf(31.78f) }
    var zoom by rememberSaveable { mutableFloatStateOf(3f) }
    var viewport by remember { mutableStateOf(Size(1f, 1f)) }
    var clusterIds by remember { mutableStateOf(emptyList<String>()) }
    var tileVersion by remember { mutableIntStateOf(0) }
    var tilesOffline by remember { mutableStateOf(false) }
    val places = data?.places.orEmpty()
    val useMercator = layer != AtlasLayer.OFFLINE

    BackHandler(fullScreen) { fullScreen = false }

    fun select(place: AtlasPlace, level: Float = 24f) {
        keyboard?.hide()
        clusterIds = emptyList()
        selectedId = place.id
        lon = place.coordinate.x
        lat = place.coordinate.y
        zoom = level.coerceIn(ATLAS_MIN_ZOOM, ATLAS_MAX_ZOOM)
    }

    LaunchedEffect(data, destination) {
        if (selectedId == null && destination != null) {
            places.firstOrNull { it.name.equals(stops.firstOrNull()?.name ?: destination, true) }
                ?.let { select(it, 64f) }
        }
    }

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
                val endZoom = 32f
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
            if (stop < stops.lastIndex) stop++ else touring = false
        }
    }

    val focus = Offset(lon, lat)
    val currentTileZ = remember(viewport, zoom) { mercatorTileZoom(viewport, zoom) }

    val baseTiles = remember(layer, focus, viewport, zoom) {
        when (layer) {
            AtlasLayer.SATELLITE -> visibleMapTiles(focus, viewport, zoom, TileSource.ESRI_IMAGERY)
            AtlasLayer.STREETS -> visibleMapTiles(focus, viewport, zoom, TileSource.CARTO_STREETS)
            AtlasLayer.OFFLINE -> emptyList()
        }
    }
    val roadOverlayTiles = remember(layer, focus, viewport, zoom, currentTileZ) {
        if (layer == AtlasLayer.SATELLITE && currentTileZ >= 10) {
            visibleMapTiles(focus, viewport, zoom, TileSource.ESRI_ROADS)
        } else emptyList()
    }
    val labelOverlayTiles = remember(layer, focus, viewport, zoom, currentTileZ) {
        if (layer == AtlasLayer.SATELLITE && currentTileZ >= 4) {
            visibleMapTiles(focus, viewport, zoom, TileSource.ESRI_LABELS)
        } else emptyList()
    }

    // Decoupled tile fetcher: loads base imagery + crisp modern roads & labels without canceling in-flight requests
    LaunchedEffect(baseTiles, roadOverlayTiles, labelOverlayTiles, layer) {
        if (layer == AtlasLayer.OFFLINE) {
            tilesOffline = false
            return@LaunchedEffect
        }
        val allNeeded = baseTiles + roadOverlayTiles + labelOverlayTiles
        if (allNeeded.isEmpty()) return@LaunchedEffect
        val missing = allNeeded.filter { AtlasTileCache.peek(it) == null && !AtlasTileCache.isInFlight(it) }
        if (missing.isEmpty()) return@LaunchedEffect
        delay(45)
        for (key in missing) {
            scope.launch {
                val bmp = AtlasTileCache.load(context, key)
                if (bmp != null) {
                    if (key.source == TileSource.ESRI_IMAGERY || key.source == TileSource.CARTO_STREETS) {
                        tilesOffline = false
                    }
                    tileVersion++
                } else if (key.source == TileSource.ESRI_IMAGERY || key.source == TileSource.CARTO_STREETS) {
                    val anyCached = baseTiles.any { AtlasTileCache.peekWithParentFallback(it) != null }
                    if (!anyCached) tilesOffline = true
                }
            }
        }
    }

    val transform = rememberTransformableState { change, drag, _ ->
        touring = false
        val nextZoom = (zoom * change).coerceIn(ATLAS_MIN_ZOOM, ATLAS_MAX_ZOOM)
        if (useMercator) {
            val world = mercatorWorldPixels(viewport, zoom).toDouble().coerceAtLeast(256.0)
            val nextMx = (lonToMercatorX(lon.toDouble()) - drag.x / world).coerceIn(lonToMercatorX(-12.0), lonToMercatorX(57.0))
            val nextMy = (latToMercatorY(lat.toDouble()) - drag.y / world).coerceIn(latToMercatorY(52.0), latToMercatorY(15.0))
            lon = mercatorXToLon(nextMx).toFloat()
            lat = mercatorYToLat(nextMy).toFloat()
        } else {
            val scale = atlasScale(viewport, zoom).coerceAtLeast(.001f)
            lon = (lon - drag.x / (.84f * scale)).coerceIn(-12f, 57f)
            lat = (lat + drag.y / scale).coerceIn(15f, 52f)
        }
        zoom = nextZoom
    }

    val matching = remember(places, filter, query, saved) {
        val q = query.trim()
        val eraFilter = BiblicalEra.entries.find { it.name == filter }
        val eraBooks = eraFilter?.let { era -> bookChronologies.filter { it.era == era }.map { it.bookId }.toSet() }
        places.filter { place ->
            (place.name.contains(q, true) || place.modern.contains(q, true)) && when {
                eraBooks != null -> place.refs.any { it.book in eraBooks }
                filter == "OT" -> place.refs.any { it.book < 40 }
                filter == "NT" -> place.refs.any { it.book >= 40 }
                filter == "Saved" -> place.id in saved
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
    val mercatorLandPaths = remember(data) {
        data?.land.orEmpty().map { polygon ->
            Path().apply {
                fillType = PathFillType.EvenOdd
                for (ring in polygon) {
                    ring.forEachIndexed { i, point ->
                        val mx = lonToMercatorX(point.x.toDouble()).toFloat()
                        val my = latToMercatorY(point.y.toDouble()).toFloat()
                        if (i == 0) moveTo(mx, my) else lineTo(mx, my)
                    }
                    close()
                }
            }
        }
    }
    val measurer = rememberTextMeasurer()
    val markers = if (journey) journeyPlaces else matching
    val density = LocalDensity.current
    val clusterRadius = with(density) { maxOf(12.dp.toPx(), 12.sp.toPx()) }
    val markerSpacing = 2 * clusterRadius + with(density) { 6.dp.toPx() }
    val clusters = remember(markers, focus, viewport, zoom, markerSpacing, selectedId, useMercator) {
        if (useMercator) mercatorMarkerClusters(markers, focus, viewport, zoom, markerSpacing, selectedId)
        else markerClusters(markers, focus, viewport, zoom, markerSpacing, selectedId)
    }

    @Composable
    fun AtlasMapViewport(modifier: Modifier) {
        val mapDescription = "Interactive Biblical Atlas in ${layer.label} view (${atlasZoomLabel(currentTileZ)} scale) showing ${markers.size} place identifications."
        Box(modifier) {
            Canvas(
                Modifier.fillMaxSize().background(Color(0xFF0E2938))
                    .semantics { contentDescription = mapDescription }
                    .onSizeChanged { viewport = Size(it.width.toFloat(), it.height.toFloat()) }
                    .pointerInput(clusters, journeyId, zoom, fullScreen) {
                        detectTapGestures(
                            onDoubleTap = {
                                touring = false
                                zoom = (zoom * 2.2f).coerceAtMost(ATLAS_MAX_ZOOM)
                            },
                            onTap = { tap ->
                                touring = false
                                val cluster = clusters.minByOrNull { (it.point - tap).getDistanceSquared() }
                                    ?.takeIf { (it.point - tap).getDistance() < maxOf(24.dp.toPx(), clusterRadius) }
                                if (cluster != null && cluster.places.size == 1) {
                                    val place = cluster.places.single()
                                    if (journey) stops.indexOfFirst { it.name == place.name }.takeIf { it >= 0 }?.let { stop = it }
                                    select(place, maxOf(zoom, 24f))
                                } else if (cluster != null) {
                                    if (zoom < 1024f) {
                                        val avgLon = cluster.places.map { it.coordinate.x }.average().toFloat()
                                        val avgLat = cluster.places.map { it.coordinate.y }.average().toFloat()
                                        lon = avgLon
                                        lat = avgLat
                                        zoom = (zoom * 2.5f).coerceAtMost(ATLAS_MAX_ZOOM)
                                    } else {
                                        selectedId = null
                                        clusterIds = cluster.places.map { it.id }
                                    }
                                } else {
                                    clusterIds = emptyList()
                                    if (fullScreen) selectedId = null
                                }
                            }
                        )
                    }.transformable(transform, canPan = { fullScreen || zoom > 1f || abs(it.x) > abs(it.y) })
            ) {
                val redrawTrigger = tileVersion
                if (redrawTrigger < 0) return@Canvas

                if (!useMercator) {
                    val scale = atlasScale(size, zoom)
                    withTransform({
                        translate(size.width / 2f - focus.x * .84f * scale, size.height / 2f + focus.y * scale)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        for (shape in landPaths) drawPath(shape, Color(0xFFCBB78A))
                    }
                } else {
                    val world = mercatorWorldPixels(size, zoom)
                    val originX = (size.width / 2f - lonToMercatorX(focus.x.toDouble()) * world).toFloat()
                    val originY = (size.height / 2f - latToMercatorY(focus.y.toDouble()) * world).toFloat()

                    // Offline vector coastline base beneath satellite/street tiles
                    withTransform({
                        translate(originX, originY)
                        scale(world, world, pivot = Offset.Zero)
                    }) {
                        for (shape in mercatorLandPaths) drawPath(shape, Color(0xFFCBB78A))
                    }

                    fun drawTileList(keys: List<MapTileKey>) {
                        for (key in keys) {
                            val resolved = AtlasTileCache.peekWithParentFallback(key) ?: continue
                            val n = 2.0.pow(key.z).toFloat()
                            val tileSize = world / n
                            val left = originX + key.x * tileSize
                            val top = originY + key.y * tileSize
                            val dstW = ceil(tileSize).toInt().coerceAtLeast(1) + 1
                            val dstH = ceil(tileSize).toInt().coerceAtLeast(1) + 1
                            drawImage(
                                image = resolved.bitmap,
                                srcOffset = resolved.srcOffset,
                                srcSize = resolved.srcSize,
                                dstOffset = IntOffset(floor(left).toInt(), floor(top).toInt()),
                                dstSize = IntSize(dstW, dstH)
                            )
                        }
                    }

                    drawTileList(baseTiles)
                    if (roadOverlayTiles.isNotEmpty()) drawTileList(roadOverlayTiles)
                    if (labelOverlayTiles.isNotEmpty()) drawTileList(labelOverlayTiles)
                }

                fun project(coord: Offset): Offset =
                    if (useMercator) mercatorPoint(coord, focus, size, zoom)
                    else atlasPoint(coord, focus, size, zoom)

                if (journey) for ((a, b) in journeyPlaces.zipWithNext()) {
                    drawLine(
                        atlasGold,
                        project(a.coordinate),
                        project(b.coordinate),
                        3.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 5.dp.toPx()))
                    )
                }
                for (marker in clusters) {
                    val highlighted = marker.places.any { it.id == selectedId }
                    val multi = marker.places.size > 1
                    drawCircle(atlasIvory, if (multi) clusterRadius else 7.5.dp.toPx(), marker.point)
                    drawCircle(
                        if (highlighted) atlasTerracotta else atlasInk,
                        if (multi) clusterRadius - 1.5.dp.toPx() else 5.5.dp.toPx(),
                        marker.point
                    )
                    val showLabel = multi || highlighted || (zoom >= 10f && clusters.size <= 30)
                    if (showLabel) {
                        val text = if (multi) marker.places.size.toString() else marker.places.first().name
                        val layout = measurer.measure(
                            text,
                            TextStyle(
                                color = atlasIvory,
                                background = if (multi) Color.Transparent else atlasInk.copy(alpha = 0.88f),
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

            // Top-right Full Screen toggle pill (or top bar in full-screen)
            if (!fullScreen) {
                Surface(
                    onClick = { fullScreen = true },
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = atlasInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        "⤢ Full Screen",
                        color = atlasGold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Top-left scale indicator badge (Street / City / District / Region)
            if (!fullScreen) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = atlasInk.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.3f))
                ) {
                    Text(
                        "${atlasZoomLabel(currentTileZ)} · z$currentTileZ",
                        color = atlasIvory,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // High-contrast floating Zoom + / - / Reset controls
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                shape = RoundedCornerShape(14.dp),
                color = atlasInk.copy(alpha = 0.90f),
                contentColor = atlasIvory,
                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.55f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(
                        enabled = zoom < ATLAS_MAX_ZOOM,
                        onClick = { touring = false; zoom = (zoom * 2f).coerceAtMost(ATLAS_MAX_ZOOM) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = atlasGold,
                            disabledContentColor = atlasGold.copy(alpha = 0.35f)
                        )
                    ) { Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    HorizontalDivider(Modifier.width(30.dp), color = atlasGold.copy(alpha = 0.28f))
                    TextButton(
                        enabled = zoom > ATLAS_MIN_ZOOM,
                        onClick = { touring = false; zoom = (zoom / 2f).coerceAtLeast(ATLAS_MIN_ZOOM) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = atlasGold,
                            disabledContentColor = atlasGold.copy(alpha = 0.35f)
                        )
                    ) { Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                    HorizontalDivider(Modifier.width(30.dp), color = atlasGold.copy(alpha = 0.28f))
                    TextButton(
                        onClick = { touring = false; lon = 35.23f; lat = 31.78f; zoom = 3f; selectedId = null; clusterIds = emptyList() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasIvory)
                    ) { Text("Reset", fontSize = 11.sp) }
                }
            }
        }
    }

    if (fullScreen && data != null) {
        Box(Modifier.fillMaxSize()) {
            AtlasMapViewport(Modifier.fillMaxSize())

            // Floating Full-Screen Top Bar
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(12.dp),
                shape = RoundedCornerShape(16.dp),
                color = atlasInk.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.45f))
            ) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { fullScreen = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)
                    ) { Text("‹ Exit Full Screen", maxLines = 1, softWrap = false) }
                    AtlasLayer.entries.forEach { option ->
                        val active = layer == option
                        FilterChip(
                            selected = active,
                            onClick = {
                                layer = option
                                prefs.edit().putString("layer", option.name).apply()
                            },
                            label = { Text(option.label, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = atlasGold,
                                selectedLabelColor = atlasInk,
                                labelColor = atlasIvory
                            )
                        )
                    }
                    Text(
                        "${atlasZoomLabel(currentTileZ)} · z$currentTileZ",
                        color = atlasIvory.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            // Floating bottom info card for selected place or active journey in full screen
            if (journey && stops.isNotEmpty()) {
                val activeStop = stops[stop.coerceIn(stops.indices)]
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding()
                        .padding(start = 12.dp, bottom = 12.dp, end = 78.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = atlasInk.copy(alpha = 0.92f),
                    contentColor = atlasIvory,
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${route?.title.orEmpty()} · Stop ${stop + 1}/${stops.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = atlasGold
                        )
                        Text(activeStop.name, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, color = atlasIvory)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    if (!touring && stop >= stops.lastIndex) stop = 0
                                    touring = !touring
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = atlasGold, contentColor = atlasInk)
                            ) { Text(if (touring) "Pause" else "Play Tour", style = MaterialTheme.typography.labelMedium) }
                            OutlinedButton(
                                enabled = stop > 0,
                                onClick = {
                                    touring = false
                                    stop--
                                    places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it, 32f) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                            ) { Text("‹") }
                            OutlinedButton(
                                enabled = stop < stops.lastIndex,
                                onClick = {
                                    touring = false
                                    stop++
                                    places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it, 32f) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                            ) { Text("›") }
                            bible.resolve(activeStop.passage)?.let { ref ->
                                OutlinedButton(
                                    onClick = { touring = false; fullScreen = false; open(ref) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasGold)
                                ) { Text(activeStop.passage, style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            } else selected?.let { place ->
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding()
                        .padding(start = 12.dp, bottom = 12.dp, end = 78.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = atlasInk.copy(alpha = 0.92f),
                    contentColor = atlasIvory,
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(place.name, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, color = atlasGold)
                            TextButton(
                                onClick = { selectedId = null },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasIvory)
                            ) { Text("✕") }
                        }
                        Text("Modern: ${place.modern}", style = MaterialTheme.typography.bodySmall, color = atlasIvory)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            place.refs.firstOrNull { bible.verse(it) != null }?.let { ref ->
                                Button(
                                    onClick = { touring = false; fullScreen = false; open(ref) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = atlasGold, contentColor = atlasInk)
                                ) { Text("Read ${bible.label(ref)}", style = MaterialTheme.typography.labelMedium) }
                            }
                            OutlinedButton(
                                onClick = { zoom = (zoom * 4f).coerceAtMost(ATLAS_MAX_ZOOM); lon = place.coordinate.x; lat = place.coordinate.y },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                            ) { Text("Street View", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
        return
    }

    val showQuickResults = query.isNotBlank() && !journey
    LaunchedEffect(selectedId, clusterIds) {
        if (!journey && (selectedId != null || clusterIds.isNotEmpty())) listState.scrollToItem(1)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = back) { Text("‹ Back") }
            Text("Biblical Atlas", fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { if (data != null) fullScreen = true }) { Text("Full Screen") }
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            item {
                OutlinedTextField(
                    query, { query = it; journeyId = null; touring = false; selectedId = null; clusterIds = emptyList() },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Search 628 Biblical & Modern Places") },
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton(onClick = { query = ""; clusterIds = emptyList() }) { Text("Clear") }
                    }
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    val baseFilters = listOf(
                        "All" to "All Places", "OT" to "Old Testament",
                        "NT" to "New Testament", "Saved" to "Saved Places"
                    ) + BiblicalEra.entries.map { it.name to it.title }
                    for ((option, label) in baseFilters) {
                        FilterChip(
                            selected = filter == option,
                            onClick = {
                                filter = option; journeyId = null; touring = false; selectedId = null; clusterIds = emptyList()
                                keyboard?.hide()
                            },
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                if (showQuickResults && selected == null && data != null) {
                    if (matching.isEmpty()) Text("No places match. Try a different name or filter.")
                    else for (place in matching.take(4)) {
                        Entry(place.name, if (place.modern == place.name) "Show on Map" else place.modern) { select(place, 64f) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(onClick = { journeyMenu = true }) {
                            Text(route?.title ?: "Journeys ▾", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = journeyMenu, onDismissRequest = { journeyMenu = false }) {
                            DropdownMenuItem(text = { Text("Browse All Places") }, onClick = {
                                journeyId = null; touring = false; selectedId = null; clusterIds = emptyList(); journeyMenu = false
                            })
                            for (option in atlasJourneys) DropdownMenuItem(text = { Text(option.title) }, onClick = {
                                journeyId = option.id; stop = 0; touring = false; query = ""; filter = "All"
                                selectedId = null; clusterIds = emptyList(); journeyMenu = false
                                places.firstOrNull { it.name == option.stops.first().name }?.let { select(it, 24f) }
                            })
                        }
                    }
                    AtlasLayer.entries.forEach { option ->
                        FilterChip(
                            selected = layer == option,
                            onClick = {
                                layer = option
                                prefs.edit().putString("layer", option.name).apply()
                            },
                            label = { Text(option.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (failed) Text("The offline atlas could not be opened.")
                else if (data == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else {
                    AtlasMapViewport(Modifier.fillMaxWidth().height(410.dp).clip(RoundedCornerShape(18.dp)))
                    val attribution = when {
                        layer == AtlasLayer.OFFLINE -> "Offline Parchment Basemap · Natural Earth"
                        tilesOffline -> "Map tiles offline · Showing Natural Earth parchment basemap"
                        layer == AtlasLayer.STREETS -> "Street Map: © OpenStreetMap contributors · © CARTO"
                        else -> "Satellite & Labels: Esri, Maxar, Earthstar Geographics, TomTom · Pinch or double-tap to street level"
                    }
                    Text(attribution, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    if (journey) {
                        Text("Dashed gold line connects selected Scripture stops in order.", style = MaterialTheme.typography.bodySmall)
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
                                places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it, 32f) }
                            }) { Text("‹ Previous") }
                            TextButton(enabled = stop < stops.lastIndex, onClick = {
                                touring = false
                                stop++
                                places.firstOrNull { it.name == stops[stop.coerceIn(stops.indices)].name }?.let { select(it, 32f) }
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
                        select(place, maxOf(zoom * 2f, 256f))
                    }
                }
            }
            selected?.let { place ->
                item {
                    Card {
                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) { Text("↑ Back to Map") }
                                TextButton(onClick = {
                                    lon = place.coordinate.x; lat = place.coordinate.y; zoom = 4096f
                                    scope.launch { listState.animateScrollToItem(0) }
                                }) { Text("Zoom to Street") }
                            }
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
                    select(place, 64f)
                }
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
): List<MapCluster> = clusterProjected(places, spacing, selected) { place ->
    atlasPoint(place.coordinate, focus, size, zoom)
}.filter { it.point.x in 0f..size.width && it.point.y in 0f..size.height }

internal fun mercatorMarkerClusters(
    places: List<AtlasPlace>,
    focus: Offset,
    size: Size,
    zoom: Float,
    spacing: Float,
    selected: String?
): List<MapCluster> = clusterProjected(places, spacing, selected) { place ->
    mercatorPoint(place.coordinate, focus, size, zoom)
}.filter { it.point.x in 0f..size.width && it.point.y in 0f..size.height }

private fun clusterProjected(
    places: List<AtlasPlace>,
    spacing: Float,
    selected: String?,
    project: (AtlasPlace) -> Offset
): List<MapCluster> {
    val clusters = mutableListOf<MapCluster>()
    for (place in places.sortedBy { it.id != selected }) {
        val point = project(place)
        val nearest = clusters.minByOrNull { (it.point - point).getDistanceSquared() }
        if (nearest != null && (nearest.point - point).getDistanceSquared() < spacing * spacing) {
            nearest.places.add(place)
        } else {
            clusters.add(MapCluster(point, mutableListOf(place)))
        }
    }
    return clusters
}
