package io.github.granmasterjc.launcher.datos

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.util.Log

/** Una entrada de la TV (HDMI 1, HDMI 2, antena…). */
data class Entrada(val id: String, val nombre: String, val tipo: Int)

/**
 * Entradas de la TV con la forma estándar de Android TV (TvInputManager).
 * Así se cambia directo a HDMI sin pasar por el inicio de Amazon.
 */
object Entradas {
    private const val TAG = "MiLauncher"

    fun listar(context: Context): List<Entrada> = try {
        val tim = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        tim?.tvInputList.orEmpty()
            .filter { it.isPassthroughInput && !it.isHidden(context) }
            .map { Entrada(it.id, it.loadLabel(context).toString(), it.type) }
            .sortedWith(compareBy({ it.tipo != TvInputInfo.TYPE_HDMI }, { it.nombre }))
            .also { Log.i(TAG, "Entradas: ${it.joinToString { e -> e.nombre }}") }
    } catch (e: Exception) {
        Log.w(TAG, "No se pudieron leer las entradas de la TV", e)
        emptyList()
    }

    fun abrir(context: Context, entrada: Entrada): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(entrada.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        Log.i(TAG, "Cambio a la entrada ${entrada.nombre}")
        true
    } catch (e: Exception) {
        Log.w(TAG, "No se pudo abrir la entrada ${entrada.nombre}", e)
        false
    }
}
