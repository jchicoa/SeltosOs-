package com.jchicoa.seltosos.obd

import com.jchicoa.seltosos.model.DtcEntry

/**
 * Base offline en español de códigos DTC (genéricos SAE + frecuentes
 * Kia/Hyundai). Sin red: todo vive en la app.
 */
object DtcDatabase {

    val entries: List<DtcEntry> = listOf(
        DtcEntry("P0115", "Sensor de temperatura del refrigerante",
            "Circuito del sensor ECT fuera de rango. Revisa sensor, conector y cableado; puede afectar arranque y consumo.", "Alta"),
        DtcEntry("P0171", "Mezcla pobre (banco 1)",
            "El motor recibe demasiado aire o poco combustible. Revisa fugas de vacío, sensor MAF, presión de combustible e inyectores.", "Media"),
        DtcEntry("P0172", "Mezcla rica (banco 1)",
            "Exceso de combustible. Revisa sensor MAF, regulador de presión, inyectores con fuga y filtro de aire.", "Media"),
        DtcEntry("P0300", "Fallo de encendido aleatorio",
            "Misfire en varios cilindros. Revisa bujías, bobinas, inyectores y compresión; no fuerces el motor.", "Alta"),
        DtcEntry("P0301", "Fallo de encendido cilindro 1",
            "Misfire en el cilindro 1. Intercambia bobina/bujía para aislar la falla.", "Alta"),
        DtcEntry("P0302", "Fallo de encendido cilindro 2",
            "Misfire en el cilindro 2. Intercambia bobina/bujía para aislar la falla.", "Alta"),
        DtcEntry("P0303", "Fallo de encendido cilindro 3",
            "Misfire en el cilindro 3. Intercambia bobina/bujía para aislar la falla.", "Alta"),
        DtcEntry("P0304", "Fallo de encendido cilindro 4",
            "Misfire en el cilindro 4. Intercambia bobina/bujía para aislar la falla.", "Alta"),
        DtcEntry("P0420", "Eficiencia del catalizador baja (banco 1)",
            "El catalizador no convierte como debe. Revisa sensores de oxígeno, fugas de escape y misfires previos.", "Media"),
        DtcEntry("P0430", "Eficiencia del catalizador baja (banco 2)",
            "Igual que P0420 en el banco 2. Revisa sensores O2 y fugas de escape.", "Media"),
        DtcEntry("P0562", "Voltaje del sistema bajo",
            "Voltaje de alimentación de la ECU bajo. Revisa batería, alternador, terminales y tierras.", "Alta"),
        DtcEntry("P0563", "Voltaje del sistema alto",
            "Sobrevoltaje en el sistema. Revisa regulador del alternador de inmediato.", "Alta"),
        DtcEntry("U0100", "Pérdida de comunicación con la ECU",
            "Sin comunicación CAN con el módulo de control del motor. Revisa alimentación, tierras y bus CAN.", "Alta"),
        DtcEntry("U0101", "Pérdida de comunicación con la TCM",
            "Sin comunicación con el módulo de transmisión. Revisa conector y alimentación de la TCM.", "Alta"),
        DtcEntry("P0101", "Sensor MAF fuera de rango",
            "Flujo de aire medido no coincide con el esperado. Limpia o reemplaza el MAF y revisa admisión.", "Media"),
        DtcEntry("P0102", "Sensor MAF señal baja",
            "Señal del MAF demasiado baja. Revisa cableado, alimentación y el propio sensor.", "Media"),
        DtcEntry("P0128", "Temperatura del refrigerante baja",
            "El motor no alcanza temperatura de operación; termostato abierto es la causa típica.", "Baja"),
        DtcEntry("P0135", "Calentador del sensor O2 (banco 1 sensor 1)",
            "Falla el calentador del sensor de oxígeno delantero. Revisa fusible, cableado y sensor.", "Media"),
        DtcEntry("P0141", "Calentador del sensor O2 (banco 1 sensor 2)",
            "Falla el calentador del sensor de oxígeno trasero.", "Baja"),
        DtcEntry("P0325", "Sensor de detonación (knock)",
            "Circuito del sensor de golpeteo. Puede reducir avance de encendido y potencia.", "Media"),
        DtcEntry("P0335", "Sensor de posición del cigüeñal",
            "Sin señal del CKP: puede causar apagones o no arranque. Revisa sensor y su arnés.", "Alta"),
        DtcEntry("P0340", "Sensor de posición del árbol de levas",
            "Sin señal del CMP. Revisa sensor, sincronía y cableado.", "Alta"),
        DtcEntry("P0442", "Fuga pequeña en sistema EVAP",
            "Fuga pequeña de vapores de combustible. Primero revisa el tapón de gasolina.", "Baja"),
        DtcEntry("P0455", "Fuga grande en sistema EVAP",
            "Fuga grande EVAP: tapón flojo/ausente o manguera desconectada.", "Baja"),
        DtcEntry("P0507", "Ralentí más alto de lo esperado",
            "Revisa cuerpo de aceleración, fugas de vacío y válvula PCV.", "Media"),
        DtcEntry("P0700", "Falla de control de transmisión",
            "La TCM reporta una falla; lee los códigos específicos de transmisión.", "Alta"),
        DtcEntry("P0715", "Sensor de velocidad de entrada (turbina)",
            "Señal de velocidad de entrada de la transmisión fuera de rango.", "Media"),
        DtcEntry("P0720", "Sensor de velocidad de salida",
            "Señal de velocidad de salida de la transmisión fuera de rango.", "Media"),
        DtcEntry("P0730", "Relación de engranaje incorrecta",
            "La transmisión patina o no engrana la relación esperada. Revisa nivel y estado del ATF/CVT.", "Alta"),
        DtcEntry("P0011", "Sincronía del árbol de levas adelantada (banco 1)",
            "CVVT: revisa nivel/calidad de aceite, solenoide OCV y cadena de distribución.", "Media"),
        DtcEntry("P0014", "Sincronía del árbol de escape adelantada",
            "CVVT de escape: aceite, solenoide OCV o cadena.", "Media"),
        DtcEntry("P0021", "Sincronía del árbol de levas adelantada (banco 2)",
            "CVVT banco 2: aceite, solenoide OCV o cadena.", "Media"),
        DtcEntry("P0087", "Presión del riel de combustible baja",
            "Revisa bomba de baja/alta presión, filtro y sensor de presión (GDI).", "Alta"),
        DtcEntry("P0191", "Sensor de presión del riel fuera de rango",
            "Señal del sensor de presión de combustible incoherente.", "Media"),
        DtcEntry("P0261", "Inyector cilindro 1 circuito bajo",
            "Falla eléctrica del inyector 1. Revisa arnés y resistencia del inyector.", "Alta"),
        DtcEntry("P0446", "Control de ventilación EVAP",
            "Válvula de ventilación del canister atascada o circuito abierto.", "Baja"),
        DtcEntry("P0463", "Sensor de nivel de combustible señal alta",
            "El flotador/sensor de nivel marca fuera de rango.", "Baja"),
        DtcEntry("P0500", "Sensor de velocidad del vehículo",
            "Sin señal de velocidad: afecta velocímetro, crucero y cambios.", "Media"),
        DtcEntry("P0606", "Procesador de la ECU",
            "Falla interna de la ECU. Verifica alimentación/tierras antes de reemplazar.", "Alta"),
        DtcEntry("P0620", "Control del alternador",
            "Falla en el circuito de control del alternador; riesgo de descarga de batería.", "Alta"),
        DtcEntry("P0642", "Voltaje de referencia de sensores bajo",
            "Referencia de 5 V caída: un sensor en corto puede tumbar varios.", "Alta"),
        DtcEntry("P0650", "Circuito de la lámpara MIL",
            "Falla del testigo Check Engine en el tablero.", "Baja"),
        DtcEntry("P0705", "Sensor de rango de transmisión (PRNDL)",
            "La ECU no sabe en qué posición está la palanca. Revisa interruptor inhibidor.", "Alta"),
        DtcEntry("P0741", "Embrague del convertidor de par",
            "El TCC no acopla como se espera; revisa solenoide y fluido.", "Media"),
        DtcEntry("P0841", "Sensor de presión de fluido de transmisión",
            "Señal de presión ATF incoherente.", "Media"),
        DtcEntry("P1101", "Flujo de aire / ralentí (Kia/Hyundai)",
            "Frecuentemente cuerpo de aceleración sucio o fuga de admisión; limpia y reaprende ralentí.", "Media"),
        DtcEntry("P1326", "Sensor de detonación / protección de motor (Kia/Hyundai)",
            "Estrategia de protección por golpeteo en motores Theta/Gamma: acude a agencia, no fuerces el motor.", "Alta"),
        DtcEntry("P2004", "Mariposas de admisión (IMRC) atascadas abiertas",
            "Revisa actuador y varillaje de las mariposas de admisión variable.", "Media"),
        DtcEntry("P2015", "Sensor de posición IMRC",
            "Señal del sensor de mariposas de admisión fuera de rango.", "Baja"),
        DtcEntry("P2187", "Mezcla pobre en ralentí (banco 1)",
            "Fuga de vacío o PCV; muy común con mangueras cuarteadas.", "Media"),
        DtcEntry("P2195", "Sensor O2 atascado en pobre (banco 1 sensor 1)",
            "El sensor delantero no oscila; revisa mezcla real antes de cambiarlo.", "Media"),
        DtcEntry("P2270", "Sensor O2 atascado en pobre (banco 1 sensor 2)",
            "Sensor trasero fijo en pobre; posible fuga de escape o catalizador.", "Baja"),
        DtcEntry("C0035", "Sensor de velocidad rueda delantera izquierda",
            "ABS: revisa sensor, aro dentado y cableado de la rueda.", "Media"),
        DtcEntry("C0040", "Sensor de velocidad rueda delantera derecha",
            "ABS: revisa sensor, aro dentado y cableado de la rueda.", "Media"),
        DtcEntry("C0050", "Sensor de velocidad rueda trasera derecha",
            "ABS: revisa sensor y cableado trasero.", "Media"),
        DtcEntry("C0060", "Sensor de velocidad rueda trasera izquierda",
            "ABS: revisa sensor y cableado trasero.", "Media"),
        DtcEntry("C1200", "Sensor de velocidad de rueda (genérico ABS)",
            "Falla de señal de rueda en el sistema ABS/ESC.", "Media"),
        DtcEntry("B1329", "Voltaje de alimentación del módulo bajo (carrocería)",
            "Alimentación baja a un módulo de carrocería; revisa batería y fusibles.", "Media"),
        DtcEntry("U0121", "Pérdida de comunicación con ABS/ESC",
            "Sin CAN con el módulo ABS/ESC; revisa alimentación y bus.", "Alta"),
        DtcEntry("U0155", "Pérdida de comunicación con el tablero",
            "Sin CAN con el clúster de instrumentos.", "Media")
    )

    private val byCode = entries.associateBy { it.code }

    fun find(code: String): DtcEntry? = byCode[code.trim().uppercase()]

    fun search(query: String): List<DtcEntry> {
        val q = query.trim().uppercase()
        if (q.isEmpty()) return entries
        return entries.filter {
            it.code.contains(q) || it.titleEs.uppercase().contains(q)
        }
    }

    /**
     * Decodifica la respuesta del modo 03 (43 ...) de ELM327 a códigos DTC.
     * Cada par de bytes: bits altos = letra (P/C/B/U), resto = dígitos hex.
     */
    fun parseMode03Response(raw: String): List<String> {
        val hex = raw.uppercase().replace(Regex("[^0-9A-F]"), "")
        val start = hex.indexOf("43")
        if (start < 0) return emptyList()
        val payload = hex.substring(start + 2)
        val codes = mutableListOf<String>()
        var i = 0
        while (i + 4 <= payload.length) {
            val chunk = payload.substring(i, i + 4)
            i += 4
            if (chunk == "0000") continue
            val first = chunk[0].digitToIntOrNull(16) ?: continue
            val letter = when (first shr 2) {
                0 -> 'P'; 1 -> 'C'; 2 -> 'B'; else -> 'U'
            }
            val second = (first and 0x3).toString()
            codes.add("$letter$second${chunk.substring(1)}")
        }
        return codes.distinct()
    }
}
