package com.jchicoa.seltosos.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jchicoa.seltosos.apps.AppLauncherHelper
import com.jchicoa.seltosos.media.IptvPlaylistParser
import com.jchicoa.seltosos.maps.OfflineMapManager
import com.jchicoa.seltosos.model.AccentColor
import com.jchicoa.seltosos.model.AmbientMood
import com.jchicoa.seltosos.model.CabinTheme
import com.jchicoa.seltosos.model.DockPosition
import com.jchicoa.seltosos.model.IconPack
import com.jchicoa.seltosos.model.ObdTransport
import com.jchicoa.seltosos.model.BrowserAgentProfile
import com.jchicoa.seltosos.model.DualViewModule
import com.jchicoa.seltosos.model.MapEngineMode
import com.jchicoa.seltosos.model.MediaItemEntry
import com.jchicoa.seltosos.model.MediaSourceType
import com.jchicoa.seltosos.model.MyQConnectionMode
import com.jchicoa.seltosos.model.SeltosDashboardUiState
import com.jchicoa.seltosos.model.SpeedUnit
import com.jchicoa.seltosos.model.StageTab
import com.jchicoa.seltosos.myq.MyQProtocolClient
import com.jchicoa.seltosos.obd.Elm327Session
import com.jchicoa.seltosos.obd.Elm327Transports
import com.jchicoa.seltosos.voice.NavigationGuide
import com.jchicoa.seltosos.voice.VoiceGuide
import com.jchicoa.seltosos.telemetry.LocationTelemetryManager
import com.jchicoa.seltosos.telemetry.Obd2BleService
import com.jchicoa.seltosos.telemetry.SeltosTelemetryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.seltosDataStore by preferencesDataStore(name = "seltosmate_prefs")

class SeltosTelemetryViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val locationManager = LocationTelemetryManager(appContext)
    val myQClient = MyQProtocolClient()
    val voiceGuide = VoiceGuide(appContext)
    private val navigationGuide = NavigationGuide(voiceGuide)
    private var elmSession: Elm327Session? = null
    private var offlineDownloadJob: kotlinx.coroutines.Job? = null

    private val _uiState = MutableStateFlow(SeltosDashboardUiState())
    val uiState: StateFlow<SeltosDashboardUiState> = _uiState.asStateFlow()

    init {
        loadSavedPreferences()
        observeSharedTelemetry()
        refreshInstalledApps()
        startSystemStatusLoop()
    }

    private fun loadSavedPreferences() {
        viewModelScope.launch {
            // Load initial snapshot reliably and keep state in sync without overwriting user interactions
            val prefs = appContext.seltosDataStore.data.first()
            val unit = prefs[KEY_SPEED_UNIT]?.let { runCatching { SpeedUnit.valueOf(it) }.getOrNull() }
                ?: SpeedUnit.KMH
            val mood = prefs[KEY_AMBIENT_MOOD]?.let { runCatching { AmbientMood.valueOf(it) }.getOrNull() }
                ?: AmbientMood.PEMEX_GREEN
            val ratio = prefs[KEY_SPLIT_RATIO] ?: 0.32f
            val dockCollapsed = prefs[KEY_DOCK_COLLAPSED] ?: false
            val activeTab = prefs[KEY_ACTIVE_TAB]?.let { runCatching { StageTab.valueOf(it) }.getOrNull() }
                ?: StageTab.HOME_HUB
            val dualPrimary = prefs[KEY_DUAL_PRIMARY]?.let { runCatching { DualViewModule.valueOf(it) }.getOrNull() }
                ?: DualViewModule.VIDEO_PLAYER
            val dualSecondary = prefs[KEY_DUAL_SECONDARY]?.let { runCatching { DualViewModule.valueOf(it) }.getOrNull() }
                ?: DualViewModule.MAP_VIEW
            val dualHoriz = prefs[KEY_DUAL_HORIZONTAL] ?: true
            val dualInner = prefs[KEY_DUAL_INNER_RATIO] ?: 0.50f
            val mapMode = prefs[KEY_MAP_MODE]?.let { runCatching { MapEngineMode.valueOf(it) }.getOrNull() }
                ?: MapEngineMode.VECTOR_DARK
            val browserAgent = prefs[KEY_BROWSER_AGENT]?.let { runCatching { BrowserAgentProfile.valueOf(it) }.getOrNull() }
                ?: BrowserAgentProfile.CHROME_DESKTOP
            val webUrl = prefs[KEY_WEB_URL] ?: "https://www.youtube.com/?app=desktop"
            val dimmer = prefs[KEY_OLED_DIMMER] ?: false
            val bridgeUrl = prefs[KEY_MYQ_BRIDGE_URL] ?: "http://192.168.1.50:8080"
            val myqMode = prefs[KEY_MYQ_MODE]?.let { runCatching { MyQConnectionMode.valueOf(it) }.getOrNull() }
                ?: MyQConnectionMode.INTERACTIVE_PREVIEW

            SeltosTelemetryRepository.setAmbientMood(mood)
            SeltosTelemetryRepository.updateMyQ {
                it.copy(mode = myqMode, localBridgeUrl = bridgeUrl)
            }

            val cabinTheme = prefs[KEY_CABIN_THEME]?.let { runCatching { CabinTheme.valueOf(it) }.getOrNull() }
                ?: CabinTheme.CARBON
            val accent = prefs[KEY_ACCENT]?.let { runCatching { AccentColor.valueOf(it) }.getOrNull() }
                ?: AccentColor.ELECTRIC_BLUE
            val dockPos = prefs[KEY_DOCK_POSITION]?.let { runCatching { DockPosition.valueOf(it) }.getOrNull() }
                ?: DockPosition.BOTTOM
            val iconPack = prefs[KEY_ICON_PACK]?.let { runCatching { IconPack.valueOf(it) }.getOrNull() }
                ?: IconPack.CARBON
            val dockSlots = prefs[KEY_DOCK_SLOTS]?.split(",")
                ?.mapNotNull { runCatching { StageTab.valueOf(it) }.getOrNull() }
                ?.takeIf { it.isNotEmpty() }
                ?: com.jchicoa.seltosos.model.DefaultDockSlots
            val maintenance = com.jchicoa.seltosos.model.DefaultMaintenance.map { item ->
                item.copy(
                    lastServiceKm = prefs[intPreferencesKey("maint_km_${item.id}")] ?: 0,
                    lastServiceEpochDay = prefs[longPreferencesKey("maint_day_${item.id}")] ?: 0L
                )
            }

            _uiState.update {
                it.copy(
                    cabinTheme = cabinTheme,
                    accentColor = accent,
                    dockPosition = dockPos,
                    iconPack = iconPack,
                    dockSlots = dockSlots,
                    voiceGuideEnabled = prefs[KEY_VOICE_GUIDE] ?: true,
                    odometerKm = prefs[KEY_ODOMETER] ?: 0,
                    maintenance = maintenance,
                    speedUnit = unit,
                    ambientMood = mood,
                    splitRatio = ratio.coerceIn(0.24f, 0.44f),
                    isLeftDockCollapsed = dockCollapsed,
                    activeTab = activeTab,
                    dualPrimaryModule = dualPrimary,
                    dualSecondaryModule = dualSecondary,
                    dualHorizontalSplit = dualHoriz,
                    dualInnerRatio = dualInner.coerceIn(0.30f, 0.70f),
                    mapEngineMode = mapMode,
                    browserAgent = browserAgent,
                    webCurrentUrl = webUrl,
                    oledNightDimmer = dimmer
                )
            }
        }
    }

    private fun observeSharedTelemetry() {
        viewModelScope.launch {
            SeltosTelemetryRepository.gps.collect { gps ->
                val instruction = if (_uiState.value.voiceGuideEnabled) {
                    navigationGuide.onGpsUpdate(gps)
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        gps = gps,
                        navInstruction = instruction ?: it.navInstruction
                    )
                }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.obd.collect { obd ->
                _uiState.update { it.copy(obd = obd) }
                if (_uiState.value.voiceGuideEnabled) {
                    voiceGuide.checkObdAlerts(obd.coolantTempC, obd.batteryVoltage, obd.connected)
                }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.obdHistory.collect { history ->
                _uiState.update { it.copy(obdHistory = history) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.scannedDevices.collect { devices ->
                _uiState.update { it.copy(scannedBleDevices = devices) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.isScanningBle.collect { scanning ->
                _uiState.update { it.copy(isScanningBle = scanning) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.myQ.collect { myQ ->
                _uiState.update { it.copy(myQ = myQ) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.headlightsOn.collect { on ->
                _uiState.update { it.copy(headlightsOn = on) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.ambientMood.collect { mood ->
                _uiState.update { it.copy(ambientMood = mood) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.doorStatus.collect { doors ->
                _uiState.update { it.copy(doorStatus = doors) }
            }
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.mediaNowPlaying.collect { (title, playing) ->
                _uiState.update {
                    it.copy(currentMediaTitle = title, isMediaPlaying = playing)
                }
            }
        }
    }

    private fun startSystemStatusLoop() {
        viewModelScope.launch {
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

            while (isActive) {
                val timeStr = timeFormat.format(Date())
                val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 90) ?: 90
                val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                val pct = ((level * 100f) / scale.coerceAtLeast(1)).toInt().coerceIn(0, 100)
                val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

                val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                val hasCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

                val currentVol = audioManager?.let {
                    val max = it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()
                } ?: _uiState.value.mediaVolume

                _uiState.update {
                    it.copy(
                        currentTimeText = timeStr,
                        batteryPct = pct,
                        isCharging = charging,
                        wifiConnected = hasWifi,
                        cellularSignalLevel = if (hasCell || hasWifi) 4 else 1,
                        mediaVolume = currentVol
                    )
                }
                delay(4000L)
            }
        }
    }

    fun startLocationTelemetry() {
        locationManager.startUpdates()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = AppLauncherHelper.queryLaunchableApps(appContext)
            val browsers = AppLauncherHelper.queryInstalledBrowsers(appContext)
            _uiState.update { it.copy(installedApps = apps, installedBrowsers = browsers) }
        }
    }

    fun selectTab(tab: StageTab) {
        _uiState.update { it.copy(activeTab = tab) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_ACTIVE_TAB] = tab.name }
        }
    }

    fun updateSplitRatio(deltaFraction: Float) {
        _uiState.update { state ->
            val next = (state.splitRatio + deltaFraction).coerceIn(0.24f, 0.44f)
            state.copy(splitRatio = next, isLeftDockCollapsed = false)
        }
    }

    fun persistSplitRatio() {
        val ratio = _uiState.value.splitRatio
        val collapsed = _uiState.value.isLeftDockCollapsed
        viewModelScope.launch {
            appContext.seltosDataStore.edit {
                it[KEY_SPLIT_RATIO] = ratio
                it[KEY_DOCK_COLLAPSED] = collapsed
            }
        }
    }

    fun toggleLeftDockCollapse() {
        val next = !_uiState.value.isLeftDockCollapsed
        _uiState.update { it.copy(isLeftDockCollapsed = next) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_DOCK_COLLAPSED] = next }
        }
    }

    fun toggleSpeedUnit() {
        val next = if (_uiState.value.speedUnit == SpeedUnit.KMH) SpeedUnit.MPH else SpeedUnit.KMH
        _uiState.update { it.copy(speedUnit = next) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_SPEED_UNIT] = next.name }
        }
    }

    fun toggleHeadlights() {
        SeltosTelemetryRepository.setHeadlights(!SeltosTelemetryRepository.headlightsOn.value)
    }

    fun cycleAmbientMood() {
        val moods = AmbientMood.entries
        val nextIdx = (moods.indexOf(_uiState.value.ambientMood) + 1) % moods.size
        selectAmbientMood(moods[nextIdx])
    }

    fun selectAmbientMood(mood: AmbientMood) {
        SeltosTelemetryRepository.setAmbientMood(mood)
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_AMBIENT_MOOD] = mood.name }
        }
    }

    fun toggleDoor(zone: String) {
        SeltosTelemetryRepository.updateDoors { d ->
            when (zone) {
                "FL" -> d.copy(frontLeftOpen = !d.frontLeftOpen)
                "FR" -> d.copy(frontRightOpen = !d.frontRightOpen)
                "RL" -> d.copy(rearLeftOpen = !d.rearLeftOpen)
                "RR" -> d.copy(rearRightOpen = !d.rearRightOpen)
                "TRUNK" -> d.copy(trunkOpen = !d.trunkOpen)
                "LOCK" -> d.copy(doorsLocked = !d.doorsLocked)
                else -> d
            }
        }
    }

    fun setScreenBrightness(value: Float) {
        _uiState.update { it.copy(screenBrightness = value.coerceIn(0.1f, 1f)) }
    }

    fun setMediaVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _uiState.update { it.copy(mediaVolume = clamped) }
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager?.let {
            val max = it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            it.setStreamVolume(AudioManager.STREAM_MUSIC, (clamped * max).toInt(), 0)
        }
    }

    fun toggleOledNightDimmer() {
        val next = !_uiState.value.oledNightDimmer
        _uiState.update { it.copy(oledNightDimmer = next) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_OLED_DIMMER] = next }
        }
    }

    fun toggleKeepScreenAwake() {
        _uiState.update { it.copy(keepScreenAwake = !it.keepScreenAwake) }
    }

    fun toggleBackgroundPlayback() {
        _uiState.update { it.copy(backgroundPlaybackEnabled = !it.backgroundPlaybackEnabled) }
    }

    fun setObdSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showObdSheet = visible) }
    }

    fun startObdBleScan() {
        Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_START_SCAN)
    }

    fun stopObdBleScan() {
        Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_STOP_SCAN)
    }

    fun connectObdBleDevice(address: String, name: String) {
        Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_CONNECT, address, name)
    }

    fun disconnectObdBle() {
        Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_DISCONNECT)
        Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_STOP_DEMO)
    }

    fun toggleObdDemoMode() {
        if (_uiState.value.obd.demoMode) {
            Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_STOP_DEMO)
        } else {
            Obd2BleService.sendAction(appContext, Obd2BleService.ACTION_START_DEMO)
        }
    }

    fun setDualPrimaryModule(module: DualViewModule) {
        _uiState.update { it.copy(dualPrimaryModule = module) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_DUAL_PRIMARY] = module.name }
        }
    }

    fun setDualSecondaryModule(module: DualViewModule) {
        _uiState.update { it.copy(dualSecondaryModule = module) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_DUAL_SECONDARY] = module.name }
        }
    }

    fun toggleDualOrientation() {
        val next = !_uiState.value.dualHorizontalSplit
        _uiState.update { it.copy(dualHorizontalSplit = next) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_DUAL_HORIZONTAL] = next }
        }
    }

    fun updateDualInnerRatio(delta: Float) {
        val next = (_uiState.value.dualInnerRatio + delta).coerceIn(0.30f, 0.70f)
        _uiState.update { it.copy(dualInnerRatio = next) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_DUAL_INNER_RATIO] = next }
        }
    }

    fun setMapEngineMode(mode: MapEngineMode) {
        _uiState.update { it.copy(mapEngineMode = mode) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_MAP_MODE] = mode.name }
        }
    }

    fun setBrowserAgent(profile: BrowserAgentProfile) {
        _uiState.update { it.copy(browserAgent = profile) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_BROWSER_AGENT] = profile.name }
        }
    }

    fun selectMediaItem(entry: MediaItemEntry) {
        _uiState.update {
            it.copy(
                currentMediaTitle = entry.title,
                currentMediaUri = entry.uri
            )
        }
    }

    fun addCustomMediaUri(title: String, uri: String) {
        val cleanUri = uri.trim()
        if (cleanUri.isBlank()) return
        val type = when {
            cleanUri.contains(".m3u8", ignoreCase = true) -> MediaSourceType.IPTV_HLS
            cleanUri.startsWith("content://") || cleanUri.startsWith("file://") -> MediaSourceType.LOCAL_USB
            else -> MediaSourceType.DIRECT_URL
        }
        val entry = MediaItemEntry(
            id = "custom_${System.currentTimeMillis()}",
            title = title.ifBlank { cleanUri.substringAfterLast('/').ifBlank { "Stream" } },
            uri = cleanUri,
            type = type,
            group = if (type == MediaSourceType.IPTV_HLS) "IPTV" else "Local"
        )
        _uiState.update {
            it.copy(
                mediaPlaylist = listOf(entry) + it.mediaPlaylist,
                currentMediaTitle = entry.title,
                currentMediaUri = entry.uri
            )
        }
    }

    fun loadM3uPlaylistFromText(rawM3u: String) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.Default) {
                IptvPlaylistParser.parseM3uContent(rawM3u)
            }
            if (parsed.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        mediaPlaylist = parsed + it.mediaPlaylist,
                        currentMediaTitle = parsed.first().title,
                        currentMediaUri = parsed.first().uri,
                        toastMessage = "${parsed.size} canales IPTV"
                    )
                }
            } else {
                showToast("Sin canales M3U válidos")
            }
        }
    }

    fun navigateWebUrl(url: String) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) {
            url.trim()
        } else {
            "https://${url.trim()}"
        }
        _uiState.update { it.copy(webCurrentUrl = normalized) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { it[KEY_WEB_URL] = normalized }
        }
    }

    fun toggleAdBlock() {
        _uiState.update { it.copy(adBlockEnabled = !it.adBlockEnabled) }
    }

    fun openUrlInExternalBrowser(url: String, packageName: String? = null) {
        val ok = AppLauncherHelper.openUrlInBrowser(
            context = appContext,
            url = url,
            browserPackageName = packageName,
            splitScreen = true
        )
        if (!ok) {
            showToast("Sin navegador externo disponible")
        }
    }

    fun setMyQConfigVisible(visible: Boolean) {
        _uiState.update { it.copy(showMyQConfigDialog = visible) }
    }

    fun configureMyQ(mode: MyQConnectionMode, bridgeUrl: String, bearerToken: String) {
        SeltosTelemetryRepository.updateMyQ {
            it.copy(
                mode = mode,
                localBridgeUrl = bridgeUrl.trim(),
                bearerToken = bearerToken.trim(),
                statusMessage = mode.label
            )
        }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { prefs ->
                prefs[KEY_MYQ_MODE] = mode.name
                prefs[KEY_MYQ_BRIDGE_URL] = bridgeUrl.trim()
            }
        }
        if (mode == MyQConnectionMode.CLOUD_MYQ && bearerToken.isNotBlank()) {
            myQClient.fetchMyQCloudDevices(bearerToken)
        }
    }

    fun triggerMyQDoor(command: MyQProtocolClient.DoorCommand) {
        myQClient.executeDoorCommand(command)
    }

    fun toggleMyQGarageLight() {
        myQClient.toggleGarageLight()
    }

    fun launchAppInSplitScreen(packageName: String) {
        val launched = AppLauncherHelper.launchInSplitScreen(appContext, packageName)
        if (!launched) {
            showToast("No se pudo abrir $packageName")
        }
    }

    fun launchExternalNavigation() {
        val ok = AppLauncherHelper.launchNavigationSplit(appContext)
        if (!ok) {
            selectTab(StageTab.MAP_NAV)
        }
    }

    // --- SeltosOs Pro: personalización ---
    fun selectCabinTheme(theme: CabinTheme) {
        _uiState.update { it.copy(cabinTheme = theme) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_CABIN_THEME] = theme.name } }
    }

    fun selectAccentColor(accent: AccentColor) {
        _uiState.update { it.copy(accentColor = accent) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_ACCENT] = accent.name } }
    }

    fun selectDockPosition(position: DockPosition) {
        _uiState.update { it.copy(dockPosition = position) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_DOCK_POSITION] = position.name } }
    }

    fun selectIconPack(pack: IconPack) {
        _uiState.update { it.copy(iconPack = pack) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_ICON_PACK] = pack.name } }
    }

    /** Botones del dock reasignables: rota el módulo del slot indicado. */
    fun cycleDockSlot(slotIndex: Int) {
        val slots = _uiState.value.dockSlots.toMutableList()
        if (slotIndex !in slots.indices) return
        val tabs = StageTab.entries
        slots[slotIndex] = tabs[(tabs.indexOf(slots[slotIndex]) + 1) % tabs.size]
        _uiState.update { it.copy(dockSlots = slots) }
        viewModelScope.launch {
            appContext.seltosDataStore.edit {
                it[KEY_DOCK_SLOTS] = slots.joinToString(",") { tab -> tab.name }
            }
        }
    }

    fun toggleVoiceGuide() {
        val next = !_uiState.value.voiceGuideEnabled
        _uiState.update { it.copy(voiceGuideEnabled = next) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_VOICE_GUIDE] = next } }
        if (next) voiceGuide.speak("Guía de voz activada")
    }

    // --- Navegación por voz ---
    fun setNavDestination(name: String, latitude: Double, longitude: Double) {
        navigationGuide.setDestination(NavigationGuide.Destination(name, latitude, longitude))
        _uiState.update { it.copy(navDestinationName = name, navInstruction = "Ruta a $name") }
    }

    fun clearNavDestination() {
        navigationGuide.clearDestination()
        _uiState.update { it.copy(navDestinationName = null, navInstruction = null) }
    }

    // --- OBD-II transportes ELM327 ---
    fun selectObdTransport(transport: ObdTransport) {
        _uiState.update { it.copy(obdTransport = transport) }
    }

    fun connectElm327() {
        val transport = _uiState.value.obdTransport
        if (transport == ObdTransport.BLE) {
            setObdSheetVisible(true)
            return
        }
        if (transport == ObdTransport.SIMULATED) {
            if (!_uiState.value.obd.demoMode) toggleObdDemoMode()
            return
        }
        viewModelScope.launch {
            SeltosTelemetryRepository.updateObd {
                it.copy(connecting = true, statusNote = "Conectando ELM327 ${transport.label}…")
            }
            val channel = when (transport) {
                ObdTransport.CLASSIC_BT -> Elm327Transports.connectClassicBluetooth(appContext)
                ObdTransport.WIFI -> Elm327Transports.connectWifi(
                    _uiState.value.obdWifiHost, _uiState.value.obdWifiPort
                )
                ObdTransport.USB_SERIAL -> Elm327Transports.connectUsbSerial(appContext)
                else -> null
            }
            if (channel == null) {
                SeltosTelemetryRepository.updateObd {
                    it.copy(
                        connecting = false,
                        statusNote = when (transport) {
                            ObdTransport.USB_SERIAL ->
                                "USB: conecta el adaptador y concede el permiso, luego reintenta"
                            ObdTransport.CLASSIC_BT ->
                                "Bluetooth clásico: empareja primero el ELM327 en ajustes"
                            else -> "Wi-Fi: revisa que estés en la red del ELM327"
                        }
                    )
                }
                return@launch
            }
            elmSession?.stop()
            elmSession = Elm327Session(channel, transport.label) { codes ->
                _uiState.update { it.copy(dtcCodes = codes) }
                if (codes.isEmpty()) {
                    showToast("Sin códigos DTC almacenados")
                } else {
                    showToast("${codes.size} código(s) DTC: ${codes.joinToString()}")
                }
            }.also { it.start(viewModelScope) }
        }
    }

    fun disconnectElm327() {
        elmSession?.stop()
        elmSession = null
        if (_uiState.value.obd.demoMode) toggleObdDemoMode()
    }

    fun readDtcCodes() {
        val session = elmSession
        if (session == null) {
            showToast("Conecta el ELM327 (clásico/Wi-Fi/USB) para leer DTC")
            return
        }
        viewModelScope.launch { session.readDtcCodes() }
    }

    fun speakDtc(code: String) {
        val entry = com.jchicoa.seltosos.obd.DtcDatabase.find(code)
        if (entry != null) {
            voiceGuide.readDtc(entry.code, entry.titleEs, entry.descriptionEs)
        } else {
            voiceGuide.speak("Código ${code.map { it.toString() }.joinToString(" ")}, sin descripción en la base offline")
        }
    }

    // --- Mantenimiento ---
    fun setOdometerKm(km: Int) {
        _uiState.update { it.copy(odometerKm = km.coerceAtLeast(0)) }
        viewModelScope.launch { appContext.seltosDataStore.edit { it[KEY_ODOMETER] = km } }
    }

    fun markMaintenanceDone(itemId: String) {
        val today = java.time.LocalDate.now().toEpochDay()
        val odometer = _uiState.value.odometerKm
        _uiState.update { state ->
            state.copy(
                maintenance = state.maintenance.map { item ->
                    if (item.id == itemId) {
                        item.copy(lastServiceKm = odometer, lastServiceEpochDay = today)
                    } else {
                        item
                    }
                }
            )
        }
        viewModelScope.launch {
            appContext.seltosDataStore.edit { prefs ->
                prefs[intPreferencesKey("maint_km_$itemId")] = odometer
                prefs[longPreferencesKey("maint_day_$itemId")] = today
            }
        }
        showToast("Servicio registrado")
    }

    // --- Mapas offline ---
    fun refreshOfflinePackages() {
        viewModelScope.launch(Dispatchers.IO) {
            val scanned = _uiState.value.offlinePackages.map { pkg ->
                OfflineMapManager.scanPackage(appContext, pkg)
            }
            _uiState.update { it.copy(offlinePackages = scanned) }
        }
    }

    fun downloadOfflinePackage(packageId: String) {
        val pkg = _uiState.value.offlinePackages.firstOrNull { it.id == packageId } ?: return
        offlineDownloadJob?.cancel()
        offlineDownloadJob = viewModelScope.launch {
            OfflineMapManager.downloadPackage(appContext, pkg) { updated ->
                _uiState.update { state ->
                    state.copy(
                        offlinePackages = state.offlinePackages.map {
                            if (it.id == packageId) updated else it
                        }
                    )
                }
            }
            showToast("Paquete ${pkg.name} listo")
        }
    }

    fun deleteOfflinePackage(packageId: String) {
        val pkg = _uiState.value.offlinePackages.firstOrNull { it.id == packageId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val cleared = OfflineMapManager.deletePackage(appContext, pkg)
            _uiState.update { state ->
                state.copy(
                    offlinePackages = state.offlinePackages.map {
                        if (it.id == packageId) cleared else it
                    }
                )
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        elmSession?.stop()
        voiceGuide.shutdown()
        locationManager.stopUpdates()
        super.onCleared()
    }

    companion object {
        private val KEY_SPEED_UNIT = stringPreferencesKey("speed_unit")
        private val KEY_AMBIENT_MOOD = stringPreferencesKey("ambient_mood")
        private val KEY_SPLIT_RATIO = floatPreferencesKey("split_ratio")
        private val KEY_DOCK_COLLAPSED = booleanPreferencesKey("dock_collapsed")
        private val KEY_ACTIVE_TAB = stringPreferencesKey("active_tab")
        private val KEY_DUAL_PRIMARY = stringPreferencesKey("dual_primary")
        private val KEY_DUAL_SECONDARY = stringPreferencesKey("dual_secondary")
        private val KEY_DUAL_HORIZONTAL = booleanPreferencesKey("dual_horizontal")
        private val KEY_DUAL_INNER_RATIO = floatPreferencesKey("dual_inner_ratio")
        private val KEY_MAP_MODE = stringPreferencesKey("map_mode")
        private val KEY_BROWSER_AGENT = stringPreferencesKey("browser_agent")
        private val KEY_WEB_URL = stringPreferencesKey("web_url")
        private val KEY_OLED_DIMMER = booleanPreferencesKey("oled_dimmer")
        private val KEY_MYQ_MODE = stringPreferencesKey("myq_mode")
        private val KEY_MYQ_BRIDGE_URL = stringPreferencesKey("myq_bridge_url")
        private val KEY_CABIN_THEME = stringPreferencesKey("cabin_theme")
        private val KEY_ACCENT = stringPreferencesKey("accent_color")
        private val KEY_DOCK_POSITION = stringPreferencesKey("dock_position")
        private val KEY_DOCK_SLOTS = stringPreferencesKey("dock_slots")
        private val KEY_ICON_PACK = stringPreferencesKey("icon_pack")
        private val KEY_VOICE_GUIDE = booleanPreferencesKey("voice_guide")
        private val KEY_ODOMETER = intPreferencesKey("odometer_km")
    }
}
