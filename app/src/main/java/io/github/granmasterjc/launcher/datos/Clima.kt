package io.github.granmasterjc.launcher.datos

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class TipoClima(val texto: String, val emoji: String) {
    DESPEJADO("Despejado", "☀️"),
    NUBLADO("Nublado", "☁️"),
    NIEBLA("Neblina", "🌫️"),
    LLUVIA("Lluvia", "🌧️"),
    TORMENTA("Tormenta", "⛈️"),
    NIEVE("Nieve", "❄️"),
}

/**
 * Clima actual. [nubosidad] va de 0 a 100 (%) y [viento] está en km/h:
 * con ellos se decide cuántas nubes se dibujan y qué tan rápido pasan.
 */
data class Clima(
    val temperatura: Int,
    val tipo: TipoClima,
    val esDeDia: Boolean,
    val nubosidad: Int = 0,
    val viento: Float = 5f,
) {
    /** De noche, "despejado" se muestra con luna. */
    val emoji: String get() = if (tipo == TipoClima.DESPEJADO && !esDeDia) "🌙" else tipo.emoji
}

data class Lugar(val nombre: String, val detalle: String, val latitud: Double, val longitud: Double)

/** Clima real con Open-Meteo (gratis, sin llave). */
object ServicioClima {
    private const val TAG = "MiLauncher"

    suspend fun obtener(latitud: Double, longitud: Double): Clima? = withContext(Dispatchers.IO) {
        try {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day,cloud_cover,wind_speed_10m&timezone=auto",
                latitud, longitud,
            )
            val actual = JSONObject(leer(url)).getJSONObject("current")
            Clima(
                temperatura = Math.round(actual.getDouble("temperature_2m")).toInt(),
                tipo = tipoDeCodigo(actual.getInt("weather_code")),
                esDeDia = actual.optInt("is_day", 1) == 1,
                nubosidad = actual.optInt("cloud_cover", 0),
                viento = actual.optDouble("wind_speed_10m", 5.0).toFloat(),
            )
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo obtener el clima", e)
            null
        }
    }

    /** Busca ciudades por nombre (geocodificación de Open-Meteo). */
    suspend fun buscarLugar(texto: String): List<Lugar> = withContext(Dispatchers.IO) {
        try {
            val q = URLEncoder.encode(texto.trim(), "UTF-8")
            val json = JSONObject(leer("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=8&language=es&format=json"))
            val res = json.optJSONArray("results") ?: return@withContext emptyList()
            (0 until res.length()).map { i ->
                val o = res.getJSONObject(i)
                Lugar(
                    nombre = o.getString("name"),
                    detalle = listOf(o.optString("admin1"), o.optString("country")).filter { it.isNotBlank() }.joinToString(", "),
                    latitud = o.getDouble("latitude"),
                    longitud = o.getDouble("longitude"),
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo buscar el lugar", e)
            emptyList()
        }
    }

    /** Clima inventado para probar los efectos desde Ajustes. */
    fun dePrueba(tipo: TipoClima, real: Clima?): Clima = Clima(
        temperatura = real?.temperatura ?: 21,
        tipo = tipo,
        esDeDia = real?.esDeDia ?: true,
        nubosidad = when (tipo) {
            TipoClima.DESPEJADO -> 15
            TipoClima.NUBLADO -> 70
            TipoClima.NIEBLA -> 90
            else -> 100
        },
        viento = when (tipo) {
            TipoClima.TORMENTA -> 45f
            TipoClima.LLUVIA -> 20f
            else -> 12f
        },
    )

    /** Códigos WMO de Open-Meteo → tipo de clima. */
    fun tipoDeCodigo(codigo: Int): TipoClima = when (codigo) {
        0, 1 -> TipoClima.DESPEJADO
        2, 3 -> TipoClima.NUBLADO
        45, 48 -> TipoClima.NIEBLA
        in 51..67, in 80..82 -> TipoClima.LLUVIA
        in 71..77, 85, 86 -> TipoClima.NIEVE
        in 95..99 -> TipoClima.TORMENTA
        else -> TipoClima.NUBLADO
    }

    private fun leer(direccion: String): String {
        val con = URL(direccion).openConnection() as HttpURLConnection
        con.connectTimeout = 10_000
        con.readTimeout = 10_000
        try {
            return con.inputStream.bufferedReader().use { it.readText() }
        } finally {
            con.disconnect()
        }
    }
}
