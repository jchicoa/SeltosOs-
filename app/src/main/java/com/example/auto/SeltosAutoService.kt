package com.example.auto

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

class SeltosAutoService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = object : Screen(carContext) {
            override fun onGetTemplate(): Template {
                val pane = Pane.Builder()
                    .addRow(Row.Builder().setTitle("Seltos EX 2021 · DashCore").addText("Mapas 2D/3D · OBD-II · LED").build())
                    .addRow(Row.Builder().setTitle("myQ Portón").addText("Abrir / Cerrar desde unidad").build())
                    .addRow(Row.Builder().setTitle("Radio & Media Deck").addText("Internet · USB · YouTube").build())
                    .build()
                return PaneTemplate.Builder(pane)
                    .setTitle("SeltosOs-")
                    .setHeaderAction(Action.APP_ICON)
                    .build()
            }
        }
    }
}
