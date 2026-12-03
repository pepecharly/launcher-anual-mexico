package io.github.granmasterjc.launcher.datos

import android.content.Context
import android.graphics.Color
import android.util.Log
import io.github.granmasterjc.launcher.R
import org.json.JSONObject
import java.time.LocalDateTime

/** Momento del día: día 06:00–17:00, tarde 17:00–19:30, noche 19:30–06:00. */
enum class MomentoDia(val clave: String) {
    DIA("dia"), TARDE("tarde"), NOCHE("noche");

    companion object {
        fun de(t: LocalDateTime): MomentoDia {
            val m = t.hour * 60 + t.minute
            return when {
                m in 360 until 1020 -> DIA
                m in 1020 until 1170 -> TARDE
                else -> NOCHE
            }
        }
        fun deClave(c: String): MomentoDia? = entries.firstOrNull { it.clave == c }
    }
}

/** Hueco del adorno donde va el ícono de la app (fracciones del ancho/alto de la imagen). */
data class Ventana(val circulo: Boolean, val x: Float, val y: Float, val r: Float, val w: Float, val h: Float)

data class Decoracion(
    val imagenes: List<String>,      // rutas dentro de assets
    val ventana: Ventana,
    val movimiento: String,          // "colgar" o "flotar"
    val cuerda: String?,             // "escarcha", "cordel" o null
)

data class Particulas(val tipo: String, val color: Int)

/** Todo lo que define el aspecto de un mes. */
data class TemaMes(
    val mes: Int,
    val titulo: String,
    val saludo: String,
    val fuente: Int,                 // recurso R.font
    val acento: Int,
    val fondos: Map<String, String>, // "dia" | "tarde" | "noche" -> ruta en assets
    val solX: Float,
    val solY: Float,
    val decoracion: Decoracion,
    val particulas: Particulas?,
    val abrir: String,               // animación al abrir una app
) {
    fun fondo(m: MomentoDia): String = fondos[m.clave] ?: fondos.values.first()
}

/**
 * Lee los paquetes de tema que vienen dentro de la app (assets/temas/<paquete>/paquete.json).
 * El paquete "mexico" es la base: un paquete propio solo necesita traer lo que cambia
 * (por ejemplo, solo los fondos), por mes ("meses") o para todo el año ("todos").
 */
object Temas {
    private const val TAG = "MiLauncher"
    const val BASE = "mexico"

    data class Paquete(val carpeta: String, val nombre: String)

    private val cache = HashMap<String, JSONObject>()

    fun paquetes(context: Context): List<Paquete> {
        val carpetas = context.assets.list("temas").orEmpty().sorted()
        return carpetas.mapNotNull { c ->
            leer(context, c)?.let { Paquete(c, it.optString("nombre", c)) }
        }.sortedBy { if (it.carpeta == BASE) "" else it.nombre }
    }

    fun cargar(context: Context, carpeta: String, mes: Int): TemaMes {
        val base = leer(context, BASE)?.optJSONObject("meses")?.optJSONObject("$mes")
            ?.let { prefijar(it, BASE) } ?: JSONObject()
        if (carpeta != BASE) {
            val paquete = leer(context, carpeta)
            val propio = paquete?.optJSONObject("meses")?.optJSONObject("$mes") ?: paquete?.optJSONObject("todos")
            if (propio != null) combinar(base, prefijar(propio, carpeta))
        }
        return convertir(mes, base)
    }

    private fun leer(context: Context, carpeta: String): JSONObject? = cache.getOrPut(carpeta) {
        try {
            JSONObject(context.assets.open("temas/$carpeta/paquete.json").bufferedReader().use { it.readText() })
        } catch (e: Exception) {
            Log.w(TAG, "Paquete de tema no válido: $carpeta", e)
            return null
        }
    }

    /** Convierte las rutas relativas del paquete en rutas de assets. */
    private fun prefijar(json: JSONObject, carpeta: String): JSONObject {
        val copia = JSONObject(json.toString())
        copia.optJSONObject("fondos")?.let { f ->
            f.keys().asSequence().toList().forEach { k -> f.put(k, "temas/$carpeta/" + f.getString(k)) }
        }
        copia.optJSONObject("decoracion")?.optJSONArray("imagenes")?.let { a ->
            for (i in 0 until a.length()) a.put(i, "temas/$carpeta/" + a.getString(i))
        }
        return copia
    }

    /** Lo del paquete propio reemplaza a lo base. Los fondos se combinan uno por uno. */
    private fun combinar(base: JSONObject, propio: JSONObject) {
        for (k in propio.keys()) {
            val v = propio.get(k)
            if (k == "fondos" && v is JSONObject && base.optJSONObject("fondos") != null) {
                val f = base.getJSONObject("fondos")
                for (m in v.keys()) f.put(m, v.get(m))
                // Un solo fondo ("todos") sirve para día, tarde y noche.
                v.optString("todos").takeIf { it.isNotEmpty() }?.let { t -> MomentoDia.entries.forEach { f.put(it.clave, t) } }
            } else {
                base.put(k, v)
            }
        }
    }

    private fun color(s: String?, def: Int): Int = try {
        if (s.isNullOrBlank()) def else Color.parseColor(s)
    } catch (e: IllegalArgumentException) {
        def
    }

    /** Recurso de la letra por su nombre. 0 = letra sencilla del sistema. */
    fun fuente(nombre: String?): Int = when (nombre) {
        "sistema" -> 0
        "navidena" -> R.font.navidena
        "pacifico" -> R.font.pacifico
        "creepster" -> R.font.creepster
        "sniglet" -> R.font.sniglet
        else -> R.font.lobster
    }

    private fun convertir(mes: Int, j: JSONObject): TemaMes {
        val f = j.optJSONObject("fondos") ?: JSONObject()
        val fondos = f.keys().asSequence().associateWith { f.getString(it) }
        val d = j.optJSONObject("decoracion") ?: JSONObject()
        val v = d.optJSONObject("ventana") ?: JSONObject()
        val imgs = d.optJSONArray("imagenes")
        val p = j.optJSONObject("particulas")
        val sol = j.optJSONObject("sol")
        return TemaMes(
            mes = mes,
            titulo = j.optString("titulo", ""),
            saludo = j.optString("saludo", ""),
            fuente = fuente(j.optString("fuente")),
            acento = color(j.optString("acento"), Color.WHITE),
            fondos = fondos,
            solX = sol?.optDouble("x", 0.6)?.toFloat() ?: 0.6f,
            solY = sol?.optDouble("y", 0.17)?.toFloat() ?: 0.17f,
            decoracion = Decoracion(
                imagenes = if (imgs == null) emptyList() else (0 until imgs.length()).map { imgs.getString(it) },
                ventana = Ventana(
                    circulo = v.optString("forma") != "rect",
                    x = v.optDouble("x", 0.5).toFloat(), y = v.optDouble("y", 0.5).toFloat(),
                    r = v.optDouble("r", 0.25).toFloat(),
                    w = v.optDouble("w", 0.6).toFloat(), h = v.optDouble("h", 0.35).toFloat(),
                ),
                movimiento = d.optString("movimiento", "flotar"),
                cuerda = d.optString("cuerda").takeIf { it.isNotEmpty() && it != "null" },
            ),
            particulas = p?.let { Particulas(it.optString("tipo"), color(it.optString("color"), Color.WHITE)) },
            abrir = j.optString("abrir", "zoom"),
        )
    }
}
