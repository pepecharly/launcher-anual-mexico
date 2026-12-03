package io.github.granmasterjc.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.granmasterjc.launcher.datos.Ajustes
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Apps
import io.github.granmasterjc.launcher.datos.Clima
import io.github.granmasterjc.launcher.datos.ServicioClima
import io.github.granmasterjc.launcher.ui.Pantalla
import io.github.granmasterjc.launcher.ui.RaizLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {

    private lateinit var ajustes: Ajustes

    // Estado que lee la interfaz
    private var apps by mutableStateOf<List<AppEntrada>>(emptyList())
    private var clima by mutableStateOf<Clima?>(null)
    private var ahora by mutableStateOf(LocalDateTime.now())
    private var pantalla by mutableStateOf(Pantalla.INICIO)
    private var enPantalla by mutableStateOf(false) // las animaciones solo corren con la app en pantalla
    private var ultimoClima = 0L

    /** Recarga la lista cuando se instala o desinstala una app. */
    private val receptorPaquetes = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.i(TAG, "Cambio de apps: ${intent.action} ${intent.data?.schemeSpecificPart}")
            cargarApps(espera = 2_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ajustes = Ajustes(this)

        // En la pantalla de inicio, ATRÁS no hace nada (un launcher no se "cierra").
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (pantalla != Pantalla.INICIO) pantalla = Pantalla.INICIO
            }
        })

        val filtro = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, receptorPaquetes, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)

        cargarApps()

        // Reloj y clima solo mientras la pantalla está visible (ahorra batería y memoria).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    while (true) {
                        ahora = LocalDateTime.now()
                        delay(60_000L - (System.currentTimeMillis() % 60_000L) + 50)
                    }
                }
                launch {
                    while (true) {
                        if (System.currentTimeMillis() - ultimoClima > INTERVALO_CLIMA) actualizarClima()
                        delay(60_000L)
                    }
                }
            }
        }

        setContent {
            RaizLauncher(
                pantalla = pantalla,
                apps = apps,
                climaReal = clima,
                ahora = ahora,
                activo = enPantalla && pantalla == Pantalla.INICIO,
                ajustes = ajustes,
                onAbrirApp = {
                    ajustes.sumarUso(it.paquete)
                    Apps.abrir(this, it.paquete)
                },
                onCambiarPantalla = { pantalla = it },
                onLugarElegido = { lugar ->
                    ajustes.guardarLugar(lugar.nombre, lugar.latitud, lugar.longitud)
                    clima = null
                    lifecycleScope.launch { actualizarClima() }
                },
                onActualizarClima = { lifecycleScope.launch { actualizarClima() } },
                onRecargarApps = { cargarApps(forzar = true) },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Se presionó Inicio estando ya aquí: volver a la pantalla principal.
        pantalla = Pantalla.INICIO
    }

    override fun onResume() {
        super.onResume()
        enPantalla = true
        ajustes.pausaHasta = 0L // si el usuario vuelve al launcher, se acaba la pausa de "usar el inicio de Amazon"
    }

    override fun onPause() {
        // Se pausa toda animación (paisaje, nubes, partículas) mientras otra app está encima.
        enPantalla = false
        super.onPause()
    }

    override fun onDestroy() {
        unregisterReceiver(receptorPaquetes)
        super.onDestroy()
    }

    private var cargaPendiente: Job? = null

    /**
     * Lee las apps instaladas. Con [espera], junta varios avisos seguidos (Fire OS manda varios
     * PACKAGE_CHANGED al actualizar sus apps) y solo cambia la lista si de verdad cambió:
     * así el carrusel no salta ni pierde el foco.
     */
    private fun cargarApps(espera: Long = 0L, forzar: Boolean = false) {
        cargaPendiente?.cancel()
        cargaPendiente = lifecycleScope.launch {
            if (espera > 0) delay(espera)
            val nuevas = withContext(Dispatchers.IO) { Apps.cargar(this@MainActivity, ajustes::usos) }
            val iguales = nuevas.map { it.paquete to it.nombre } == apps.map { it.paquete to it.nombre }
            if (forzar || !iguales) apps = nuevas else Log.d(TAG, "La lista de apps no cambió")
        }
    }

    private suspend fun actualizarClima() {
        val nuevo = ServicioClima.obtener(ajustes.latitud, ajustes.longitud)
        if (nuevo != null) {
            clima = nuevo
            ultimoClima = System.currentTimeMillis()
        }
    }

    companion object {
        private const val TAG = "MiLauncher"
        private const val INTERVALO_CLIMA = 30 * 60_000L // 30 minutos
    }
}
