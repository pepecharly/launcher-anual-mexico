package io.github.granmasterjc.launcher.datos

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Agenda del día: actividades de una lista fija (privado/agenda.json, se escribe en el monitor)
 * y de Google Calendar (su "dirección secreta en formato iCal").
 */
data class Actividad(
    val titulo: String,
    val icono: String = "📅",
    val hora: LocalTime? = null,
    /** Días antes en que ya se avisa ("Pagar la luz: vence el 5, en 2 días"). */
    val avisar: Int = 0,
    val ocurre: (LocalDate) -> Boolean,
)

object Agenda {
    private const val TAG = "MiLauncher"
    private val ES_MX = Locale("es", "MX")
    private val DIA_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", ES_MX)
    private const val ARCHIVO = "privado/agenda.json"

    /** Lista fija y calendarios guardados en el APK personal (nunca en el repositorio). */
    fun leerArchivo(context: Context): Pair<List<Actividad>, List<String>> = try {
        val j = JSONObject(context.assets.open(ARCHIVO).bufferedReader().use { it.readText() })
        val eventos = j.optJSONArray("eventos")
        val lista = (0 until (eventos?.length() ?: 0)).mapNotNull { i -> deJson(eventos!!.getJSONObject(i)) }
        val cal = j.optJSONArray("calendarios")
        val urls = (0 until (cal?.length() ?: 0)).map { cal!!.getString(it) }.filter { it.startsWith("http") }
        Log.i(TAG, "Agenda fija: ${lista.size} actividades, ${urls.size} calendarios")
        lista to urls
    } catch (e: java.io.FileNotFoundException) {
        emptyList<Actividad>() to emptyList()
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo leer $ARCHIVO", e)
        emptyList<Actividad>() to emptyList()
    }

    private val DIAS = mapOf(
        "lunes" to DayOfWeek.MONDAY, "martes" to DayOfWeek.TUESDAY, "miercoles" to DayOfWeek.WEDNESDAY,
        "miércoles" to DayOfWeek.WEDNESDAY, "jueves" to DayOfWeek.THURSDAY, "viernes" to DayOfWeek.FRIDAY,
        "sabado" to DayOfWeek.SATURDAY, "sábado" to DayOfWeek.SATURDAY, "domingo" to DayOfWeek.SUNDAY,
    )

    /**
     * Formatos del archivo:
     *  "fecha": "12-05"       → cada año, 5 de diciembre (cumpleaños)
     *  "fecha": "2026-12-10"  → una sola vez
     *  "dia": 5               → cada mes, el día 5 (pagos)
     *  "semana": ["lunes"]    → cada semana
     *  "hora": "16:30", "avisar": 3 (días antes), "icono": "🎂"
     */
    private fun deJson(o: JSONObject): Actividad? {
        val titulo = o.optString("titulo").trim().ifEmpty { return null }
        val hora = o.optString("hora").takeIf { it.isNotBlank() }?.let { runCatching { LocalTime.parse(it.padStart(5, '0')) }.getOrNull() }
        val icono = o.optString("icono").ifBlank { "📅" }
        val avisar = o.optInt("avisar", 0).coerceIn(0, 30)
        val fecha = o.optString("fecha")
        val ocurre: (LocalDate) -> Boolean = when {
            fecha.matches(Regex("""\d{4}-\d{2}-\d{2}""")) -> {
                val f = LocalDate.parse(fecha)
                fun(d: LocalDate) = d == f
            }
            fecha.matches(Regex("""\d{2}-\d{2}""")) -> {
                val m = fecha.take(2).toInt()
                val dd = fecha.takeLast(2).toInt()
                fun(d: LocalDate) = d.monthValue == m &&
                    (d.dayOfMonth == dd || (dd == 29 && m == 2 && !d.isLeapYear && d.dayOfMonth == 28))
            }
            o.has("dia") -> {
                val dd = o.optInt("dia")
                fun(d: LocalDate) = d.dayOfMonth == minOf(dd, d.lengthOfMonth())
            }
            o.has("semana") -> {
                val arr = o.getJSONArray("semana")
                val dias = (0 until arr.length()).mapNotNull { DIAS[arr.getString(it).lowercase().trim()] }.toSet()
                fun(d: LocalDate) = d.dayOfWeek in dias
            }
            else -> return null
        }
        return Actividad(titulo, icono, hora, avisar, ocurre)
    }

    // ------------------------------------------------------------------ Google Calendar (iCal)

    /** Descarga y lee un calendario .ics. Solo se guarda lo necesario para saber qué días ocurre. */
    fun leerCalendario(url: String): List<Actividad> = try {
        val lineas = desplegar(Red.leer(url.replace("webcal://", "https://")))
        val lista = ArrayList<Actividad>()
        var campos: HashMap<String, Pair<String, String>>? = null // nombre → (parámetros, valor)
        for (l in lineas) {
            when {
                l == "BEGIN:VEVENT" -> campos = HashMap()
                l == "END:VEVENT" -> { campos?.let { evento(it) }?.let { lista.add(it) }; campos = null }
                campos != null -> {
                    val dos = l.indexOf(':').takeIf { it > 0 } ?: continue
                    val izq = l.substring(0, dos)
                    val nombre = izq.substringBefore(';')
                    if (nombre !in campos) campos[nombre] = izq.substringAfter(';', "") to l.substring(dos + 1)
                }
            }
        }
        Log.i(TAG, "Calendario: ${lista.size} actividades")
        lista
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo leer el calendario", e)
        emptyList()
    }

    private fun desplegar(texto: String): List<String> {
        val res = ArrayList<String>()
        for (l in texto.split("\r\n", "\n")) {
            if ((l.startsWith(" ") || l.startsWith("\t")) && res.isNotEmpty()) res[res.size - 1] = res.last() + l.substring(1)
            else if (l.isNotEmpty()) res.add(l)
        }
        return res
    }

    private fun evento(c: Map<String, Pair<String, String>>): Actividad? {
        if (c["STATUS"]?.second == "CANCELLED") return null
        val titulo = (c["SUMMARY"]?.second ?: return null).replace("\\,", ",").replace("\\;", ";").replace("\\n", " ").trim()
        val (params, valor) = c["DTSTART"] ?: return null
        val todoElDia = valor.length == 8 || params.contains("VALUE=DATE")
        val inicio: LocalDateTime = try {
            if (todoElDia) LocalDate.parse(valor.take(8), DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay()
            else {
                val ldt = LocalDateTime.parse(valor.take(15), DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
                val zona = when {
                    valor.endsWith("Z") -> ZoneOffset.UTC
                    params.contains("TZID=") -> runCatching { ZoneId.of(params.substringAfter("TZID=").substringBefore(';')) }.getOrDefault(ZoneId.systemDefault())
                    else -> ZoneId.systemDefault()
                }
                ldt.atZone(zona).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
            }
        } catch (e: Exception) { return null }
        val dia0 = inicio.toLocalDate()
        // Eventos de varios días (todo el día): DTEND es exclusivo.
        val fin = c["DTEND"]?.second?.takeIf { todoElDia && it.length >= 8 }
            ?.let { runCatching { LocalDate.parse(it.take(8), DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() }
        val duracion = if (fin != null && fin.isAfter(dia0)) ChronoUnit.DAYS.between(dia0, fin).toInt() else 1
        val regla = c["RRULE"]?.second?.split(';')?.associate { it.substringBefore('=') to it.substringAfter('=') }
        val ocurre: (LocalDate) -> Boolean =
            if (regla == null) fun(d: LocalDate) = !d.isBefore(dia0) && ChronoUnit.DAYS.between(dia0, d) < duracion
            else fun(d: LocalDate) = repite(regla, dia0, d)
        val icono = if (titulo.contains("cumple", ignoreCase = true)) "🎂" else "📅"
        return Actividad(titulo, icono, if (todoElDia) null else inicio.toLocalTime(), 0, ocurre)
    }

    private val BYDAY = mapOf("MO" to DayOfWeek.MONDAY, "TU" to DayOfWeek.TUESDAY, "WE" to DayOfWeek.WEDNESDAY,
        "TH" to DayOfWeek.THURSDAY, "FR" to DayOfWeek.FRIDAY, "SA" to DayOfWeek.SATURDAY, "SU" to DayOfWeek.SUNDAY)

    /** Reglas de repetición más comunes de Google Calendar: diaria, semanal, mensual y anual. */
    private fun repite(r: Map<String, String>, inicio: LocalDate, d: LocalDate): Boolean {
        if (d.isBefore(inicio)) return false
        r["UNTIL"]?.let { u -> runCatching { LocalDate.parse(u.take(8), DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull()?.let { if (d.isAfter(it)) return false } }
        val cada = r["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val cuantas = r["COUNT"]?.toIntOrNull()
        val dias = r["BYDAY"]?.split(',').orEmpty()
        val n: Long = when (r["FREQ"]) {
            "DAILY" -> ChronoUnit.DAYS.between(inicio, d).also { if (it % cada != 0L) return false } / cada
            "WEEKLY" -> {
                val semanales = dias.mapNotNull { BYDAY[it.takeLast(2)] }.ifEmpty { listOf(inicio.dayOfWeek) }
                if (d.dayOfWeek !in semanales) return false
                val semanas = ChronoUnit.WEEKS.between(inicio.with(DayOfWeek.MONDAY), d.with(DayOfWeek.MONDAY))
                if (semanas % cada != 0L) return false
                (semanas / cada) * semanales.size
            }
            "MONTHLY" -> {
                val meses = ChronoUnit.MONTHS.between(inicio.withDayOfMonth(1), d.withDayOfMonth(1))
                if (meses % cada != 0L) return false
                val porDia = r["BYMONTHDAY"]?.toIntOrNull()
                val ok = when {
                    dias.isNotEmpty() -> dias.any { coincideOrdinal(it, d) }
                    porDia != null -> d.dayOfMonth == (if (porDia > 0) minOf(porDia, d.lengthOfMonth()) else d.lengthOfMonth() + porDia + 1)
                    else -> d.dayOfMonth == inicio.dayOfMonth
                }
                if (!ok) return false
                meses / cada
            }
            "YEARLY" -> {
                val anios = (d.year - inicio.year).toLong()
                if (anios % cada != 0L || d.monthValue != inicio.monthValue || d.dayOfMonth != inicio.dayOfMonth) return false
                anios / cada
            }
            else -> return false
        }
        return cuantas == null || n < cuantas
    }

    /** "2MO" = segundo lunes del mes; "-1FR" = último viernes. */
    private fun coincideOrdinal(regla: String, d: LocalDate): Boolean {
        val dia = BYDAY[regla.takeLast(2)] ?: return false
        if (d.dayOfWeek != dia) return false
        val num = regla.dropLast(2).toIntOrNull() ?: return true
        val objetivo = if (num > 0) d.with(TemporalAdjusters.dayOfWeekInMonth(num, dia)) else d.with(TemporalAdjusters.lastInMonth(dia))
        return objetivo == d
    }

    // ------------------------------------------------------------------ mensajes para la pantalla

    /** Frases para el letrero: hoy, mañana y los avisos previos. Si no hay nada: "Hoy no hay actividades". */
    fun mensajes(actividades: List<Actividad>, hoy: LocalDate, hora24: Boolean): List<String> {
        val res = LinkedHashSet<String>()
        fun hora(a: Actividad) = a.hora?.let {
            if (hora24) " a las %d:%02d".format(it.hour, it.minute)
            else " a las %d:%02d %s".format(if (it.hour % 12 == 0) 12 else it.hour % 12, it.minute, if (it.hour < 12) "AM" else "PM")
        } ?: ""
        val manana = hoy.plusDays(1)
        actividades.filter { it.ocurre(hoy) }.sortedBy { it.hora ?: LocalTime.MIN }
            .forEach { res.add("${it.icono} Hoy: ${it.titulo}${hora(it)}") }
        actividades.filter { it.ocurre(manana) }.sortedBy { it.hora ?: LocalTime.MIN }
            .forEach { res.add("${it.icono} Mañana: ${it.titulo}${hora(it)}") }
        for (a in actividades.filter { it.avisar > 1 }) {
            val dia = (2..a.avisar).map { hoy.plusDays(it.toLong()) }.firstOrNull { a.ocurre(it) } ?: continue
            val faltan = ChronoUnit.DAYS.between(hoy, dia)
            res.add("${a.icono} ${a.titulo}: el ${dia.format(DIA_MES)} (en $faltan días)")
        }
        return res.toList().ifEmpty { listOf("✔ Hoy no hay actividades") }
    }
}
