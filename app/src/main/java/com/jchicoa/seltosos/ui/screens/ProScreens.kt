package com.jchicoa.seltosos.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jchicoa.seltosos.model.AccentColor
import com.jchicoa.seltosos.model.CabinTheme
import com.jchicoa.seltosos.model.DockPosition
import com.jchicoa.seltosos.model.IconPack
import com.jchicoa.seltosos.model.ObdSample
import com.jchicoa.seltosos.model.ObdTransport
import com.jchicoa.seltosos.model.SeltosDashboardUiState
import com.jchicoa.seltosos.obd.DtcDatabase
import com.jchicoa.seltosos.ui.components.LuxuryGauge
import com.jchicoa.seltosos.ui.theme.CarbonBorder
import com.jchicoa.seltosos.ui.theme.CarbonElevated
import com.jchicoa.seltosos.ui.theme.CarbonSurface
import com.jchicoa.seltosos.ui.theme.ObsidianBg
import com.jchicoa.seltosos.ui.theme.PemexGold
import com.jchicoa.seltosos.ui.theme.PemexRed
import com.jchicoa.seltosos.ui.theme.SlateLabel
import com.jchicoa.seltosos.ui.theme.TelemetryWhite
import com.jchicoa.seltosos.viewmodel.SeltosTelemetryViewModel
import java.time.LocalDate
import java.util.Locale

@Composable
private fun ProCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonSurface)
            .border(1.dp, CarbonBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = TelemetryWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun ChipRow(
    labels: List<String>,
    selectedIndex: Int,
    accent: Color,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.chunked(4).forEachIndexed { rowIndex, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEachIndexed { colIndex, label ->
                    val index = rowIndex * 4 + colIndex
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) accent.copy(alpha = 0.22f) else CarbonElevated)
                            .border(1.dp, if (selected) accent else CarbonBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelect(index) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) TelemetryWhite else SlateLabel,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/** Ajustes SeltosOs Pro: temas, acentos, dock, iconos y voz. */
@Composable
fun SettingsScreen(
    state: SeltosDashboardUiState,
    viewModel: SeltosTelemetryViewModel,
    modifier: Modifier = Modifier
) {
    val accent = state.accentColor.color
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ProCard("Tema de cabina (7)") {
                ChipRow(
                    labels = CabinTheme.entries.map { it.displayName },
                    selectedIndex = CabinTheme.entries.indexOf(state.cabinTheme),
                    accent = accent,
                    onSelect = { viewModel.selectCabinTheme(CabinTheme.entries[it]) }
                )
            }
        }
        item {
            ProCard("Color de acento (10)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccentColor.entries.chunked(5).forEach { chunk ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            chunk.forEach { option ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        viewModel.selectAccentColor(option)
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(option.color)
                                            .border(
                                                width = if (option == state.accentColor) 3.dp else 1.dp,
                                                color = if (option == state.accentColor) {
                                                    TelemetryWhite
                                                } else {
                                                    CarbonBorder
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                    Text(option.displayName, color = SlateLabel, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            ProCard("Dock") {
                ChipRow(
                    labels = DockPosition.entries.map { it.label },
                    selectedIndex = DockPosition.entries.indexOf(state.dockPosition),
                    accent = accent,
                    onSelect = { viewModel.selectDockPosition(DockPosition.entries[it]) }
                )
                Text(
                    "Botones del dock (toca para reasignar el módulo):",
                    color = SlateLabel, fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.dockSlots.forEachIndexed { index, tab ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CarbonElevated)
                                .border(1.dp, accent, RoundedCornerShape(10.dp))
                                .clickable { viewModel.cycleDockSlot(index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.title,
                                color = TelemetryWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item {
            ProCard("Paquete de iconos") {
                ChipRow(
                    labels = IconPack.entries.map { it.displayName },
                    selectedIndex = IconPack.entries.indexOf(state.iconPack),
                    accent = accent,
                    onSelect = { viewModel.selectIconPack(IconPack.entries[it]) }
                )
            }
        }
        item {
            ProCard("Guía de voz es-MX") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (state.voiceGuideEnabled) {
                            "Activada: navegación, alertas OBD y DTC"
                        } else {
                            "Desactivada"
                        },
                        color = SlateLabel, fontSize = 12.sp
                    )
                    Button(
                        onClick = { viewModel.toggleVoiceGuide() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent, contentColor = ObsidianBg
                        )
                    ) {
                        Text(if (state.voiceGuideEnabled) "Apagar" else "Encender")
                    }
                }
            }
        }
    }
}

/** Mantenimiento: aceite, neumáticos/rotación, filtros y póliza. */
@Composable
fun MaintenanceScreen(
    state: SeltosDashboardUiState,
    viewModel: SeltosTelemetryViewModel,
    modifier: Modifier = Modifier
) {
    var odometerText by remember(state.odometerKm) {
        mutableStateOf(if (state.odometerKm > 0) state.odometerKm.toString() else "")
    }
    val today = LocalDate.now().toEpochDay()
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ProCard("Odómetro") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Kilómetros actuales") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            odometerText.toIntOrNull()?.let { viewModel.setOdometerKm(it) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = state.accentColor.color,
                            contentColor = ObsidianBg
                        )
                    ) { Text("Guardar") }
                }
            }
        }
        items(state.maintenance, key = { it.id }) { item ->
            val kmLeft = item.kmRemaining(state.odometerKm)
            val daysLeft = item.daysRemaining(today)
            val due = (item.intervalKm > 0 && kmLeft <= 0) || daysLeft <= 0
            val soon = !due && ((item.intervalKm > 0 && kmLeft <= 1000) || daysLeft <= 30)
            ProCard(item.title) {
                Text(
                    text = buildString {
                        append("Cada ")
                        if (item.intervalKm > 0) append("${item.intervalKm} km / ")
                        append("${item.intervalMonths} meses")
                        if (item.lastServiceKm > 0) {
                            append(" · Último: ${item.lastServiceKm} km")
                        }
                    },
                    color = SlateLabel, fontSize = 12.sp
                )
                Text(
                    text = when {
                        item.lastServiceEpochDay == 0L -> "Sin registro: marca el servicio para empezar"
                        due -> "VENCIDO: ${if (item.intervalKm > 0) "$kmLeft km" else ""} / $daysLeft días"
                        else -> "Faltan ${if (item.intervalKm > 0) "$kmLeft km · " else ""}$daysLeft días"
                    },
                    color = when {
                        due -> PemexRed
                        soon -> PemexGold
                        else -> state.accentColor.color
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { viewModel.markMaintenanceDone(item.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Registrar servicio hoy", color = TelemetryWhite)
                }
            }
        }
    }
}

/** OBD-II: transportes ELM327, manómetros, gráficos y DTC con voz. */
@Composable
fun ObdDiagScreen(
    state: SeltosDashboardUiState,
    viewModel: SeltosTelemetryViewModel,
    onRequestBlePermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = state.accentColor.color
    var windowMinutes by remember { mutableIntStateOf(5) }
    var dtcQuery by remember { mutableStateOf("") }
    val obd = state.obd

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ProCard("Conexión ELM327") {
                ChipRow(
                    labels = ObdTransport.entries.map { it.label },
                    selectedIndex = ObdTransport.entries.indexOf(state.obdTransport),
                    accent = accent,
                    onSelect = { viewModel.selectObdTransport(ObdTransport.entries[it]) }
                )
                Text(obd.statusNote, color = accent, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (state.obdTransport == ObdTransport.BLE) {
                                onRequestBlePermissions()
                            }
                            viewModel.connectElm327()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent, contentColor = ObsidianBg
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            when {
                                obd.connecting -> "Conectando…"
                                obd.connected -> "Reconectar"
                                state.obdTransport == ObdTransport.SIMULATED -> "Coche simulado"
                                else -> "Conectar"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.disconnectElm327() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Desconectar", color = PemexRed) }
                }
                if (state.obdTransport == ObdTransport.WIFI) {
                    Text(
                        "Wi-Fi ELM327: ${state.obdWifiHost}:${state.obdWifiPort} " +
                            "(únete primero a la red del adaptador)",
                        color = SlateLabel, fontSize = 11.sp
                    )
                }
            }
        }
        item {
            ProCard("Telemetría en vivo") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LuxuryGauge(
                        value = obd.rpm.toFloat(), maxValue = 7000f,
                        label = "Motor", unit = "RPM", accent = accent
                    )
                    LuxuryGauge(
                        value = obd.coolantTempC.toFloat(), maxValue = 130f,
                        label = "Refrigerante", unit = "°C",
                        accent = if (obd.coolantTempC >= 105) PemexRed else accent
                    )
                    LuxuryGauge(
                        value = obd.batteryVoltage, maxValue = 16f,
                        label = "Batería/ECU", unit = "V", accent = accent,
                        valueText = String.format(Locale.US, "%.1f", obd.batteryVoltage)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text("Carga motor: ${obd.engineLoadPct}%", color = TelemetryWhite, fontSize = 13.sp)
                    Text(
                        "Consumo: ${String.format(Locale.US, "%.1f", obd.fuelEconomyLPer100Km)} L/100",
                        color = TelemetryWhite, fontSize = 13.sp
                    )
                    Text("Acelerador: ${obd.throttlePct}%", color = TelemetryWhite, fontSize = 13.sp)
                }
            }
        }
        item {
            ProCard("Gráficos en tiempo real") {
                ChipRow(
                    labels = listOf("1 min", "5 min", "15 min", "30 min"),
                    selectedIndex = listOf(1, 5, 15, 30).indexOf(windowMinutes),
                    accent = accent,
                    onSelect = { windowMinutes = listOf(1, 5, 15, 30)[it] }
                )
                ObdHistoryChart(
                    history = state.obdHistory,
                    windowMinutes = windowMinutes,
                    accent = accent
                )
                if (state.obdHistory.isEmpty()) {
                    Text(
                        "Sin muestras todavía: conecta el ELM327 o activa el coche simulado.",
                        color = SlateLabel, fontSize = 11.sp
                    )
                }
            }
        }
        item {
            ProCard("Códigos DTC (offline, en español)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.readDtcCodes() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent, contentColor = ObsidianBg
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text("Leer DTC del coche") }
                }
                if (state.dtcCodes.isNotEmpty()) {
                    Text(
                        "En el coche: ${state.dtcCodes.joinToString()}",
                        color = PemexGold, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
                OutlinedTextField(
                    value = dtcQuery,
                    onValueChange = { dtcQuery = it },
                    label = { Text("Buscar código (ej. P0420) o síntoma") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
        items(DtcDatabase.search(dtcQuery).take(30), key = { it.code }) { entry ->
            val inCar = entry.code in state.dtcCodes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (inCar) PemexRed.copy(alpha = 0.14f) else CarbonSurface)
                    .border(
                        1.dp,
                        if (inCar) PemexRed else CarbonBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { viewModel.speakDtc(entry.code) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${entry.code} · ${entry.titleEs}",
                        color = TelemetryWhite, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        entry.severity,
                        color = when (entry.severity) {
                            "Alta" -> PemexRed
                            "Media" -> PemexGold
                            else -> accent
                        },
                        fontSize = 11.sp, fontWeight = FontWeight.Bold
                    )
                }
                Text(entry.descriptionEs, color = SlateLabel, fontSize = 11.sp)
                Text("Toca para escuchar", color = accent, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ObdHistoryChart(
    history: List<ObdSample>,
    windowMinutes: Int,
    accent: Color
) {
    val now = System.currentTimeMillis()
    val cutoff = now - windowMinutes * 60_000L
    val samples = history.filter { it.timestampMs >= cutoff }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("— RPM", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("— Refrigerante °C", color = PemexRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("— Voltaje V", color = PemexGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF05070A))
                .border(1.dp, CarbonBorder, RoundedCornerShape(10.dp))
        ) {
            // Rejilla
            for (i in 1..3) {
                val y = size.height * i / 4f
                drawLine(Color(0xFF1C2531), Offset(0f, y), Offset(size.width, y), 1f)
            }
            if (samples.size < 2) return@Canvas
            fun series(values: List<Float>, max: Float, color: Color) {
                val path = Path()
                values.forEachIndexed { index, value ->
                    val x = size.width * index / (values.size - 1).coerceAtLeast(1)
                    val y = size.height - (value / max).coerceIn(0f, 1f) * (size.height - 12f) - 6f
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(width = 2.5f))
            }
            series(samples.map { it.rpm.toFloat() }, 7000f, accent)
            series(samples.map { it.coolantTempC.toFloat() }, 130f, PemexRed)
            series(samples.map { it.batteryVoltage }, 16f, PemexGold)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "${samples.size} muestras · ventana $windowMinutes min",
            color = SlateLabel, fontSize = 10.sp
        )
    }
}
