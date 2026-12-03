package io.github.granmasterjc.launcher.datos

import android.content.Context

/** Ajustes guardados en la TV. La ubicación se elige dentro de la app; no se escribe en el código. */
class Ajustes(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    var ciudad: String
        get() = prefs.getString("ciudad", "Ciudad de México") ?: "Ciudad de México"
        set(v) = prefs.edit().putString("ciudad", v).apply()

    var latitud: Double
        get() = prefs.getFloat("lat", 19.43f).toDouble()
        set(v) = prefs.edit().putFloat("lat", v.toFloat()).apply()

    var longitud: Double
        get() = prefs.getFloat("lon", -99.13f).toDouble()
        set(v) = prefs.edit().putFloat("lon", v.toFloat()).apply()

    /** Si el servicio de accesibilidad debe cambiar el inicio de Amazon por este launcher. */
    var redirigirHome: Boolean
        get() = prefs.getBoolean("redirigir_home", true)
        set(v) = prefs.edit().putBoolean("redirigir_home", v).apply()

    /** Hasta cuándo NO redirigir (para usar el inicio de Amazon un rato: entradas HDMI, TV en vivo…). */
    var pausaHasta: Long
        get() = prefs.getLong("pausa_hasta", 0L)
        set(v) = prefs.edit().putLong("pausa_hasta", v).apply()
}
