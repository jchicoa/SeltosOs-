package com.jchicoa.seltosos.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Motor de voz SeltosOs Pro (TTS es-MX): navegación paso a paso, alertas
 * OBD-II (sobrecalentamiento / bajo voltaje) y lectura de códigos DTC.
 */
class VoiceGuide(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    @Volatile private var ready = false
    private var lastAlertAtMs = 0L
    private var lastManeuver: String? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val engine = tts ?: return
        val result = engine.setLanguage(Locale("es", "MX"))
        ready = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
        if (!ready) {
            // Respaldo: español genérico si el paquete es-MX no está instalado
            ready = engine.setLanguage(Locale("es")) >= TextToSpeech.LANG_AVAILABLE
        }
        engine.setSpeechRate(1.0f)
        engine.setPitch(1.0f)
    }

    fun speak(text: String, flush: Boolean = false) {
        if (!ready || text.isBlank()) return
        tts?.speak(
            text,
            if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
            null,
            "seltosos_${text.hashCode()}"
        )
    }

    /** Anuncio de maniobra de navegación; no repite la misma instrucción. */
    fun announceManeuver(instruction: String, distanceMeters: Int) {
        val key = "$instruction@$distanceMeters"
        if (key == lastManeuver) return
        lastManeuver = key
        val distance = when {
            distanceMeters >= 1000 ->
                "En ${"%.1f".format(distanceMeters / 1000f)} kilómetros"
            distanceMeters > 0 -> "En $distanceMeters metros"
            else -> "Ahora"
        }
        speak("$distance, $instruction")
    }

    fun announceRecalculating() {
        lastManeuver = null
        speak("Recalculando ruta", flush = true)
    }

    /** Alertas de voz OBD con enfriamiento de 60 s para no saturar. */
    fun checkObdAlerts(coolantTempC: Int, batteryVoltage: Float, connected: Boolean) {
        if (!connected) return
        val now = System.currentTimeMillis()
        if (now - lastAlertAtMs < 60_000L) return
        when {
            coolantTempC >= 105 -> {
                lastAlertAtMs = now
                speak(
                    "Atención: temperatura del refrigerante alta, $coolantTempC grados. " +
                        "Reduce la carga del motor y revisa el sistema de enfriamiento.",
                    flush = true
                )
            }
            batteryVoltage in 1f..11.8f -> {
                lastAlertAtMs = now
                speak(
                    "Atención: voltaje de batería bajo, ${"%.1f".format(batteryVoltage)} voltios. " +
                        "Revisa batería y alternador.",
                    flush = true
                )
            }
        }
    }

    fun readDtc(code: String, titleEs: String, descriptionEs: String) {
        val spokenCode = code.map { it.toString() }.joinToString(" ")
        speak("Código $spokenCode. $titleEs. $descriptionEs", flush = true)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
