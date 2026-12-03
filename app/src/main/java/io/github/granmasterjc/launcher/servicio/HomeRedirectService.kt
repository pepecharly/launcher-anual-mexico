package io.github.granmasterjc.launcher.servicio

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import io.github.granmasterjc.launcher.MainActivity
import androidx.core.content.ContextCompat
import io.github.granmasterjc.launcher.datos.Ajustes

/**
 * Fire TV no deja cambiar el launcher. Este servicio ve cuando aparece el inicio de Amazon
 * (com.amazon.tv.launcher) y abre el nuestro encima, igual que Projectivy.
 * NUNCA se desactiva el launcher de Amazon: en una TV Fire maneja HDMI, TV en vivo y ajustes.
 */
class HomeRedirectService : AccessibilityService() {

    private var ultimaVez = 0L

    /** Al apagar la TV se cancela la pausa: al encender, Inicio vuelve a abrir este launcher. */
    private val alApagar = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            Log.i(TAG, "Pantalla apagada: se cancela la pausa")
            Ajustes(c).pausaHasta = 0L
        }
    }

    private val reloj = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instancia = this
        // El servicio arranca al encender o reiniciar la TV: nunca empezar en pausa.
        Ajustes(this).pausaHasta = 0L
        ContextCompat.registerReceiver(this, alApagar, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        Log.i(TAG, "Servicio de Inicio conectado")
    }

    override fun onDestroy() {
        if (instancia === this) instancia = null
        reloj.removeCallbacksAndMessages(null)
        runCatching { unregisterReceiver(alApagar) }
        super.onDestroy()
    }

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

    /**
     * Respaldo para cambiar de entrada en Fire TV: busca en el inicio de Amazon el mosaico con el nombre
     * de la entrada ("HDMI 1", "PlayStation 4") y lo aprieta. Lo intenta unos 12 s, bajando por las filas.
     */
    private fun buscarYPulsar(nombres: List<String>, intento: Int) {
        val raiz = rootInActiveWindow
        if (raiz != null && raiz.packageName?.toString() == LAUNCHER_AMAZON) {
            val nodo = nombres.firstNotNullOfOrNull { buscar(raiz, it) }
            if (nodo != null) {
                var n: AccessibilityNodeInfo? = nodo
                while (n != null && !n.isClickable) n = n.parent
                val ok = (n ?: nodo).performAction(AccessibilityNodeInfo.ACTION_CLICK)
                Log.i(TAG, "Entrada '${nombres.first()}' en el inicio de Amazon: ${if (ok) "apretada" else "no se pudo apretar"}")
                if (ok) return
            } else if (intento % 2 == 1) {
                // La fila de Entradas puede estar más abajo: se baja una vez.
                desplazable(raiz)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            }
        }
        if (intento < 17) {
            reloj.postDelayed({ buscarYPulsar(nombres, intento + 1) }, 700)
        } else {
            Log.w(TAG, "No se encontró '${nombres.first()}' en el inicio de Amazon")
            Toast.makeText(this, "No encontré ${nombres.first()} aquí. Elíjala en la fila Entradas o use el botón de entradas del control.",
                Toast.LENGTH_LONG).show()
        }
    }

    private fun buscar(raiz: AccessibilityNodeInfo, nombre: String): AccessibilityNodeInfo? =
        raiz.findAccessibilityNodeInfosByText(nombre).orEmpty().firstOrNull { n ->
            val texto = (n.text ?: n.contentDescription)?.toString()?.trim().orEmpty()
            texto.equals(nombre, ignoreCase = true) || texto.startsWith("$nombre ", ignoreCase = true)
        }

    private fun desplazable(n: AccessibilityNodeInfo, prof: Int = 0): AccessibilityNodeInfo? {
        if (n.isScrollable) return n
        if (prof > 12) return null
        for (i in 0 until n.childCount) {
            val h = n.getChild(i) ?: continue
            desplazable(h, prof + 1)?.let { return it }
        }
        return null
    }

    companion object {
        private const val TAG = "MiLauncher"
        const val LAUNCHER_AMAZON = "com.amazon.tv.launcher"

        @Volatile private var instancia: HomeRedirectService? = null

        /** Abre el inicio de Amazon y aprieta la entrada. false = el servicio no está activo. */
        fun pulsarEntrada(context: Context, nombres: List<String>): Boolean {
            val s = instancia ?: return false
            // Pausa corta: que el servicio no regrese al launcher mientras aprieta la entrada.
            Ajustes(context).pausaHasta = System.currentTimeMillis() + 20_000L
            return try {
                context.startActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(LAUNCHER_AMAZON)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                s.reloj.removeCallbacksAndMessages(null)
                s.reloj.postDelayed({ s.buscarYPulsar(nombres, 0) }, 1200)
                true
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo abrir el inicio de Amazon", e)
                false
            }
        }
    }
}
