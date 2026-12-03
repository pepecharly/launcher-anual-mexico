package io.github.granmasterjc.launcher.datos

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.util.Log
import io.github.granmasterjc.launcher.ReproductorEntrada
import io.github.granmasterjc.launcher.servicio.HomeRedirectService

/**
 * Una entrada física de la TV: un puerto HDMI (con el aparato que tenga conectado) o el
 * sintonizador de antena y cable. La PlayStation en HDMI 4 es UN solo renglón: "HDMI 4 · PlayStation 4".
 */
data class Entrada(
    /** Id del puerto (HW4, HW7…): no cambia, y con él se guarda el nombre propio. */
    val id: String,
    /** Nombre del puerto que da la TV ("HDMI 4"). */
    val nombre: String,
    val tipo: Int,
    /** Estado del puerto: 0 = conectado, 1 = en reposo, 2 = sin cable (TvInputManager.INPUT_STATE_*). */
    val estado: Int,
    /** Aparato HDMI-CEC conectado ("PlayStation 4", "NintendoSwitch"), si la TV lo reconoce. */
    val dispositivo: String = "",
    /**
     * Entrada que se abre. Si hay aparato CEC, se abre la del aparato: así la TV le manda
     * <Set Stream Path>, que lo despierta si tiene activado el enlace de dispositivos HDMI.
     */
    val sintonizar: String = id,
) {
    val esSintonizador get() = tipo == TvInputInfo.TYPE_TUNER

    /** Lo que se vio la última vez que se abrió (en esta sesión): true = imagen, false = sin señal. */
    val senal: Boolean? get() = Entradas.senal[id]

    val textoEstado get() = when (estado) {
        TvInputManager.INPUT_STATE_CONNECTED -> when (senal) {
            true -> "Con señal"
            false -> "Conectado, sin señal"
            null -> "Cable conectado"
        }
        TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "En reposo"
        else -> "Sin cable"
    }

    /** 0 = verde (con señal), 1 = amarillo (en reposo o sin señal), 2 = gris (sin cable). */
    val nivel get() = when {
        estado == TvInputManager.INPUT_STATE_DISCONNECTED -> 2
        estado == TvInputManager.INPUT_STATE_CONNECTED_STANDBY || senal == false -> 1
        else -> 0
    }
}

/** Cómo se cambia de entrada. Se elige en la pantalla Entradas. */
enum class FormaEntrada(val texto: String) {
    AUTO("Automática"),
    DENTRO("Dentro del launcher"),
    AMAZON("Con el inicio de Amazon"),
    AVISO("Solo avisar (botón del control)"),
}

/**
 * Entradas de la TV con TvInputManager (la forma estándar de Android TV).
 *
 * En Fire TV NO se usa ACTION_VIEW con la URI de la entrada: la única app que la recibe es
 * TV en vivo de Amazon (com.amazon.tv.livetv), que no sabe abrir HDMI, pone el último canal
 * de antena y pide el PIN de Prime Video. Y el reproductor de entradas de Amazon exige un
 * permiso que solo tienen las apps de Amazon. Por eso:
 *   1. se muestra la entrada dentro del launcher con un TvView ([ReproductorEntrada]);
 *   2. si eso falla, el servicio de accesibilidad abre el inicio de Amazon y aprieta la entrada;
 *   3. si tampoco, se avisa que use el botón de entradas del control.
 */
object Entradas {
    private const val TAG = "MiLauncher"
    private const val TV_EN_VIVO = "com.amazon.tv.livetv"

    /** Si hubo imagen la última vez que se abrió cada puerto (solo mientras la app sigue abierta). */
    val senal = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun listar(context: Context): List<Entrada> = try {
        val tim = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        val todas = tim?.tvInputList.orEmpty()
        // Paquete del fabricante que da las HDMI (en esta TV, com.mediatek.tvinput).
        val fabricante = todas.filter { it.isPassthroughInput }.map { it.serviceInfo.packageName }.toSet()
        val fisicas = todas.filter { info ->
            if (info.isHidden(context)) return@filter false
            when {
                info.isPassthroughInput -> true
                // Sintonizador de antena y cable: solo el del fabricante. Tubi, Pluto TV, VLC… también
                // se anuncian como "sintonizador", pero no son conexiones de la TV.
                info.type == TvInputInfo.TYPE_TUNER ->
                    info.serviceInfo.packageName in fabricante ||
                        (fabricante.isEmpty() && esDelSistema(info))
                else -> false
            }
        }
        fun estadoDe(id: String) =
            runCatching { tim!!.getInputState(id) }.getOrDefault(TvInputManager.INPUT_STATE_CONNECTED)
        val ids = fisicas.map { it.id }.toSet()
        // Aparatos HDMI-CEC (PlayStation, Nintendo): se juntan con su puerto (parentId).
        val aparatos = fisicas.filter { it.parentId != null && it.parentId in ids }.groupBy { it.parentId!! }
        fisicas.filter { it.parentId == null || it.parentId !in ids }.map { info ->
            val aparato = aparatos[info.id]?.firstOrNull()
            Entrada(
                id = info.id,
                nombre = nombreDe(context, info),
                tipo = info.type,
                // El estado del puerto refleja si el aparato está encendido (0) o en reposo (1).
                estado = estadoDe(info.id),
                dispositivo = aparato?.let { nombreDe(context, it) }.orEmpty(),
                sintonizar = aparato?.id ?: info.id,
            )
        }.sortedWith(compareBy({ it.esSintonizador }, { it.nombre }))
            .also { Log.i(TAG, "Entradas: ${it.joinToString { e -> "${e.nombre}${if (e.dispositivo.isNotEmpty()) " · " + e.dispositivo else ""} [${e.estado}]" }}") }
    } catch (e: Exception) {
        Log.w(TAG, "No se pudieron leer las entradas de la TV", e)
        emptyList()
    }

    private fun nombreDe(context: Context, info: TvInputInfo): String =
        info.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
            ?: info.loadLabel(context).toString()

    private fun esDelSistema(info: TvInputInfo) =
        (info.serviceInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

    /** Cambia a la entrada. Devuelve un aviso para el usuario, o "" si se abrió. */
    fun abrir(context: Context, entrada: Entrada, forma: FormaEntrada): String {
        if (entrada.esSintonizador) return abrirTvEnVivo(context, entrada)
        Log.i(TAG, "Cambio a la entrada ${entrada.nombre} (${entrada.sintonizar}), forma $forma")
        return when (forma) {
            FormaEntrada.AUTO, FormaEntrada.DENTRO -> try {
                context.startActivity(
                    Intent(context, ReproductorEntrada::class.java)
                        .putExtra(ReproductorEntrada.EXTRA_ID, entrada.id)
                        .putExtra(ReproductorEntrada.EXTRA_SINTONIZAR, entrada.sintonizar)
                        .putExtra(ReproductorEntrada.EXTRA_NOMBRE, entrada.nombre)
                        .putExtra(ReproductorEntrada.EXTRA_DISPOSITIVO, entrada.dispositivo)
                        .putExtra(ReproductorEntrada.EXTRA_RESPALDO, forma == FormaEntrada.AUTO)
                )
                ""
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo abrir el reproductor de entradas", e)
                if (forma == FormaEntrada.AUTO) porAmazon(context, entrada) else avisoControl(entrada)
            }
            FormaEntrada.AMAZON -> porAmazon(context, entrada)
            FormaEntrada.AVISO -> avisoControl(entrada)
        }
    }

    /** Abre el inicio de Amazon y le pide al servicio de accesibilidad que apriete la entrada. */
    fun porAmazon(context: Context, entrada: Entrada): String {
        // En el inicio de Amazon se busca primero el aparato ("PlayStation 4"): así Amazon lo enciende por CEC.
        if (!HomeRedirectService.pulsarEntrada(context, listOf(entrada.dispositivo, entrada.nombre).filter { it.isNotBlank() })) {
            return "Para esta forma hace falta el servicio de accesibilidad (Ajustes → Botón Inicio). " + avisoControl(entrada)
        }
        return ""
    }

    fun avisoControl(entrada: Entrada) =
        "Para ver ${entrada.dispositivo.ifEmpty { entrada.nombre }}, use el botón de entradas del control de la TV."

    /** Antena y cable: los abre TV en vivo de Amazon (el PIN es el control parental de Amazon). */
    private fun abrirTvEnVivo(context: Context, entrada: Entrada): String {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(TV_EN_VIVO)
            ?: pm.getLaunchIntentForPackage(TV_EN_VIVO)
            ?: Intent(Intent.ACTION_VIEW, TvContract.buildChannelsUriForInput(entrada.id))
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ""
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo abrir la TV en vivo", e)
            "No se pudo abrir la TV en vivo. Use el botón de entradas del control."
        }
    }
}
