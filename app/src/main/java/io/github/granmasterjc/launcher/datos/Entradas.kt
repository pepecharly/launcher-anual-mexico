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

/** Una entrada física de la TV: HDMI 1, el sintonizador de antena y cable… */
data class Entrada(
    val id: String,
    /** Nombre que da la TV ("HDMI 1", "PlayStation 4"). */
    val nombre: String,
    val tipo: Int,
    /** 0 = conectado, 1 = en espera, 2 = sin conectar (TvInputManager.INPUT_STATE_*). */
    val estado: Int,
    /** Nombre de la entrada madre si es un aparato HDMI-CEC ("HDMI 1" para la PlayStation). */
    val madre: String = "",
) {
    val esSintonizador get() = tipo == TvInputInfo.TYPE_TUNER
    val textoEstado get() = when (estado) {
        TvInputManager.INPUT_STATE_CONNECTED -> "Conectado"
        TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "En espera"
        else -> "Sin conectar"
    }
    val activa get() = estado != TvInputManager.INPUT_STATE_DISCONNECTED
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
        val nombres = fisicas.associate { it.id to nombreDe(context, it) }
        fisicas.map { info ->
            Entrada(
                id = info.id,
                nombre = nombres.getValue(info.id),
                tipo = info.type,
                estado = runCatching { tim!!.getInputState(info.id) }.getOrDefault(TvInputManager.INPUT_STATE_CONNECTED),
                madre = info.parentId?.let { nombres[it] }.orEmpty(),
            )
        }.sortedWith(compareBy({ it.esSintonizador }, { (it.madre.ifEmpty { it.nombre }) + "\u0000" + it.nombre }))
            .also { Log.i(TAG, "Entradas: ${it.joinToString { e -> "${e.nombre} [${e.estado}]" }}") }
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
        Log.i(TAG, "Cambio a la entrada ${entrada.nombre} (${entrada.id}), forma $forma")
        return when (forma) {
            FormaEntrada.AUTO, FormaEntrada.DENTRO -> try {
                context.startActivity(
                    Intent(context, ReproductorEntrada::class.java)
                        .putExtra(ReproductorEntrada.EXTRA_ID, entrada.id)
                        .putExtra(ReproductorEntrada.EXTRA_NOMBRE, entrada.nombre)
                        .putExtra(ReproductorEntrada.EXTRA_MADRE, entrada.madre)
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
        if (!HomeRedirectService.pulsarEntrada(context, listOf(entrada.nombre, entrada.madre).filter { it.isNotBlank() })) {
            return "Para esta forma hace falta el servicio de accesibilidad (Ajustes → Botón Inicio). " + avisoControl(entrada)
        }
        return ""
    }

    fun avisoControl(entrada: Entrada) =
        "Para ver ${entrada.madre.ifEmpty { entrada.nombre }}, use el botón de entradas del control de la TV."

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
