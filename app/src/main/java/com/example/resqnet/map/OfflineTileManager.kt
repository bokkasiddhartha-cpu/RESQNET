package com.example.resqnet.map

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

class OfflineTileManager(private val context: Context) {
    private val client = OkHttpClient()
    private val baseUrl = "https://tile.openstreetmap.org"

    fun tilesDir(): File = File(context.filesDir, "tiles")

    fun hasTilesAtZoom(zoom: Int): Boolean {
        val dir = File(tilesDir(), zoom.toString())
        return dir.exists() && dir.listFiles()?.isNotEmpty() == true
    }

    suspend fun downloadTiles(
        bounds: Bounds,
        minZoom: Int,
        maxZoom: Int,
        onProgress: (downloaded: Int, total: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        val tiles = computeTiles(bounds, minZoom, maxZoom)
        var done = 0
        onProgress(done, tiles.size)
        for (tile in tiles) {
            val out = tileFile(tile.z, tile.x, tile.y)
            if (!out.exists()) {
                val url = "${baseUrl}/${tile.z}/${tile.x}/${tile.y}.png"
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { os ->
                            resp.body?.byteStream()?.copyTo(os)
                        }
                    }
                }
            }
            done += 1
            if (done % 10 == 0 || done == tiles.size) {
                onProgress(done, tiles.size)
            }
        }
    }

    fun tileFile(z: Int, x: Int, y: Int): File {
        return File(tilesDir(), "$z/$x/$y.png")
    }

    private fun computeTiles(bounds: Bounds, minZoom: Int, maxZoom: Int): List<Tile> {
        val tiles = mutableListOf<Tile>()
        for (z in minZoom..maxZoom) {
            val min = latLonToTile(bounds.minLat, bounds.minLon, z)
            val max = latLonToTile(bounds.maxLat, bounds.maxLon, z)
            val xMin = minOf(min.first, max.first)
            val xMax = maxOf(min.first, max.first)
            val yMin = minOf(min.second, max.second)
            val yMax = maxOf(min.second, max.second)
            for (x in xMin..xMax) {
                for (y in yMin..yMax) {
                    tiles.add(Tile(z, x, y))
                }
            }
        }
        return tiles
    }

    private fun latLonToTile(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
        val n = 1 shl zoom
        val x = ((lon + 180.0) / 360.0 * n).toInt()
        val latRad = Math.toRadians(lat)
        val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
        return x.coerceIn(0, n - 1) to y.coerceIn(0, n - 1)
    }

    data class Bounds(
        val minLat: Double,
        val minLon: Double,
        val maxLat: Double,
        val maxLon: Double
    )

    data class Tile(val z: Int, val x: Int, val y: Int)
}
