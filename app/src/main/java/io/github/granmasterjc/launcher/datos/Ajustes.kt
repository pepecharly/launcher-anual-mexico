package io.github.granmasterjc.launcher.datos

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Nivel de efectos. La TV de 2 GB va mejor en RENDIMIENTO o EQUILIBRADO. */
enum class Efectos(val texto: String) {
    RENDIMIENTO("Rendimiento"), EQUILIBRADO("Equilibrado"), COMPLETO("Completo");
}

/**
 * Ajustes guardados en la TV. La ubicación se elige dentro de la app; no se escribe en el código.
 * Cada valor es "estado" de Compose: al cambiarlo, la pantalla se actualiza sola.
 */
class Ajustes(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    var ciudad by mutableStateOf(prefs.getString("ciudad", "Ciudad de México") ?: "Ciudad de México")
        private set
    var latitud: Double = prefs.getFloat("lat", 19.43f).toDouble()
        private set
    var longitud: Double = prefs.getFloat("lon", -99.13f).toDouble()
        private set

    fun guardarLugar(nombre: String, lat: Double, lon: Double) {
        ciudad = nombre; latitud = lat; longitud = lon
        prefs.edit().putString("ciudad", nombre).putFloat("lat", lat.toFloat()).putFloat("lon", lon.toFloat()).apply()
    }

    /** Si el servicio de accesibilidad debe cambiar el inicio de Amazon por este launcher. */
    var redirigirHome: Boolean
        get() = prefs.getBoolean("redirigir_home", true)
        set(v) = prefs.edit().putBoolean("redirigir_home", v).apply()

    /** Hasta cuándo NO redirigir (para usar el inicio de Amazon un rato: entradas HDMI, TV en vivo…). */
    var pausaHasta: Long
        get() = prefs.getLong("pausa_hasta", 0L)
        set(v) = prefs.edit().putLong("pausa_hasta", v).apply()

    var efectos by mutableStateOf(
        runCatching { Efectos.valueOf(prefs.getString("efectos", null) ?: "") }.getOrDefault(Efectos.EQUILIBRADO)
    )
        private set
    fun cambiarEfectos(e: Efectos) { efectos = e; prefs.edit().putString("efectos", e.name).apply() }

    /** Carpeta del paquete de tema (assets/temas/<carpeta>). */
    var paquete by mutableStateOf(prefs.getString("paquete", Temas.BASE) ?: Temas.BASE)
        private set
    fun cambiarPaquete(p: String) { paquete = p; prefs.edit().putString("paquete", p).apply() }

    // --- Modo de prueba: ver cualquier mes, hora o clima sin esperar. 0 / "" = real.
    var mesPrueba by mutableIntStateOf(0)
    var momentoPrueba by mutableStateOf("")
    var climaPrueba by mutableStateOf("")

    /** Cuántas veces se ha abierto cada app: las más usadas van primero en el carrusel. */
    fun usos(paquete: String): Int = prefs.getInt("uso_$paquete", 0)
    fun sumarUso(paquete: String) = prefs.edit().putInt("uso_$paquete", usos(paquete) + 1).apply()
}
