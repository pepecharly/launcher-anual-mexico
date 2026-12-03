package io.github.granmasterjc.launcher.servicio

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import io.github.granmasterjc.launcher.MainActivity
import io.github.granmasterjc.launcher.datos.Ajustes

/**
 * Fire TV no deja cambiar el launcher. Este servicio ve cuando aparece el inicio de Amazon
 * (com.amazon.tv.launcher) y abre el nuestro encima, igual que Projectivy.
 * NUNCA se desactiva el launcher de Amazon: en una TV Fire maneja HDMI, TV en vivo y ajustes.
 */
class HomeRedirectService : AccessibilityService() {

    private var ultimaVez = 0L

    override fun onAccessibilityEvent(evento: AccessibilityEvent?) {
        if (evento == null || evento.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val paquete = evento.packageName?.toString() ?: return
        if (paquete != LAUNCHER_AMAZON) return
        val clase = evento.className?.toString().orEmpty()
        Log.d(TAG, "Ventana de Amazon: $clase")

        // Solo la pantalla de inicio. Otras pantallas de Amazon (entradas HDMI, etc.) se respetan.
        if (!clase.contains("Home", ignoreCase = true)) return

        val ajustes = Ajustes(this)
        if (!ajustes.redirigirHome) return
        if (System.currentTimeMillis() < ajustes.pausaHasta) {
            Log.d(TAG, "Redirección en pausa")
            return
        }

        // Evita abrir dos veces seguidas si llegan varios eventos juntos.
        val ahora = SystemClock.elapsedRealtime()
        if (ahora - ultimaVez < 1500) return
        ultimaVez = ahora

        Log.i(TAG, "Inicio de Amazon detectado ($clase): abriendo Launcher Anual")
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo abrir el launcher", e)
        }
    }

    override fun onInterrupt() = Unit

    companion object {
        private const val TAG = "MiLauncher"
        const val LAUNCHER_AMAZON = "com.amazon.tv.launcher"
    }
}
