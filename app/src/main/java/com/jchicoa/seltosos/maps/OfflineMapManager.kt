package com.jchicoa.seltosos.maps

import android.content.Context
import android.webkit.WebResourceResponse
import com.jchicoa.seltosos.model.OfflineMapPackage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/**
 * Paquetes offline reales de teselas OSM/Carto Dark Matter por región
 * (México-Tabasco, México-Sureste). Se descargan a filesDir/offline_maps
 * y el visor Leaflet los sirve vía shouldInterceptRequest sin red.
 */
object OfflineMapManager {

    const val OFFLINE_HOST = "offline.seltosos.local"
    private const val TILE_URL = "https://basemaps.cartocdn.com/dark_all/%d/%d/%d.png"
    private const val USER_AGENT = "SeltosOsPro/1.0 (Android; offline map pack)"

    fun packageDir(context: Context, packageId: String): File =
        File(context.filesDir, "offline_maps/$packageId")

    private fun lonToTileX(lon: Double, zoom: Int): Int =
        floor((lon + 180.0) / 360.0 * (1 shl zoom)).toInt()

    private fun latToTileY(lat: Double, zoom: Int): Int {
        val rad = Math.toRadians(lat.coerceIn(-85.05, 85.05))
        return floor((1.0 - ln(tan(rad) + 1.0 / kotlin.math.cos(rad)) / PI) / 2.0 * (1 shl zoom)).toInt()
    }

    /** Lista (z,x,y) de teselas que cubren el paquete. */
    fun tilesFor(pkg: OfflineMapPackage): List<Triple<Int, Int, Int>> {
        val tiles = mutableListOf<Triple<Int, Int, Int>>()
        for (z in pkg.minZoom..pkg.maxZoom) {
            val xMin = lonToTileX(pkg.minLon, z)
            val xMax = lonToTileX(pkg.maxLon, z)
            val yMin = latToTileY(pkg.maxLat, z)
            val yMax = latToTileY(pkg.minLat, z)
            for (x in xMin..xMax) {
                for (y in yMin..yMax) {
                    tiles.add(Triple(z, x, y))
                }
            }
        }
        return tiles
    }

    fun estimateTileCount(pkg: OfflineMapPackage): Int = tilesFor(pkg).size

    /** Estado en disco: teselas presentes y tamaño total. */
    fun scanPackage(context: Context, pkg: OfflineMapPackage): OfflineMapPackage {
        val dir = packageDir(context, pkg.id)
        var count = 0
        var bytes = 0L
        if (dir.exists()) {
            dir.walkTopDown().forEach { file ->
                if (file.isFile && file.extension == "png") {
                    count++
                    bytes += file.length()
                }
            }
        }
        return pkg.copy(
            downloadedTiles = count,
            totalTiles = estimateTileCount(pkg),
            sizeBytes = bytes,
            downloading = false
        )
    }

    /**
     * Descarga el paquete (reanudable: salta teselas ya presentes).
     * onProgress recibe el paquete actualizado cada ~25 teselas.
     */
    suspend fun downloadPackage(
        context: Context,
        pkg: OfflineMapPackage,
        onProgress: (OfflineMapPackage) -> Unit
    ): OfflineMapPackage = withContext(Dispatchers.IO) {
        val tiles = tilesFor(pkg)
        val dir = packageDir(context, pkg.id)
        var done = 0
        var bytes = 0L
        for ((z, x, y) in tiles) {
            if (!coroutineContext.isActive) break
            val target = File(dir, "$z/$x/$y.png")
            if (target.exists() && target.length() > 0L) {
                done++
                bytes += target.length()
            } else {
                val ok = runCatching {
                    target.parentFile?.mkdirs()
                    val connection = URL(TILE_URL.format(z, x, y))
                        .openConnection() as HttpURLConnection
                    connection.setRequestProperty("User-Agent", USER_AGENT)
                    connection.connectTimeout = 8000
                    connection.readTimeout = 12000
                    connection.inputStream.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    connection.disconnect()
                    target.length() > 0L
                }.getOrDefault(false)
                if (ok) {
                    done++
                    bytes += target.length()
                } else {
                    runCatching { target.delete() }
                }
            }
            if (done % 25 == 0) {
                onProgress(
                    pkg.copy(
                        downloadedTiles = done,
                        totalTiles = tiles.size,
                        sizeBytes = bytes,
                        downloading = true
                    )
                )
            }
        }
        val finished = pkg.copy(
            downloadedTiles = done,
            totalTiles = tiles.size,
            sizeBytes = bytes,
            downloading = false
        )
        onProgress(finished)
        finished
    }

    fun deletePackage(context: Context, pkg: OfflineMapPackage): OfflineMapPackage {
        packageDir(context, pkg.id).deleteRecursively()
        return pkg.copy(
            downloadedTiles = 0,
            totalTiles = estimateTileCount(pkg),
            sizeBytes = 0L,
            downloading = false
        )
    }

    /**
     * Sirve una tesela offline al WebView. Devuelve PNG transparente 1x1
     * si no está descargada (la capa online de abajo se ve en su lugar).
     */
    fun interceptTile(context: Context, path: String): WebResourceResponse? {
        // path: /{z}/{x}/{y}.png
        val parts = path.trim('/').removeSuffix(".png").split('/')
        if (parts.size != 3) return null
        val (z, x, y) = parts
        val root = File(context.filesDir, "offline_maps")
        val candidates = root.listFiles()?.map { File(it, "$z/$x/$y.png") }.orEmpty()
        val file = candidates.firstOrNull { it.exists() && it.length() > 0L }
        return if (file != null) {
            WebResourceResponse("image/png", null, file.inputStream())
        } else {
            WebResourceResponse(
                "image/png", null,
                ByteArrayInputStream(TRANSPARENT_PNG)
            )
        }
    }

    private val TRANSPARENT_PNG: ByteArray = android.util.Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8Xw8AAwMCAO+ip1sAAAAASUVORK5CYII=",
        android.util.Base64.DEFAULT
    )
}
