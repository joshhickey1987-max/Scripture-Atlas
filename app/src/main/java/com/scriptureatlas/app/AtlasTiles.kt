package com.scriptureatlas.app

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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

internal data class MapTileKey(val z: Int, val x: Int, val y: Int)

internal data class MapTileBounds(
    val westLon: Float,
    val northLat: Float,
    val eastLon: Float,
    val southLat: Float
)

internal enum class AtlasLayer(val label: String) {
    PARCHMENT("Parchment"),
    AERIAL("Aerial"),
    HYBRID("Hybrid")
}

internal fun tileZoomForScale(scale: Float): Int {
    val degPerPx = 1.0 / (scale * 0.84).coerceAtLeast(1e-4)
    val raw = log2(360.0 / (256.0 * degPerPx))
    return raw.roundToInt().coerceIn(2, 12)
}

internal fun lonToTileX(lon: Double, z: Int): Int {
    val n = 2.0.pow(z)
    return floor((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n.toInt() - 1)
}

internal fun latToTileY(lat: Double, z: Int): Int {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    val n = 2.0.pow(z)
    return floor((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * n).toInt().coerceIn(0, n.toInt() - 1)
}

internal fun tileBounds(key: MapTileKey): MapTileBounds {
    val n = 2.0.pow(key.z)
    val west = key.x / n * 360.0 - 180.0
    val east = (key.x + 1) / n * 360.0 - 180.0
    val north = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * key.y / n))))
    val south = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * (key.y + 1) / n))))
    return MapTileBounds(west.toFloat(), north.toFloat(), east.toFloat(), south.toFloat())
}

internal fun visibleMapTiles(focus: Offset, viewport: Size, zoom: Float): List<MapTileKey> {
    if (viewport.width <= 1f || viewport.height <= 1f) return emptyList()
    val scale = atlasScale(viewport, zoom).coerceAtLeast(1e-3f)
    val halfLon = (viewport.width / 2f) / (scale * 0.84f)
    val halfLat = (viewport.height / 2f) / scale
    val west = (focus.x - halfLon).toDouble().coerceIn(-180.0, 180.0)
    val east = (focus.x + halfLon).toDouble().coerceIn(-180.0, 180.0)
    val south = (focus.y - halfLat).toDouble().coerceIn(-85.0, 85.0)
    val north = (focus.y + halfLat).toDouble().coerceIn(-85.0, 85.0)
    val z = tileZoomForScale(scale)
    val minX = lonToTileX(west, z)
    val maxX = lonToTileX(east, z)
    val minY = latToTileY(north, z)
    val maxY = latToTileY(south, z)
    val total = (maxX - minX + 1) * (maxY - minY + 1)
    if (total > 64) return emptyList()
    return buildList(total) {
        for (y in minY..maxY) {
            for (x in minX..maxX) {
                add(MapTileKey(z, x, y))
            }
        }
    }
}

internal fun sentinelTileUrl(key: MapTileKey): String =
    "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/GoogleMapsCompatible/${key.z}/${key.y}/${key.x}.jpg"

internal object AtlasTileCache {
    private val memory = LruCache<MapTileKey, ImageBitmap>(96)
    private val networkSlots = Semaphore(4)

    fun peek(key: MapTileKey): ImageBitmap? = memory.get(key)

    suspend fun load(context: Context, key: MapTileKey): ImageBitmap? {
        memory.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "atlas_tiles").apply { mkdirs() }
            val file = File(cacheDir, "${key.z}_${key.x}_${key.y}.jpg")
            if (file.exists() && file.length() > 0L) {
                BitmapFactory.decodeFile(file.path)?.asImageBitmap()?.also {
                    memory.put(key, it)
                }?.let { return@withContext it }
            }
            networkSlots.withPermit {
                memory.get(key)?.let { return@withPermit it }
                val bytes = downloadTile(sentinelTileUrl(key)) ?: return@withPermit null
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withPermit null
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
    }

    private fun downloadTile(url: String): ByteArray? {
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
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
