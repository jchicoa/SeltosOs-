package com.jchicoa.seltosos.ui.components

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jchicoa.seltosos.model.GpsTelemetry
import com.jchicoa.seltosos.maps.OfflineMapManager
import com.jchicoa.seltosos.model.MapEngineMode
import com.jchicoa.seltosos.model.OfflineMapPackage
import com.jchicoa.seltosos.ui.theme.CarbonBorder
import com.jchicoa.seltosos.ui.theme.CarbonElevated
import com.jchicoa.seltosos.ui.theme.CarbonSurface
import com.jchicoa.seltosos.ui.theme.JetBrainsMonoFontFamily
import com.jchicoa.seltosos.ui.theme.ObsidianBg
import com.jchicoa.seltosos.ui.theme.PemexGold
import com.jchicoa.seltosos.ui.theme.PemexGreen
import com.jchicoa.seltosos.ui.theme.PemexRed
import com.jchicoa.seltosos.ui.theme.SlateLabel
import com.jchicoa.seltosos.ui.theme.TelemetryWhite

/**
 * Always-visible Interactive Automotive Map Panel with Pemex dark styling.
 * Supports built-in Live Dark Vector Map (CartoDB/Leaflet), Google Maps Web, and Waze Live,
 * backed by a dark GPS radar coordinate grid when offline.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InteractiveMapPanel(
    gps: GpsTelemetry,
    mapMode: MapEngineMode,
    compactMode: Boolean = false,
    onSelectMapMode: (MapEngineMode) -> Unit,
    onLaunchExternalNav: () -> Unit,
    modifier: Modifier = Modifier,
    offlinePackages: List<OfflineMapPackage> = emptyList(),
    onDownloadPackage: (String) -> Unit = {},
    onDeletePackage: (String) -> Unit = {},
    navInstruction: String? = null,
    navDestinationName: String? = null,
    onSetDestination: (String, Double, Double) -> Unit = { _, _, _ -> },
    onClearDestination: () -> Unit = {}
) {
    var mapWebView by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(mapMode) {
        val wv = mapWebView ?: return@LaunchedEffect
        when (mapMode) {
            MapEngineMode.VECTOR_DARK -> {
                wv.loadDataWithBaseURL(
                    "https://seltosmate.local/",
                    buildDarkLeafletHtml(gps.latitude, gps.longitude),
                    "text/html",
                    "UTF-8",
                    null
                )
            }
            MapEngineMode.GOOGLE_MAPS -> {
                wv.loadUrl("https://www.google.com/maps/@${gps.latitude},${gps.longitude},15z")
            }
            MapEngineMode.WAZE_LIVE -> {
                wv.loadUrl("https://www.waze.com/live-map?ll=${gps.latitude}%2C${gps.longitude}&zoom=15")
            }
        }
    }

    LaunchedEffect(gps.latitude, gps.longitude, gps.bearingDeg, mapMode) {
        if (mapMode == MapEngineMode.VECTOR_DARK) {
            mapWebView?.evaluateJavascript(
                "if (typeof updateCarPos === 'function') { updateCarPos(${gps.latitude}, ${gps.longitude}, ${gps.bearingDeg}); }",
                null
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianBg)
            .border(1.dp, CarbonBorder, RoundedCornerShape(16.dp))
            .testTag("interactive_map_panel")
    ) {
        // Compact Map Mode & Coordinates Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonSurface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapEngineMode.entries.forEach { mode ->
                    val selected = mode == mapMode
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PemexGreen.copy(alpha = 0.20f) else CarbonElevated)
                            .border(
                                1.dp,
                                if (selected) PemexGreen else CarbonBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectMapMode(mode) }
                            .padding(horizontal = 10.dp)
                            .testTag("map_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) TelemetryWhite else SlateLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!compactMode) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CarbonElevated)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = if (gps.hasGpsLock) PemexGreen else PemexGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = gps.formattedCoordinates,
                            color = TelemetryWhite,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PemexRed.copy(alpha = 0.18f))
                        .border(1.dp, PemexRed.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .clickable { onLaunchExternalNav() }
                        .padding(horizontal = 10.dp)
                        .testTag("btn_map_external_split"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Navigation, contentDescription = "Split Nav", tint = PemexRed, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Split Nav", color = TelemetryWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!compactMode && offlinePackages.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CarbonSurface)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                offlinePackages.forEach { pkg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append(pkg.name)
                                when {
                                    pkg.downloading ->
                                        append(" · ${(pkg.progress * 100).toInt()}%")
                                    pkg.isDownloaded ->
                                        append(" · listo (${pkg.sizeBytes / 1_000_000} MB)")
                                    pkg.downloadedTiles > 0 ->
                                        append(" · parcial ${pkg.downloadedTiles}/${pkg.totalTiles}")
                                    else -> append(" · sin descargar")
                                }
                            },
                            color = TelemetryWhite,
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(PemexGreen.copy(alpha = 0.20f))
                                    .border(1.dp, PemexGreen, RoundedCornerShape(9.dp))
                                    .clickable(enabled = !pkg.downloading) {
                                        onDownloadPackage(pkg.id)
                                    }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (pkg.isDownloaded) "Actualizar" else "Descargar",
                                    color = TelemetryWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (pkg.downloadedTiles > 0) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(PemexRed.copy(alpha = 0.16f))
                                        .border(1.dp, PemexRed, RoundedCornerShape(9.dp))
                                        .clickable { onDeletePackage(pkg.id) }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Borrar", color = TelemetryWhite, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                // Destinos con guía de voz es-MX
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple("Villahermosa", 17.9892, -92.9475),
                        Triple("Ciudad Pemex", 18.1528, -93.4889),
                        Triple("Coatzacoalcos", 18.1342, -94.4589)
                    ).forEach { (name, lat, lon) ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (navDestinationName == name) {
                                        PemexGold.copy(alpha = 0.25f)
                                    } else {
                                        CarbonElevated
                                    }
                                )
                                .border(1.dp, CarbonBorder, RoundedCornerShape(9.dp))
                                .clickable { onSetDestination(name, lat, lon) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Ir a $name", color = TelemetryWhite, fontSize = 11.sp)
                        }
                    }
                    if (navDestinationName != null) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(PemexRed.copy(alpha = 0.16f))
                                .clickable { onClearDestination() }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancelar ruta", color = TelemetryWhite, fontSize = 11.sp)
                        }
                    }
                }
                if (navInstruction != null) {
                    Text(
                        navInstruction,
                        color = PemexGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Map Viewport (Radar Fallback Canvas underneath + Live WebView Map on top)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            OfflinePemexRadarGrid(
                gps = gps,
                modifier = Modifier.fillMaxSize()
            )

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            setGeolocationEnabled(true)
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val url = request?.url ?: return null
                                return if (url.host == OfflineMapManager.OFFLINE_HOST) {
                                    OfflineMapManager.interceptTile(ctx, url.path.orEmpty())
                                } else {
                                    null
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onGeolocationPermissionsShowPrompt(
                                origin: String?,
                                callback: GeolocationPermissions.Callback?
                            ) {
                                callback?.invoke(origin, true, false)
                            }
                        }
                        when (mapMode) {
                            MapEngineMode.VECTOR_DARK -> loadDataWithBaseURL(
                                "https://seltosmate.local/",
                                buildDarkLeafletHtml(gps.latitude, gps.longitude),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            MapEngineMode.GOOGLE_MAPS -> loadUrl("https://www.google.com/maps/@${gps.latitude},${gps.longitude},15z")
                            MapEngineMode.WAZE_LIVE -> loadUrl("https://www.waze.com/live-map?ll=${gps.latitude}%2C${gps.longitude}&zoom=15")
                        }
                        mapWebView = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Coordinates Overlay Pill (bottom-left)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC070B09))
                    .border(1.dp, PemexGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${gps.formattedCoordinates} • ${gps.cardinalHeading} ${gps.bearingDeg.toInt()}°",
                    color = TelemetryWhite,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
        }
    }
}

@Composable
private fun OfflinePemexRadarGrid(
    gps: GpsTelemetry,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.background(Color(0xFF080D0A))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val gridColor = Color(0xFF15241C)

        val step = 48f
        var x = 0f
        while (x < w) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += step
        }

        drawCircle(PemexGreen.copy(alpha = 0.16f), radius = minOf(w, h) * 0.22f, center = Offset(cx, cy), style = Stroke(2f))
        drawCircle(PemexGreen.copy(alpha = 0.10f), radius = minOf(w, h) * 0.40f, center = Offset(cx, cy), style = Stroke(1.5f))
        drawCircle(PemexGreen, radius = 9f, center = Offset(cx, cy))
        drawCircle(Color.White, radius = 4f, center = Offset(cx, cy))
    }
}

private fun buildDarkLeafletHtml(lat: Double, lon: Double): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#080D0A; }
            .leaflet-control-attribution { display:none !important; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var map = L.map('map', { zoomControl: false }).setView([$lat, $lon], 15);
            L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
              maxZoom: 19,
              subdomains: 'abcd'
            }).addTo(map);
            // Paquetes offline descargados (Tabasco / Sureste): se sirven
            // desde disco vía shouldInterceptRequest; sin red siguen visibles.
            L.tileLayer('https://offline.seltosos.local/{z}/{x}/{y}.png', {
              maxZoom: 19,
              opacity: 1
            }).addTo(map);
            var marker = L.circleMarker([$lat, $lon], {
              radius: 9,
              fillColor: '#00A86B',
              color: '#F8FAFC',
              weight: 3,
              opacity: 1,
              fillOpacity: 1
            }).addTo(map);
            function updateCarPos(newLat, newLon, bearing) {
              marker.setLatLng([newLat, newLon]);
              map.panTo([newLat, newLon], { animate: true });
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}
