package com.jchicoa.seltosos

import android.Manifest
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import com.jchicoa.seltosos.native.NativeEngineBridge
import com.jchicoa.seltosos.ui.screens.TeslaSplitDashboard
import com.jchicoa.seltosos.ui.theme.SeltosOsProTheme
import com.jchicoa.seltosos.viewmodel.SeltosTelemetryViewModel

/**
 * SeltosOs Pro — cabina horizontal inmersiva para Kia Seltos EX 2021
 * (Gen2V 8" 1280×480). Sin barra nativa; PiP para video en ruta.
 */
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: SeltosTelemetryViewModel

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            viewModel.startLocationTelemetry()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enterImmersiveMode()

        // Fallback seguro: si falta el render de la Seltos negra, la cabina
        // usa el gráfico vectorial en vez de crashear.
        val renderId = resources.getIdentifier(
            "seltos_negra_render", "drawable", packageName
        )
        if (renderId == 0) {
            Log.w("SeltosOsPro", "seltos_negra_render no encontrado; usando fallback vectorial")
        }
        Log.i(
            "SeltosOsPro",
            "Motor nativo: ${NativeEngineBridge.statusLabel(applicationInfo.nativeLibraryDir)}"
        )

        viewModel = ViewModelProvider(this)[SeltosTelemetryViewModel::class.java]
        requestRuntimePermissions()

        setContent {
            val state by viewModel.uiState.collectAsState()
            SeltosOsProTheme(
                cabinTheme = state.cabinTheme,
                accent = state.accentColor
            ) {
                TeslaSplitDashboard(
                    state = state,
                    viewModel = viewModel,
                    onEnterPip = { enterPictureInPicture() },
                    onRequestBleScanPermissions = { requestBlePermissions() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        if (hasLocationPermission()) viewModel.startLocationTelemetry()
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun enterPictureInPicture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (!hasLocationPermission()) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) permissionLauncher.launch(needed.toTypedArray())
    }

    private fun requestBlePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            )
        }
    }
}
