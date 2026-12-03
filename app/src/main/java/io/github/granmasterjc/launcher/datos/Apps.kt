package io.github.granmasterjc.launcher.datos

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppEntrada(
    val paquete: String,
    val nombre: String,
    val imagen: ImageBitmap?,
    /** true = banner horizontal de TV; false = ícono cuadrado. */
    val esBanner: Boolean,
)

object Apps {
    private const val TAG = "MiLauncher"

    // Tamaños pequeños a propósito: la TV tiene poca memoria libre.
    private const val BANNER_W = 240
    private const val BANNER_H = 135
    private const val ICONO = 96

    /** Lista de apps que se pueden abrir (categorías de TV y normales), sin repetir y sin esta misma app. */
    fun cargar(context: Context): List<AppEntrada> {
        val pm = context.packageManager
        val resultado = LinkedHashMap<String, AppEntrada>()
        val categorias = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (categoria in categorias) {
            val lista = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(categoria), 0)
            for (ri in lista) {
                val info = ri.activityInfo
                val paquete = info.packageName
                if (paquete == context.packageName || paquete in resultado) continue
                try {
                    val banner = info.loadBanner(pm) ?: info.applicationInfo.loadBanner(pm)
                    val imagen: Bitmap
                    val esBanner: Boolean
                    if (banner != null) {
                        imagen = banner.toBitmap(BANNER_W, BANNER_H)
                        esBanner = true
                    } else {
                        imagen = info.loadIcon(pm).toBitmap(ICONO, ICONO)
                        esBanner = false
                    }
                    resultado[paquete] = AppEntrada(paquete, ri.loadLabel(pm).toString(), imagen.asImageBitmap(), esBanner)
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo leer la app $paquete", e)
                    resultado[paquete] = AppEntrada(paquete, ri.loadLabel(pm).toString(), null, false)
                }
            }
        }
        Log.i(TAG, "Apps encontradas: ${resultado.size}")
        return resultado.values.sortedBy { it.nombre.lowercase() }
    }

    /** Abre una app. Primero intenta su entrada de TV y luego la normal. */
    fun abrir(context: Context, paquete: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(paquete) ?: pm.getLaunchIntentForPackage(paquete)
        if (intent == null) {
            Log.w(TAG, "Sin intent para abrir $paquete")
            return false
        }
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo abrir $paquete", e)
            false
        }
    }
}
