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

/** Tamaño de letra o de apps. [factor] multiplica el tamaño original (el de la versión 0.2). */
enum class Tamano(val texto: String, val factor: Float) {
    CHICO("Chico", 0.72f), MEDIANO("Mediano", 0.85f), GRANDE("Grande", 1f);
}

/** Tipos de letra que vienen dentro de la app (todas OFL). "" = la del tema del mes. */
val FUENTES = listOf(
    "" to "La del mes",
    "lobster" to "Lobster",
    "navidena" to "Berkshire Swash",
    "pacifico" to "Pacifico",
    "creepster" to "Creepster",
    "sniglet" to "Sniglet",
    "sistema" to "Sencilla (del sistema)",
)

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

    // --- Apariencia
    var tamanoLetra by mutableStateOf(enumDe("tamano_letra", Tamano.MEDIANO))
        private set
    fun cambiarTamanoLetra(v: Tamano) { tamanoLetra = v; prefs.edit().putString("tamano_letra", v.name).apply() }

    var tamanoApps by mutableStateOf(enumDe("tamano_apps", Tamano.MEDIANO))
        private set
    fun cambiarTamanoApps(v: Tamano) { tamanoApps = v; prefs.edit().putString("tamano_apps", v.name).apply() }

    /** Clave de [FUENTES]. */
    var fuente by mutableStateOf(prefs.getString("fuente", "") ?: "")
        private set
    fun cambiarFuente(v: String) { fuente = v; prefs.edit().putString("fuente", v).apply() }

    // --- Pantalla de inicio
    var hora24 by mutableStateOf(prefs.getBoolean("hora24", false))
        private set
    fun cambiarHora24(v: Boolean) { hora24 = v; prefs.edit().putBoolean("hora24", v).apply() }

    var fahrenheit by mutableStateOf(prefs.getBoolean("fahrenheit", false))
        private set
    fun cambiarFahrenheit(v: Boolean) { fahrenheit = v; prefs.edit().putBoolean("fahrenheit", v).apply() }

    var detallesClima by mutableStateOf(prefs.getBoolean("detalles_clima", true))
        private set
    fun cambiarDetallesClima(v: Boolean) { detallesClima = v; prefs.edit().putBoolean("detalles_clima", v).apply() }

    var mostrarSaludo by mutableStateOf(prefs.getBoolean("saludo", true))
        private set
    fun cambiarMostrarSaludo(v: Boolean) { mostrarSaludo = v; prefs.edit().putBoolean("saludo", v).apply() }

    // --- Apps
    /** true = por más usadas; false = por nombre (A-Z). */
    var ordenUso by mutableStateOf(prefs.getBoolean("orden_uso", true))
        private set
    fun cambiarOrdenUso(v: Boolean) { ordenUso = v; prefs.edit().putBoolean("orden_uso", v).apply() }

    /** Apps que no salen en el carrusel (siguen en "Todas las apps"). */
    var ocultas by mutableStateOf(prefs.getStringSet("ocultas", emptySet())!!.toSet())
        private set
    fun alternarOculta(paquete: String) {
        ocultas = if (paquete in ocultas) ocultas - paquete else ocultas + paquete
        prefs.edit().putStringSet("ocultas", ocultas).apply()
    }

    fun borrarUsos() {
        val e = prefs.edit()
        prefs.all.keys.filter { it.startsWith("uso_") }.forEach { e.remove(it) }
        e.apply()
    }

    private inline fun <reified T : Enum<T>> enumDe(clave: String, def: T): T =
        runCatching { enumValueOf<T>(prefs.getString(clave, null) ?: "") }.getOrDefault(def)

    // --- Agenda
    /** "ARRIBA", "ABAJO" o "NO". */
    var agendaLugar by mutableStateOf(prefs.getString("agenda_lugar", "ARRIBA") ?: "ARRIBA")
        private set
    fun cambiarAgendaLugar(v: String) { agendaLugar = v; prefs.edit().putString("agenda_lugar", v).apply() }

    /** Dirección secreta iCal de Google Calendar (se queda solo en la TV). */
    var calendarioUrl by mutableStateOf(prefs.getString("calendario_url", "") ?: "")
        private set
    fun cambiarCalendarioUrl(v: String) { calendarioUrl = v.trim(); prefs.edit().putString("calendario_url", calendarioUrl).apply() }

    // --- Línea de noticias
    var noticias by mutableStateOf(prefs.getBoolean("noticias", true))
        private set
    fun cambiarNoticias(v: Boolean) { noticias = v; prefs.edit().putBoolean("noticias", v).apply() }

    var fuentesNoticias by mutableStateOf(
        prefs.getStringSet("fuentes_noticias", null)
            ?.mapNotNull { n -> Fuente.entries.firstOrNull { it.name == n } }?.toSet()
            ?: Fuente.entries.filter { it.porOmision }.toSet()
    )
        private set
    fun alternarFuente(f: Fuente) {
        fuentesNoticias = if (f in fuentesNoticias) fuentesNoticias - f else fuentesNoticias + f
        prefs.edit().putStringSet("fuentes_noticias", fuentesNoticias.map { it.name }.toSet()).apply()
    }

    var regionNoticias by mutableStateOf(enumDe("region_noticias", RegionNoticias.MX))
        private set
    fun cambiarRegionNoticias(v: RegionNoticias) { regionNoticias = v; prefs.edit().putString("region_noticias", v.name).apply() }

    /** Zona de las noticias locales. Vacía = la misma ciudad del clima. */
    var zonaNoticias by mutableStateOf(prefs.getString("zona_noticias", "") ?: "")
        private set
    fun cambiarZonaNoticias(v: String) { zonaNoticias = v.trim(); prefs.edit().putString("zona_noticias", zonaNoticias).apply() }

    // --- Entradas
    /** Nombres propios de las entradas ("PlayStation", "Cable · izzi"…), por id de entrada. */
    var aliasEntradas by mutableStateOf(
        prefs.getStringSet("alias_entradas", emptySet())!!.mapNotNull { s ->
            s.split('\u0001', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
        }.toMap()
    )
        private set
    fun cambiarAlias(id: String, alias: String) {
        aliasEntradas = if (alias.isBlank()) aliasEntradas - id else aliasEntradas + (id to alias.trim())
        prefs.edit().putStringSet("alias_entradas", aliasEntradas.map { "${it.key}\u0001${it.value}" }.toSet()).apply()
    }

    /** Forma de cambiar de entrada: "" = automática, o la clave de [io.github.granmasterjc.launcher.datos.FormaEntrada]. */
    var formaEntrada by mutableStateOf(prefs.getString("forma_entrada", "") ?: "")
        private set
    fun cambiarFormaEntrada(v: String) { formaEntrada = v; prefs.edit().putString("forma_entrada", v).apply() }

    // --- Modo de prueba: ver cualquier mes, hora o clima sin esperar. 0 / "" = real.
    var mesPrueba by mutableIntStateOf(0)
    var momentoPrueba by mutableStateOf("")
    var climaPrueba by mutableStateOf("")

    /** Cuántas veces se ha abierto cada app: las más usadas van primero en el carrusel. */
    fun usos(paquete: String): Int = prefs.getInt("uso_$paquete", 0)
    fun sumarUso(paquete: String) = prefs.edit().putInt("uso_$paquete", usos(paquete) + 1).apply()
}
