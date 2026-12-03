package io.github.granmasterjc.launcher.datos

import android.util.Log
import android.util.Xml
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.URLEncoder
import java.util.Locale

/** Lo que puede salir en la línea de abajo. [porOmision] = encendido al instalar. */
enum class Fuente(val texto: String, val porOmision: Boolean) {
    DOLAR("Dólar", true),
    EURO("Euro", true),
    IPC("Bolsa (IPC)", true),
    GENERALES("Noticias generales", true),
    LOCALES("Noticias de mi zona", true),
    DEPORTES("Deportes", true),
    NEGOCIOS("Economía", false),
    TECNOLOGIA("Tecnología", false),
    ESPECTACULOS("Espectáculos", false),
}

/** Edición de Google Noticias (país e idioma). */
enum class RegionNoticias(val texto: String, val parametros: String) {
    MX("México", "hl=es-419&gl=MX&ceid=MX:es-419"),
    US("Estados Unidos (español)", "hl=es-419&gl=US&ceid=US:es-419"),
    ES("España", "hl=es&gl=ES&ceid=ES:es"),
    AR("Argentina", "hl=es-419&gl=AR&ceid=AR:es-419"),
    CO("Colombia", "hl=es-419&gl=CO&ceid=CO:es-419"),
    CL("Chile", "hl=es-419&gl=CL&ceid=CL:es-419"),
}

/** Datos de la línea: indicadores fijos a la izquierda y titulares que van rotando. */
data class DatosNoticias(val indicadores: List<String> = emptyList(), val titulares: List<String> = emptyList())

object ServicioNoticias {
    private const val TAG = "MiLauncher"
    private const val POR_TEMA = 6 // titulares por tema: pocos, es una línea discreta

    fun obtener(fuentes: Set<Fuente>, region: RegionNoticias, zona: String): DatosNoticias {
        val ind = ArrayList<String>()
        if (Fuente.DOLAR in fuentes) tipoCambio("USD")?.let { ind.add("Dólar $%.2f".format(Locale.US, it)) }
        if (Fuente.EURO in fuentes) tipoCambio("EUR")?.let { ind.add("Euro $%.2f".format(Locale.US, it)) }
        if (Fuente.IPC in fuentes) ipc()?.let { ind.add(it) }

        val porTema = ArrayList<List<String>>()
        val base = "https://news.google.com/rss"
        val p = region.parametros
        if (Fuente.GENERALES in fuentes) porTema.add(titulares("$base?$p", ""))
        if (Fuente.LOCALES in fuentes && zona.isNotBlank()) {
            val q = URLEncoder.encode(zona.substringBefore(','), "UTF-8")
            porTema.add(titulares("$base/search?q=$q&$p", "📍 "))
        }
        if (Fuente.DEPORTES in fuentes) porTema.add(titulares("$base/headlines/section/topic/SPORTS?$p", "⚽ "))
        if (Fuente.NEGOCIOS in fuentes) porTema.add(titulares("$base/headlines/section/topic/BUSINESS?$p", "📈 "))
        if (Fuente.TECNOLOGIA in fuentes) porTema.add(titulares("$base/headlines/section/topic/TECHNOLOGY?$p", "💻 "))
        if (Fuente.ESPECTACULOS in fuentes) porTema.add(titulares("$base/headlines/section/topic/ENTERTAINMENT?$p", "🎬 "))
        // Se intercalan: una general, una local, una de deportes…
        val mezcla = ArrayList<String>()
        for (i in 0 until POR_TEMA) porTema.forEach { l -> l.getOrNull(i)?.let { mezcla.add(it) } }
        Log.i(TAG, "Noticias: ${ind.size} indicadores, ${mezcla.size} titulares")
        return DatosNoticias(ind, mezcla)
    }

    /** Pesos por una unidad de [moneda]. Banco Central Europeo vía Frankfurter: gratis y sin cuenta. */
    private fun tipoCambio(moneda: String): Double? = try {
        JSONObject(Red.leer("https://api.frankfurter.app/latest?from=$moneda&to=MXN")).getJSONObject("rates").getDouble("MXN")
    } catch (e: Exception) {
        Log.w(TAG, "Sin tipo de cambio $moneda", e); null
    }

    /** Índice IPC de la Bolsa Mexicana (^MXX) y su cambio contra el cierre anterior. */
    private fun ipc(): String? = try {
        val meta = JSONObject(Red.leer("https://query1.finance.yahoo.com/v8/finance/chart/%5EMXX?range=1d&interval=1d"))
            .getJSONObject("chart").getJSONArray("result").getJSONObject(0).getJSONObject("meta")
        val precio = meta.getDouble("regularMarketPrice")
        val previo = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", precio))
        val pct = if (previo > 0) (precio - previo) / previo * 100 else 0.0
        val flecha = if (pct >= 0) "▲" else "▼"
        "IPC %,.0f %s%.2f%%".format(Locale.US, precio, flecha, kotlin.math.abs(pct))
    } catch (e: Exception) {
        Log.w(TAG, "Sin IPC", e); null
    }

    /** Títulos de un RSS de Google Noticias. */
    private fun titulares(url: String, prefijo: String): List<String> = try {
        val p = Xml.newPullParser()
        p.setInput(Red.leer(url, 600_000).reader())
        val res = ArrayList<String>()
        var enItem = false
        while (p.next() != XmlPullParser.END_DOCUMENT && res.size < POR_TEMA) {
            if (p.eventType == XmlPullParser.START_TAG) {
                if (p.name == "item") enItem = true
                else if (enItem && p.name == "title") res.add(prefijo + p.nextText().trim())
            } else if (p.eventType == XmlPullParser.END_TAG && p.name == "item") enItem = false
        }
        res
    } catch (e: Exception) {
        Log.w(TAG, "Sin noticias: $url", e); emptyList()
    }
}
