package io.github.granmasterjc.launcher

import android.app.Activity
import android.graphics.Color
import android.media.tv.TvContract
import android.media.tv.TvView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import io.github.granmasterjc.launcher.datos.Entrada
import io.github.granmasterjc.launcher.datos.Entradas

/**
 * Muestra una entrada HDMI a pantalla completa dentro del launcher, con un TvView.
 * Así no se pasa por TV en vivo de Amazon (que pide el PIN de Prime Video).
 * Atrás regresa al launcher. Si la TV no deja abrir la entrada, se usa el respaldo:
 * el servicio de accesibilidad aprieta la entrada en el inicio de Amazon.
 */
class ReproductorEntrada : Activity() {

    private var tv: TvView? = null
    private lateinit var letrero: TextView
    private val reloj = Handler(Looper.getMainLooper())
    private var respondio = false
    private var terminado = false
    private lateinit var entrada: Entrada
    private var conRespaldo = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) { finish(); return }
        entrada = Entrada(
            id = id,
            nombre = intent.getStringExtra(EXTRA_NOMBRE).orEmpty(),
            tipo = 0, estado = 0,
            madre = intent.getStringExtra(EXTRA_MADRE).orEmpty(),
        )
        conRespaldo = intent.getBooleanExtra(EXTRA_RESPALDO, true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val vista = TvView(this)
        letrero = TextView(this).apply {
            text = entrada.nombre
            textSize = 28f
            setTextColor(Color.WHITE)
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
            setPadding(64, 40, 64, 40)
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(vista, FrameLayout.LayoutParams(-1, -1))
            addView(letrero, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        })
        tv = vista

        vista.setCallback(object : TvView.TvInputCallback() {
            override fun onConnectionFailed(inputId: String) { Log.w(TAG, "TvView: conexión fallida $inputId"); fallar() }
            override fun onDisconnected(inputId: String) { Log.w(TAG, "TvView: desconectado $inputId"); fallar() }
            override fun onVideoAvailable(inputId: String) {
                respondio = true
                Log.i(TAG, "TvView: se ve ${entrada.nombre}")
                reloj.postDelayed({ letrero.alpha = 0f }, 3000)
            }
            override fun onVideoUnavailable(inputId: String, reason: Int) {
                respondio = true
                Log.i(TAG, "TvView: sin video en ${entrada.nombre} (motivo $reason)")
                letrero.alpha = 1f
                letrero.text = "${entrada.nombre}: sin señal. ¿Está encendido el aparato?  (Atrás = volver)"
            }
        })

        try {
            vista.tune(id, TvContract.buildChannelUriForPassthroughInput(id))
            Log.i(TAG, "TvView: abriendo ${entrada.nombre} ($id)")
        } catch (e: Exception) {
            Log.w(TAG, "TvView: la TV no dejó abrir la entrada", e)
            fallar(); return
        }
        // Si la TV no contesta nada en 8 s, se usa el respaldo.
        reloj.postDelayed({ if (!respondio) { Log.w(TAG, "TvView: sin respuesta"); fallar() } }, 8000)
    }

    private fun fallar() {
        if (terminado) return
        terminado = true
        val aviso = if (conRespaldo) Entradas.porAmazon(this, entrada) else Entradas.avisoControl(entrada)
        if (aviso.isNotEmpty()) Toast.makeText(this, aviso, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        // OK o Menú muestran otra vez el nombre de la entrada.
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_MENU) {
            letrero.alpha = 1f
            reloj.postDelayed({ letrero.alpha = 0f }, 3000)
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
        const val EXTRA_NOMBRE = "entrada_nombre"
        const val EXTRA_MADRE = "entrada_madre"
        const val EXTRA_RESPALDO = "entrada_respaldo"
    }
}
