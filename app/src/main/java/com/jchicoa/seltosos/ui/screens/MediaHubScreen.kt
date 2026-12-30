package com.jchicoa.seltosos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jchicoa.seltosos.media.SeltosMediaService
import com.jchicoa.seltosos.media.UnrestrictedVideoPlayer
import com.jchicoa.seltosos.media.UnrestrictedWebHub
import com.jchicoa.seltosos.model.MediaSourceType
import com.jchicoa.seltosos.model.SeltosDashboardUiState
import com.jchicoa.seltosos.ui.theme.CarbonBorder
import com.jchicoa.seltosos.ui.theme.CarbonElevated
import com.jchicoa.seltosos.ui.theme.CarbonSurface
import com.jchicoa.seltosos.ui.theme.SlateLabel
import com.jchicoa.seltosos.ui.theme.TelemetryWhite
import com.jchicoa.seltosos.viewmodel.SeltosTelemetryViewModel

private enum class MediaTab(val title: String) {
    YOUTUBE("YouTube"),
    LOCAL_VIDEO("Video local"),
    IPTV("IPTV")
}

/**
 * Multimedia SeltosOs Pro: YouTube (WebView JS/DOM), video local
 * (SAF OpenDocument + Media3 ExoPlayer) e IPTV .m3u8 con canales
 * preconfigurados y URL editable. Sin restricción en marcha.
 * Al cambiar a YouTube, ExoPlayer se pausa; al salir, se libera el
 * listener en DisposableEffect del reproductor.
 */
@Composable
fun MediaHubScreen(
    state: SeltosDashboardUiState,
    viewModel: SeltosTelemetryViewModel,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableStateOf(MediaTab.IPTV) }
    val accent = state.accentColor.color

    LaunchedEffect(tab) {
        if (tab == MediaTab.YOUTUBE) {
            // Pausa automática de ExoPlayer al pasar a YouTube
            SeltosMediaService.sharedPlayer?.pause()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (!state.backgroundPlaybackEnabled) {
                SeltosMediaService.sharedPlayer?.pause()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CarbonSurface)
                .border(1.dp, CarbonBorder, RoundedCornerShape(12.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MediaTab.entries.forEach { mediaTab ->
                val selected = tab == mediaTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent.copy(alpha = 0.25f) else CarbonElevated)
                        .border(
                            1.dp,
                            if (selected) accent else CarbonBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { tab = mediaTab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        mediaTab.title,
                        color = if (selected) TelemetryWhite else SlateLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (tab) {
                MediaTab.YOUTUBE -> UnrestrictedWebHub(
                    currentUrl = if (state.webCurrentUrl.contains("youtube")) {
                        state.webCurrentUrl
                    } else {
                        "https://www.youtube.com/?app=desktop"
                    },
                    adBlockEnabled = state.adBlockEnabled,
                    browserAgent = state.browserAgent,
                    installedBrowsers = state.installedBrowsers,
                    showQuickCards = true,
                    onUrlChange = viewModel::navigateWebUrl,
                    onToggleAdBlock = viewModel::toggleAdBlock,
                    onSelectBrowserAgent = viewModel::setBrowserAgent,
                    onOpenInExternalBrowser = viewModel::openUrlInExternalBrowser
                )
                MediaTab.LOCAL_VIDEO, MediaTab.IPTV -> UnrestrictedVideoPlayer(
                    currentTitle = state.currentMediaTitle,
                    currentUri = state.currentMediaUri,
                    playlist = if (tab == MediaTab.IPTV) {
                        state.mediaPlaylist.filter {
                            it.type == MediaSourceType.IPTV_HLS || it.group == "IPTV"
                        }.ifEmpty { state.mediaPlaylist }
                    } else {
                        state.mediaPlaylist
                    },
                    brightness = state.screenBrightness,
                    volume = state.mediaVolume,
                    backgroundPlaybackEnabled = state.backgroundPlaybackEnabled,
                    onSelectMedia = viewModel::selectMediaItem,
                    onAddCustomMedia = viewModel::addCustomMediaUri,
                    onLoadM3uText = viewModel::loadM3uPlaylistFromText,
                    onBrightnessChange = viewModel::setScreenBrightness,
                    onVolumeChange = viewModel::setMediaVolume,
                    onEnterPip = onEnterPip
                )
            }
        }
    }
}
