package com.jchicoa.seltosos.model

import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class SpeedUnit(val label: String) {
    KMH("KM/H"),
    MPH("MPH")
}

enum class AmbientMood(val displayName: String, val color: Color) {
    PEMEX_GREEN("Verde Pemex", Color(0xFF00A86B)),
    PEMEX_RED("Rojo Pemex", Color(0xFFCE1126)),
    PEMEX_GOLD("Dorado", Color(0xFFD4AF37)),
    PEMEX_GUINDA("Guinda", Color(0xFF9F2241)),
    PLATINUM("Blanco", Color(0xFFE2E8F0))
}

enum class StageTab(val title: String) {
    HOME_HUB("Inicio"),
    MAP_NAV("Mapa"),
    VIDEO_STREAM("Video"),
    DUAL_VIEW("Dual View"),
    BROWSER_APPS("Web / Apps"),
    OBD_DIAG("OBD-II"),
    MAINTENANCE("Mantenimiento"),
    MYQ_GARAGE("MyQ"),
    SETTINGS("Ajustes")
}

enum class DualViewModule(val title: String) {
    MAP_VIEW("Mapa GPS"),
    VIDEO_PLAYER("ExoPlayer"),
    WEB_STREAM("Navegador Web"),
    OBD_CLUSTER("OBD-II"),
    MYQ_GARAGE("MyQ"),
    INSTALLED_APPS("Apps")
}

enum class MapEngineMode(val label: String) {
    VECTOR_DARK("Mapa Live"),
    GOOGLE_MAPS("Google Maps"),
    WAZE_LIVE("Waze")
}

enum class BrowserAgentProfile(val label: String, val userAgent: String) {
    CHROME_DESKTOP(
        "Chrome PC",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    ),
    CHROME_MOBILE(
        "Chrome Móvil",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    ),
    FIREFOX_DESKTOP(
        "Firefox",
        "Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:127.0) Gecko/20100101 Firefox/127.0"
    ),
    SAFARI_IPAD(
        "Safari",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_5) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Safari/605.1.15"
    )
}

data class DoorStatus(
    val frontLeftOpen: Boolean = false,
    val frontRightOpen: Boolean = false,
    val rearLeftOpen: Boolean = false,
    val rearRightOpen: Boolean = false,
    val trunkOpen: Boolean = false,
    val doorsLocked: Boolean = true
) {
    val anyOpen: Boolean
        get() = frontLeftOpen || frontRightOpen || rearLeftOpen || rearRightOpen || trunkOpen
}

data class GpsTelemetry(
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f,
    val altitudeMeters: Double = 0.0,
    val latitude: Double = 19.432608,
    val longitude: Double = -99.133209,
    val hasGpsLock: Boolean = false,
    val accuracyMeters: Float = 0f
) {
    val speedKmh: Int get() = (speedMps * 3.6f).toInt().coerceAtLeast(0)
    val speedMph: Int get() = (speedMps * 2.23694f).toInt().coerceAtLeast(0)

    val formattedCoordinates: String
        get() = String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    val cardinalHeading: String
        get() {
            val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = (((bearingDeg % 360f) + 360f) % 360f / 45f + 0.5f).toInt() % 8
            return dirs[index]
        }
}

data class ObdTelemetry(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val demoMode: Boolean = false,
    val deviceName: String = "OBD-II",
    val deviceAddress: String = "",
    val rpm: Int = 0,
    val coolantTempC: Int = 0,
    val speedKmh: Int = 0,
    val fuelEconomyLPer100Km: Float = 0f,
    val throttlePct: Int = 0,
    val engineLoadPct: Int = 0,
    val batteryVoltage: Float = 0f,
    val intakeTempC: Int = 0,
    val statusNote: String = "BLE OBD-II",
    val lastUpdatedMs: Long = 0L
) {
    val fuelEconomyMpg: Float
        get() = if (fuelEconomyLPer100Km > 0.2f) 235.215f / fuelEconomyLPer100Km else 0f
}

data class BleDeviceInfo(
    val name: String,
    val address: String,
    val rssi: Int
)

enum class MyQDoorState(val label: String) {
    CLOSED("CERRADO"),
    OPEN("ABIERTO"),
    OPENING("ABRIENDO"),
    CLOSING("CERRANDO"),
    STOPPED("DETENIDO"),
    UNKNOWN("SINCRONIZANDO")
}

enum class MyQConnectionMode(val label: String) {
    INTERACTIVE_PREVIEW("Interactivo"),
    LOCAL_BRIDGE("Bridge Local"),
    CLOUD_MYQ("MyQ Cloud")
}

data class MyQState(
    val mode: MyQConnectionMode = MyQConnectionMode.INTERACTIVE_PREVIEW,
    val email: String = "",
    val bearerToken: String = "",
    val localBridgeUrl: String = "http://192.168.1.50:8080",
    val accountId: String = "",
    val deviceSerial: String = "CG0840291SELTOS",
    val doorName: String = "Garaje Principal",
    val doorState: MyQDoorState = MyQDoorState.CLOSED,
    val doorOpenFraction: Float = 0f,
    val garageLightOn: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String = "MyQ Listo"
)

enum class MediaSourceType { LOCAL_USB, IPTV_HLS, DIRECT_URL }

data class MediaItemEntry(
    val id: String,
    val title: String,
    val uri: String,
    val type: MediaSourceType,
    val group: String = "Stream"
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val className: String
)

data class SeltosDashboardUiState(
    val activeTab: StageTab = StageTab.HOME_HUB,
    val splitRatio: Float = 0.32f,
    val isLeftDockCollapsed: Boolean = false,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val headlightsOn: Boolean = true,
    val ambientMood: AmbientMood = AmbientMood.PEMEX_GREEN,
    val doorStatus: DoorStatus = DoorStatus(),
    val gps: GpsTelemetry = GpsTelemetry(),
    val obd: ObdTelemetry = ObdTelemetry(),
    val scannedBleDevices: List<BleDeviceInfo> = emptyList(),
    val isScanningBle: Boolean = false,
    val showObdSheet: Boolean = false,
    val myQ: MyQState = MyQState(),
    val showMyQConfigDialog: Boolean = false,
    val dualPrimaryModule: DualViewModule = DualViewModule.VIDEO_PLAYER,
    val dualSecondaryModule: DualViewModule = DualViewModule.MAP_VIEW,
    val dualHorizontalSplit: Boolean = true,
    val dualInnerRatio: Float = 0.50f,
    val mapEngineMode: MapEngineMode = MapEngineMode.VECTOR_DARK,
    val browserAgent: BrowserAgentProfile = BrowserAgentProfile.CHROME_DESKTOP,
    val screenBrightness: Float = 0.85f,
    val mediaVolume: Float = 0.75f,
    val oledNightDimmer: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val backgroundPlaybackEnabled: Boolean = true,
    val wifiConnected: Boolean = true,
    val wifiLevel: Int = 4,
    val cellularSignalLevel: Int = 4,
    val batteryPct: Int = 92,
    val isCharging: Boolean = true,
    val currentTimeText: String = "07:31",
    val currentMediaTitle: String = "Stream HLS",
    val currentMediaUri: String = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    val isMediaPlaying: Boolean = false,
    val mediaPlaylist: List<MediaItemEntry> = DefaultMediaCatalog,
    val webCurrentUrl: String = "https://www.youtube.com/?app=desktop",
    val adBlockEnabled: Boolean = true,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val installedBrowsers: List<InstalledAppInfo> = emptyList(),
    val toastMessage: String? = null,
    // --- SeltosOs Pro: personalización ---
    val cabinTheme: CabinTheme = CabinTheme.CARBON,
    val accentColor: AccentColor = AccentColor.ELECTRIC_BLUE,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val dockSlots: List<StageTab> = DefaultDockSlots,
    val iconPack: IconPack = IconPack.CARBON,
    val voiceGuideEnabled: Boolean = true,
    val obdTransport: ObdTransport = ObdTransport.BLE,
    val obdWifiHost: String = "192.168.0.10",
    val obdWifiPort: Int = 35000,
    val obdHistory: List<ObdSample> = emptyList(),
    val dtcCodes: List<String> = emptyList(),
    val maintenance: List<MaintenanceItem> = DefaultMaintenance,
    val odometerKm: Int = 0,
    val offlinePackages: List<OfflineMapPackage> = DefaultOfflinePackages,
    val navDestinationName: String? = null,
    val navInstruction: String? = null
)

val DefaultMediaCatalog = listOf(
    MediaItemEntry(
        id = "hls_mux",
        title = "IPTV · Stream HLS",
        uri = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
        type = MediaSourceType.IPTV_HLS,
        group = "IPTV"
    ),
    MediaItemEntry(
        id = "hls_bipbop",
        title = "IPTV · Stream AAC",
        uri = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
        type = MediaSourceType.IPTV_HLS,
        group = "HLS"
    ),
    MediaItemEntry(
        id = "mp4_bbb",
        title = "Video MP4",
        uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        type = MediaSourceType.DIRECT_URL,
        group = "MP4"
    )
)

// ---------------------------------------------------------------------------
// SeltosOs Pro: temas de cabina, acentos, dock y paquetes de iconos
// ---------------------------------------------------------------------------

enum class CabinTheme(
    val displayName: String,
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val border: Color,
    val primary: Color
) {
    REDLINE("Redline", Color(0xFF0D0507), Color(0xFF1A0A0E), Color(0xFF2A1016), Color(0xFF4A1E28), Color(0xFFFF3355)),
    HUD("HUD", Color(0xFF020A08), Color(0xFF04140F), Color(0xFF07231A), Color(0xFF0E3D2C), Color(0xFF00E5A0)),
    PULSE("Pulse", Color(0xFF0A0614), Color(0xFF140B26), Color(0xFF1E1238), Color(0xFF35205E), Color(0xFFB537F2)),
    AURORA("Aurora", Color(0xFF041014), Color(0xFF08202A), Color(0xFF0C2E3A), Color(0xFF174A5C), Color(0xFF2EE6C8)),
    COBALT("Cobalt", Color(0xFF040814), Color(0xFF08122A), Color(0xFF0C1C40), Color(0xFF1B3468), Color(0xFF2E9BFF)),
    FARO("Faro", Color(0xFF100C04), Color(0xFF1E1708), Color(0xFF2C2110), Color(0xFF4A3A1C), Color(0xFFFFC53D)),
    CARBON("Carbon", Color(0xFF07090C), Color(0xFF10141B), Color(0xFF171E28), Color(0xFF28323F), Color(0xFF00A3FF))
}

enum class AccentColor(val displayName: String, val color: Color) {
    ELECTRIC_BLUE("Azul eléctrico", Color(0xFF00A3FF)),
    VIOLET("Morado", Color(0xFFB537F2)),
    CYAN("Cian", Color(0xFF00E5FF)),
    EMERALD("Esmeralda", Color(0xFF00E5A0)),
    REDLINE("Rojo Redline", Color(0xFFFF3355)),
    AMBER("Ámbar", Color(0xFFFFC53D)),
    ORANGE("Naranja", Color(0xFFFF7A1A)),
    PINK("Rosa", Color(0xFFFF4FA3)),
    LIME("Lima", Color(0xFFA6E22E)),
    PLATINUM("Platino", Color(0xFFE2E8F0))
}

enum class DockPosition(val label: String) {
    BOTTOM("Inferior (Gen2V 8\")"),
    SIDE("Lateral vertical (1280×480)")
}

enum class IconPack(val displayName: String) {
    CARBON("Carbon"),
    NEON("Neón"),
    MINIMAL("Minimal"),
    OEM("OEM Kia")
}

val DefaultDockSlots = listOf(
    StageTab.HOME_HUB, StageTab.MAP_NAV, StageTab.VIDEO_STREAM, StageTab.OBD_DIAG
)

// ---------------------------------------------------------------------------
// OBD-II: transporte, historial y DTC
// ---------------------------------------------------------------------------

enum class ObdTransport(val label: String) {
    BLE("Bluetooth LE"),
    CLASSIC_BT("Bluetooth clásico"),
    WIFI("Wi-Fi ELM327"),
    USB_SERIAL("USB serie"),
    SIMULATED("Coche simulado")
}

data class ObdSample(
    val timestampMs: Long,
    val rpm: Int,
    val coolantTempC: Int,
    val batteryVoltage: Float,
    val engineLoadPct: Int,
    val fuelEconomyLPer100Km: Float,
    val speedKmh: Int
)

data class DtcEntry(
    val code: String,
    val titleEs: String,
    val descriptionEs: String,
    val severity: String
)

// ---------------------------------------------------------------------------
// Mantenimiento
// ---------------------------------------------------------------------------

data class MaintenanceItem(
    val id: String,
    val title: String,
    val intervalKm: Int,
    val intervalMonths: Int,
    val lastServiceKm: Int = 0,
    val lastServiceEpochDay: Long = 0L
) {
    fun kmRemaining(odometerKm: Int): Int =
        if (lastServiceKm <= 0) intervalKm else lastServiceKm + intervalKm - odometerKm

    fun daysRemaining(todayEpochDay: Long): Long =
        if (lastServiceEpochDay <= 0L) intervalMonths * 30L
        else lastServiceEpochDay + intervalMonths * 30L - todayEpochDay
}

val DefaultMaintenance = listOf(
    MaintenanceItem("aceite", "Aceite sintético", 10000, 12),
    MaintenanceItem("neumaticos", "Neumáticos / rotación", 10000, 12),
    MaintenanceItem("filtros", "Filtros (aire/aceite/cabina)", 20000, 24),
    MaintenanceItem("seguro", "Póliza de seguro", 0, 12)
)

// ---------------------------------------------------------------------------
// Mapas offline (paquetes de teselas OSM/Carto por región)
// ---------------------------------------------------------------------------

data class OfflineMapPackage(
    val id: String,
    val name: String,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double,
    val minZoom: Int = 10,
    val maxZoom: Int = 14,
    val downloadedTiles: Int = 0,
    val totalTiles: Int = 0,
    val sizeBytes: Long = 0L,
    val downloading: Boolean = false
) {
    val progress: Float
        get() = if (totalTiles > 0) downloadedTiles.toFloat() / totalTiles else 0f
    val isDownloaded: Boolean
        get() = totalTiles > 0 && downloadedTiles >= totalTiles
}

val DefaultOfflinePackages = listOf(
    OfflineMapPackage(
        id = "mx_tabasco", name = "México - Tabasco (Offline)",
        minLat = 17.25, maxLat = 18.65, minLon = -94.15, maxLon = -91.00,
        minZoom = 9, maxZoom = 13
    ),
    OfflineMapPackage(
        id = "mx_sureste", name = "México - Sureste",
        minLat = 14.50, maxLat = 21.65, minLon = -97.20, maxLon = -86.70,
        minZoom = 7, maxZoom = 11
    )
)
