package com.example.native

import java.io.File

object NativeEngineBridge {
    private const val LIB_NAME = "dashcore_engine"
    var isLoaded: Boolean = false
        private set

    init {
        isLoaded = try {
            System.loadLibrary(LIB_NAME)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun statusLabel(nativeDir: String): String {
        val extraSo = File(nativeDir).listFiles()?.filter { it.extension == "so" }?.map { it.name } ?: emptyList()
        val base = if (isLoaded) engineVersion() else "Fallback-JS/Kotlin"
        return if (extraSo.isEmpty()) base else "$base + ${extraSo.joinToString(",")}"
    }

    external fun engineVersion(): String
    external fun projectRouteMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float
}
