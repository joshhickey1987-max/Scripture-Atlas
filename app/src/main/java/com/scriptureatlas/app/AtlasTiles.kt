package com.scriptureatlas.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

internal enum class TileSource(val cachePrefix: String, val opaque: Boolean, val ext: String) {
    ESRI_IMAGERY("esri_sat", opaque = true, ext = "jpg"),
    ESRI_ROADS("esri_roads", opaque = false, ext = "png"),
    ESRI_LABELS("esri_lbl", opaque = false, ext = "png"),
    CARTO_STREETS("carto_str", opaque = false, ext = "png")
}

internal data class MapTileKey(
    val z: Int,
    val x: Int,
    val y: Int,
    val source: TileSource = TileSource.ESRI_IMAGERY
)

internal data class MapTileBounds(
    val westLon: Float,
    val northLat: Float,
    val eastLon: Float,
    val southLat: Float
)

internal data class FallbackTile(
    val bitmap: ImageBitmap,
    val srcOffset: IntOffset,
    val srcSize: IntSize
)

internal enum class AtlasLayer(val label: String) {
    SATELLITE("Satellite"),
    STREETS("Streets"),
    OFFLINE("Offline")
}

internal const val ATLAS_MIN_ZOOM = 1f
internal const val ATLAS_MAX_ZOOM = 65536f
internal const val ATLAS_MAX_TILE_ZOOM = 18

// Web Mercator normalized world coordinates in [0.0, 1.0]
internal fun lonToMercatorX(lon: Double): Double = (lon + 180.0) / 360.0

internal fun latToMercatorY(lat: Double): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
}

internal fun mercatorXToLon(mx: Double): Double = mx * 360.0 - 180.0

internal fun mercatorYToLat(my: Double): Double =
    Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * my))))

// World width in pixels at given viewport and zoom for Web Mercator rendering.
// Matches the regional span (~59 deg lon, ~38 deg lat) at zoom = 1f.
internal fun mercatorWorldPixels(viewport: Size, zoom: Float): Float {
    val minSpanPx = minOf(viewport.width / (59f / 360f), viewport.height / (38f / 360f))
    return minSpanPx * zoom
}

internal fun mercatorPoint(coordinate: Offset, focus: Offset, viewport: Size, zoom: Float): Offset {
    val world = mercatorWorldPixels(viewport, zoom)
    val dx = (lonToMercatorX(coordinate.x.toDouble()) - lonToMercatorX(focus.x.toDouble())) * world
    val dy = (latToMercatorY(coordinate.y.toDouble()) - latToMercatorY(focus.y.toDouble())) * world
    return Offset((viewport.width / 2f + dx).toFloat(), (viewport.height / 2f + dy).toFloat())
}

internal fun mercatorTileZoom(viewport: Size, zoom: Float): Int {
    val world = mercatorWorldPixels(viewport, zoom).toDouble().coerceAtLeast(256.0)
    // Choose integer tile zoom where each 256px tile renders crisply on high-DPI phones, up to z=18 street level.
    return floor(log2(world / 256.0) + 0.45).toInt().coerceIn(2, ATLAS_MAX_TILE_ZOOM)
}

internal fun atlasZoomLabel(tileZ: Int): String = when {
    tileZ >= 16 -> "Street"
    tileZ >= 13 -> "City"
    tileZ >= 10 -> "District"
    tileZ >= 7 -> "Region"
    else -> "World"
}

internal fun tileZoomForScale(scale: Float): Int {
    val degPerPx = 1.0 / (scale * 0.84).coerceAtLeast(1e-4)
    val raw = log2(360.0 / (256.0 * degPerPx))
    return raw.roundToInt().coerceIn(2, ATLAS_MAX_TILE_ZOOM)
}

internal fun lonToTileX(lon: Double, z: Int): Int {
    val n = 2.0.pow(z)
    return floor(lonToMercatorX(lon) * n).toInt().coerceIn(0, n.toInt() - 1)
}

internal fun latToTileY(lat: Double, z: Int): Int {
    val n = 2.0.pow(z)
    return floor(latToMercatorY(lat) * n).toInt().coerceIn(0, n.toInt() - 1)
}

internal fun tileBounds(key: MapTileKey): MapTileBounds {
    val n = 2.0.pow(key.z)
    val west = key.x / n * 360.0 - 180.0
    val east = (key.x + 1) / n * 360.0 - 180.0
    val north = mercatorYToLat(key.y / n)
    val south = mercatorYToLat((key.y + 1) / n)
    return MapTileBounds(west.toFloat(), north.toFloat(), east.toFloat(), south.toFloat())
}

internal fun visibleMapTiles(
    focus: Offset,
    viewport: Size,
    zoom: Float,
    source: TileSource = TileSource.ESRI_IMAGERY
): List<MapTileKey> {
    if (viewport.width <= 1f || viewport.height <= 1f) return emptyList()
    val world = mercatorWorldPixels(viewport, zoom).toDouble().coerceAtLeast(256.0)
    val z = mercatorTileZoom(viewport, zoom)
    val n = 2.0.pow(z)
    val centerMx = lonToMercatorX(focus.x.toDouble())
    val centerMy = latToMercatorY(focus.y.toDouble())
    val halfW = (viewport.width / 2.0) / world
    val halfH = (viewport.height / 2.0) / world

    val minX = floor((centerMx - halfW).coerceIn(0.0, 0.999999) * n).toInt().coerceIn(0, n.toInt() - 1)
    val maxX = floor((centerMx + halfW).coerceIn(0.0, 0.999999) * n).toInt().coerceIn(0, n.toInt() - 1)
    val minY = floor((centerMy - halfH).coerceIn(0.0, 0.999999) * n).toInt().coerceIn(0, n.toInt() - 1)
    val maxY = floor((centerMy + halfH).coerceIn(0.0, 0.999999) * n).toInt().coerceIn(0, n.toInt() - 1)

    val total = (maxX - minX + 1) * (maxY - minY + 1)
    if (total > 80) return emptyList()
    return buildList(total) {
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                add(MapTileKey(z, x, y, source))
            }
        }
    }
}

internal fun tileUrl(key: MapTileKey): String = when (key.source) {
    TileSource.ESRI_IMAGERY ->
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/${key.z}/${key.y}/${key.x}"
    TileSource.ESRI_ROADS ->
        "https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/${key.z}/${key.y}/${key.x}"
    TileSource.ESRI_LABELS ->
        "https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/${key.z}/${key.y}/${key.x}"
    TileSource.CARTO_STREETS -> {
        val shard = listOf("a", "b", "c", "d")[Math.floorMod(key.x + key.y, 4)]
        "https://$shard.basemaps.cartocdn.com/rastertiles/voyager/${key.z}/${key.x}/${key.y}@2x.png"
    }
}

internal object AtlasTileCache {
    private val memory = LruCache<MapTileKey, ImageBitmap>(260)
    private val inFlight = ConcurrentHashMap.newKeySet<MapTileKey>()
    private val networkSlots = Semaphore(8)

    fun peek(key: MapTileKey): ImageBitmap? = memory.get(key)

    fun isInFlight(key: MapTileKey): Boolean = key in inFlight

    /**
     * Walks up ancestor zoom levels for the same [TileSource] to return an already-cached parent
     * sub-rectangle while higher-resolution street tiles finish downloading.
     */
    fun peekWithParentFallback(key: MapTileKey): FallbackTile? {
        memory.get(key)?.let { bmp ->
            return FallbackTile(bmp, IntOffset.Zero, IntSize(bmp.width, bmp.height))
        }
        var parentZ = key.z - 1
        var shift = 1
        while (parentZ >= 2 && shift <= 5) {
            val scale = 1 shl shift
            val px = key.x shr shift
            val py = key.y shr shift
            val parentBmp = memory.get(MapTileKey(parentZ, px, py, key.source))
            if (parentBmp != null) {
                val subX = key.x - (px shl shift)
                val subY = key.y - (py shl shift)
                val w = (parentBmp.width / scale).coerceAtLeast(1)
                val h = (parentBmp.height / scale).coerceAtLeast(1)
                return FallbackTile(
                    bitmap = parentBmp,
                    srcOffset = IntOffset(subX * w, subY * h),
                    srcSize = IntSize(w, h)
                )
            }
            parentZ--
            shift++
        }
        return null
    }

    suspend fun load(context: Context, key: MapTileKey): ImageBitmap? {
        memory.get(key)?.let { return it }
        if (!inFlight.add(key)) return null
        return try {
            withContext(Dispatchers.IO) {
                val cacheDir = File(context.cacheDir, "atlas_tiles_v2/${key.source.cachePrefix}").apply { mkdirs() }
                val file = File(cacheDir, "${key.z}_${key.x}_${key.y}.${key.source.ext}")
                val decodeOptions = BitmapFactory.Options().apply {
                    inPreferredConfig = if (key.source.opaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                }
                if (file.exists() && file.length() > 0L) {
                    BitmapFactory.decodeFile(file.path, decodeOptions)?.asImageBitmap()?.also {
                        memory.put(key, it)
                    }?.let { return@withContext it }
                }
                networkSlots.withPermit {
                    memory.get(key)?.let { return@withPermit it }
                    val bytes = downloadTile(tileUrl(key)) ?: return@withPermit null
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                        ?: return@withPermit null
                    try {
                        val temp = File(cacheDir, "${key.z}_${key.x}_${key.y}.tmp")
                        temp.writeBytes(bytes)
                        if (!temp.renameTo(file)) temp.delete()
                    } catch (_: Exception) {
                        // Best-effort disk cache.
                    }
                    bitmap.asImageBitmap().also { memory.put(key, it) }
                }
            }
        } finally {
            inFlight.remove(key)
        }
    }

    private fun downloadTile(url: String): ByteArray? {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                useCaches = true
                setRequestProperty("User-Agent", "ScriptureAtlas/1.0 (Android)")
            }
        } catch (_: Exception) {
            return null
        }
        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.use { it.readBytes() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
