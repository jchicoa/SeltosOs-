package com.jchicoa.seltosos.voice

import com.jchicoa.seltosos.model.GpsTelemetry
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Capa de voz de navegación sobre la posición GPS real: distancia y rumbo
 * al destino, anuncios por hitos de aproximación y recálculo cuando el
 * vehículo se aleja del destino (desvío). No inventa un router de calles:
 * la guía es por rumbo/distancia hasta integrar un motor de rutas offline.
 */
class NavigationGuide(private val voice: VoiceGuide) {

    data class Destination(val name: String, val latitude: Double, val longitude: Double)

    var destination: Destination? = null
        private set

    private var lastDistanceMeters: Double = Double.MAX_VALUE
    private var announcedMilestones = mutableSetOf<Int>()
    private var arrived = false

    fun setDestination(dest: Destination) {
        destination = dest
        lastDistanceMeters = Double.MAX_VALUE
        announcedMilestones.clear()
        arrived = false
        voice.speak("Destino fijado: ${dest.name}", flush = true)
    }

    fun clearDestination() {
        destination = null
        voice.speak("Navegación cancelada")
    }

    /** Devuelve instrucción legible para UI, o null sin destino. */
    fun onGpsUpdate(gps: GpsTelemetry): String? {
        val dest = destination ?: return null
        if (!gps.hasGpsLock) return "Esperando señal GPS…"
        val distance = haversineMeters(gps.latitude, gps.longitude, dest.latitude, dest.longitude)
        val bearing = bearingDeg(gps.latitude, gps.longitude, dest.latitude, dest.longitude)
        val relative = relativeDirection(gps.bearingDeg, bearing)

        if (distance < 60 && !arrived) {
            arrived = true
            voice.speak("Has llegado a ${dest.name}", flush = true)
            return "Llegaste a ${dest.name}"
        }

        // Recálculo: alejándose de forma sostenida del destino
        if (distance > lastDistanceMeters + 250 && distance > 500) {
            voice.announceRecalculating()
            lastDistanceMeters = distance
            voice.announceManeuver("gira $relative hacia ${dest.name}", distance.toInt())
            return "Recalculando… ${formatDistance(distance)} $relative"
        }
        lastDistanceMeters = minOf(lastDistanceMeters, distance)

        // Hitos de anuncio: 5 km, 2 km, 1 km, 500 m, 200 m
        for (milestone in listOf(5000, 2000, 1000, 500, 200)) {
            if (distance <= milestone && milestone !in announcedMilestones) {
                announcedMilestones.add(milestone)
                voice.announceManeuver("sigue $relative hacia ${dest.name}", distance.toInt())
                break
            }
        }
        return "${dest.name}: ${formatDistance(distance)} $relative"
    }

    private fun formatDistance(meters: Double): String =
        if (meters >= 1000) "%.1f km".format(meters / 1000.0) else "${meters.toInt()} m"

    private fun relativeDirection(headingDeg: Float, targetBearingDeg: Double): String {
        var diff = (targetBearingDeg - headingDeg) % 360.0
        if (diff > 180) diff -= 360.0
        if (diff < -180) diff += 360.0
        return when {
            diff in -25.0..25.0 -> "de frente"
            diff in 25.0..70.0 -> "a la derecha"
            diff in 70.0..115.0 -> "a tu derecha"
            diff in -70.0..-25.0 -> "a la izquierda"
            diff in -115.0..-70.0 -> "a tu izquierda"
            else -> "detrás, da la vuelta"
        }
    }

    companion object {
        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earth = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return earth * 2 * atan2(sqrt(a), sqrt(1 - a))
        }

        fun bearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(Math.toRadians(lat2))
            val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
                sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLon)
            return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        }
    }
}
