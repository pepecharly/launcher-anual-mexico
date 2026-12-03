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
    /** Banner horizontal de TV (16:9), si la app lo tiene. Va en adornos rectangulares y en "Todas las apps". */
    val banner: ImageBitmap?,
    /** Ícono cuadrado. Va en adornos redondos (esfera, corazón…). */
    val icono: ImageBitmap?,
) {
    val imagen: ImageBitmap? get() = banner ?: icono
    val esBanner: Boolean get() = banner != null
}

object Apps {
    private const val TAG = "MiLauncher"

    // Tamaños pequeños a propósito: la TV tiene poca memoria libre.
    private const val BANNER_W = 240
    private const val BANNER_H = 135
    private const val ICONO = 128

    /**
     * Lista de apps que se pueden abrir (categorías de TV y normales), sin repetir y sin esta misma app.
     * [usos] da cuántas veces se ha abierto cada una: las más usadas van primero.
     */
    fun cargar(context: Context, usos: (String) -> Int = { 0 }): List<AppEntrada> {
        val pm = context.packageManager
        val resultado = LinkedHashMap<String, AppEntrada>()
        val categorias = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (categoria in categorias) {
            val lista = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(categoria), 0)
            for (ri in lista) {
                val info = ri.activityInfo
                val paquete = info.packageName
                if (paquete == context.packageName || paquete in resultado) continue
                val nombre = ri.loadLabel(pm).toString()
                val banner: Bitmap? = try {
                    (info.loadBanner(pm) ?: info.applicationInfo.loadBanner(pm))?.toBitmap(BANNER_W, BANNER_H)
                } catch (e: Exception) {
                    Log.w(TAG, "Sin banner: $paquete", e); null
                }
                val icono: Bitmap? = try {
                    info.loadIcon(pm).toBitmap(ICONO, ICONO)
                } catch (e: Exception) {
                    Log.w(TAG, "Sin ícono: $paquete", e); null
                }
                resultado[paquete] = AppEntrada(paquete, nombre, banner?.asImageBitmap(), icono?.asImageBitmap())
            }
        }
        Log.i(TAG, "Apps encontradas: ${resultado.size}")
        return resultado.values.sortedWith(compareByDescending<AppEntrada> { usos(it.paquete) }.thenBy { it.nombre.lowercase() })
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
