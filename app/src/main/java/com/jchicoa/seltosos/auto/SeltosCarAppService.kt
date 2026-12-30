package com.jchicoa.seltosos.auto

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import com.jchicoa.seltosos.model.MyQDoorState
import com.jchicoa.seltosos.myq.MyQProtocolClient
import com.jchicoa.seltosos.telemetry.SeltosTelemetryRepository
import java.util.Locale

/**
 * Android Auto de SeltosOs Pro: servicio aislado y ligero (plantillas),
 * separado de WebView/Surface pesados para evitar pantalla negra o
 * desconexiones en el host Gen2V. PaneTemplate con telemetría en vivo,
 * estado del garaje y acción de actualización.
 */
class SeltosCarAppService : CarAppService() {

    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = SeltosCarSession()
}

class SeltosCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = SeltosCarScreen(carContext)
}

class SeltosCarScreen(carContext: androidx.car.app.CarContext) : Screen(carContext) {

    private val myQClient = MyQProtocolClient()

    override fun onGetTemplate(): Template {
        val gps = SeltosTelemetryRepository.gps.value
        val obd = SeltosTelemetryRepository.obd.value
        val myQ = SeltosTelemetryRepository.myQ.value
        val doors = SeltosTelemetryRepository.doorStatus.value

        val speedText = if (obd.connected) {
            "${obd.speedKmh} km/h · ${obd.rpm} rpm"
        } else {
            "${gps.speedKmh} km/h (GPS)"
        }
        val engineText = if (obd.connected) {
            "Refrigerante ${obd.coolantTempC} °C · " +
                String.format(Locale.US, "%.1f V", obd.batteryVoltage) +
                " · Carga ${obd.engineLoadPct}%"
        } else {
            "OBD-II sin conectar"
        }
        val lockText = if (doors.doorsLocked) "CERRADO" else "ABIERTO"
        val gearText = if (gps.speedKmh > 0 || obd.speedKmh > 0) "D" else "P"

        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("SeltosOs Pro · Kia Seltos EX 2021")
                    .addText(speedText)
                    .addText(engineText)
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Vehículo")
                    .addText("Marcha $gearText · Neumáticos 35 PSI · Seguros $lockText")
                    .addText(
                        if (gps.hasGpsLock) gps.formattedCoordinates
                        else "Esperando señal GPS"
                    )
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Garaje MyQ")
                    .addText(myQ.doorState.label)
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Actualizar")
                    .setOnClickListener { invalidate() }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(
                        if (myQ.doorState == MyQDoorState.OPEN) "Cerrar garaje"
                        else "Abrir garaje"
                    )
                    .setOnClickListener {
                        val cmd = if (SeltosTelemetryRepository.myQ.value.doorState ==
                            MyQDoorState.OPEN
                        ) {
                            MyQProtocolClient.DoorCommand.CLOSE
                        } else {
                            MyQProtocolClient.DoorCommand.OPEN
                        }
                        myQClient.executeDoorCommand(cmd)
                        invalidate()
                    }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("SeltosOs")
            .setHeaderAction(Action.APP_ICON)
            .build()
    }
}
