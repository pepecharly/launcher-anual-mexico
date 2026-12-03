package io.github.granmasterjc.launcher

import android.app.Activity
import android.graphics.Color
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.media.tv.TvView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import io.github.granmasterjc.launcher.datos.Entrada
import io.github.granmasterjc.launcher.datos.Entradas

/**
 * Muestra una entrada HDMI a pantalla completa dentro del launcher, con un TvView.
 * Así no se pasa por TV en vivo de Amazon (que pide el PIN de Prime Video).
 *
 * - Mientras carga: "Cargando…".
 * - Sin señal: un aviso en el centro. El TvView se oculta, porque en esta TV la capa de video
 *   tapa cualquier texto encima de ella (por eso antes solo se veía negro).
 * - OK: vuelve a intentar; si es una consola (aparato CEC), la abre desde el inicio de Amazon,
 *   que sí puede encenderla. Atrás regresa al launcher.
 */
class ReproductorEntrada : Activity() {

    private var tv: TvView? = null
    private lateinit var letrero: TextView
    private lateinit var aviso: TextView
    private val reloj = Handler(Looper.getMainLooper())
    private var respondio = false
    private var terminado = false
    private var sinSenal = false
    private lateinit var entrada: Entrada
    private var conRespaldo = true

    private val titulo get() = entrada.dispositivo.ifEmpty { entrada.nombre }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) { finish(); return }
        entrada = Entrada(
            id = id,
            nombre = intent.getStringExtra(EXTRA_NOMBRE).orEmpty(),
            tipo = 0, estado = 0,
            dispositivo = intent.getStringExtra(EXTRA_DISPOSITIVO).orEmpty(),
            sintonizar = intent.getStringExtra(EXTRA_SINTONIZAR) ?: id,
        )
        conRespaldo = intent.getBooleanExtra(EXTRA_RESPALDO, true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val vista = TvView(this)
        letrero = TextView(this).apply {
            text = if (entrada.dispositivo.isEmpty()) entrada.nombre else "${entrada.nombre} · ${entrada.dispositivo}"
            textSize = 28f
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
            setPadding(64, 40, 64, 40)
        }
        aviso = TextView(this).apply {
            text = "$titulo: cargando…"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setLineSpacing(0f, 1.25f)
            setPadding(160, 0, 160, 0)
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(vista, FrameLayout.LayoutParams(-1, -1))
            addView(aviso, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
            addView(letrero, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        })
        tv = vista

        vista.setCallback(object : TvView.TvInputCallback() {
            override fun onConnectionFailed(inputId: String) { Log.w(TAG, "TvView: conexión fallida $inputId"); fallar() }
            override fun onDisconnected(inputId: String) { Log.w(TAG, "TvView: desconectado $inputId"); fallar() }
            override fun onVideoAvailable(inputId: String) {
                respondio = true
                sinSenal = false
                Entradas.senal[entrada.id] = true
                Log.i(TAG, "TvView: se ve $titulo")
                vista.visibility = View.VISIBLE
                aviso.visibility = View.GONE
                letrero.visibility = View.VISIBLE
                reloj.postDelayed({ letrero.visibility = View.GONE }, 3000)
            }
            override fun onVideoUnavailable(inputId: String, reason: Int) {
                respondio = true
                Log.i(TAG, "TvView: sin video en $titulo (motivo $reason)")
                if (reason == TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING) {
                    aviso.text = "$titulo: cargando…"
                    aviso.visibility = View.VISIBLE
                    return
                }
                mostrarSinSenal()
            }
        })
        sintonizar()
        // Si la TV no contesta nada en 8 s, se usa el respaldo.
        reloj.postDelayed({ if (!respondio) { Log.w(TAG, "TvView: sin respuesta"); fallar() } }, 8000)
    }

    private fun sintonizar() {
        val vista = tv ?: return
        try {
            // Si hay consola (aparato CEC), se abre la suya: la TV le manda <Set Stream Path> y la despierta.
            vista.tune(entrada.sintonizar, TvContract.buildChannelUriForPassthroughInput(entrada.sintonizar))
            Log.i(TAG, "TvView: abriendo $titulo (${entrada.sintonizar})")
        } catch (e: Exception) {
            Log.w(TAG, "TvView: la TV no dejó abrir la entrada", e)
            fallar()
        }
    }

    private fun mostrarSinSenal() {
        sinSenal = true
        Entradas.senal[entrada.id] = false
        // La capa de video tapa el texto: se oculta para que el aviso se vea.
        tv?.visibility = View.INVISIBLE
        letrero.visibility = View.GONE
        aviso.visibility = View.VISIBLE
        aviso.text = if (entrada.dispositivo.isNotEmpty() && conRespaldo) {
            "${entrada.nombre} · ${entrada.dispositivo}: sin señal.\n" +
                "Puede estar en reposo. OK = encenderla con el inicio de Amazon · Atrás = volver\n\n" +
                "Para que encienda sola, en la consola active el enlace de dispositivos HDMI\n" +
                "(PS4: Ajustes → Sistema → Activar enlace de dispositivos HDMI)."
        } else {
            "${entrada.nombre}: sin señal.\nEncienda el aparato o elija otra entrada.\n\nOK = intentar otra vez · Atrás = volver"
        }
    }

    private fun fallar() {
        if (terminado) return
        terminado = true
        val texto = if (conRespaldo) Entradas.porAmazon(this, entrada) else Entradas.avisoControl(entrada)
        if (texto.isNotEmpty()) Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            if (sinSenal) {
                if (entrada.dispositivo.isNotEmpty() && conRespaldo) {
                    // Amazon sí puede encender la consola por HDMI-CEC.
                    Log.i(TAG, "Sin señal en $titulo: se abre desde el inicio de Amazon")
                    fallar()
                } else {
                    sinSenal = false
                    tv?.visibility = View.VISIBLE
                    aviso.text = "$titulo: cargando…"
                    sintonizar()
                }
            } else {
                letrero.visibility = View.VISIBLE
                reloj.postDelayed({ letrero.visibility = View.GONE }, 3000)
            }
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            letrero.visibility = View.VISIBLE
            reloj.postDelayed({ letrero.visibility = View.GONE }, 3000)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    /** Al salir (Atrás, Inicio u otra app) se suelta la entrada: no gasta memoria en segundo plano. */
    override fun onStop() {
        super.onStop()
        terminado = true
        reloj.removeCallbacksAndMessages(null)
        runCatching { tv?.reset() }
        if (!isFinishing) finish()
    }

    companion object {
        private const val TAG = "MiLauncher"
        const val EXTRA_ID = "entrada_id"
        const val EXTRA_SINTONIZAR = "entrada_sintonizar"
        const val EXTRA_NOMBRE = "entrada_nombre"
        const val EXTRA_DISPOSITIVO = "entrada_dispositivo"
        const val EXTRA_RESPALDO = "entrada_respaldo"
    }
}
