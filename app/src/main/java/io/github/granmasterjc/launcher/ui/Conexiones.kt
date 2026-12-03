package io.github.granmasterjc.launcher.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.Ajustes
import io.github.granmasterjc.launcher.datos.Conexion
import io.github.granmasterjc.launcher.datos.Entrada
import io.github.granmasterjc.launcher.datos.Entradas
import io.github.granmasterjc.launcher.datos.Equipo
import io.github.granmasterjc.launcher.datos.FormaEntrada
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val FONDO = Color(0xFF0B1D3A)
private val VERDE = Color(0xFF66BB6A)
private val AMARILLO = Color(0xFFFFCA28)
private val GRIS = Color.White.copy(alpha = 0.55f)

/** Nombre que se muestra: "HDMI 4 · PlayStation 4". El nombre del usuario reemplaza al del aparato. */
private fun titulo(e: Entrada, alias: String?): String {
    val segundo = alias?.takeIf { it.isNotBlank() } ?: e.dispositivo
    return if (segundo.isEmpty()) e.nombre else "${e.nombre} · $segundo"
}

/**
 * Entradas y conexiones: HDMI, antena/cable, red, audio y USB, cada una con su estado.
 * Las entradas de video se pueden renombrar (HDMI 1 → PlayStation, Cable → izzi).
 */
@Composable
internal fun PantallaEntradas(ajustes: Ajustes, onVolver: () -> Unit, onTv: () -> Unit) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var recarga by remember { mutableIntStateOf(0) }
    val entradas = remember(recarga) { Entradas.listar(context) }
    val redes = remember(recarga) { Equipo.redes(context) }
    val audio = remember(recarga) { Equipo.audio(context) }
    val usb = remember(recarga) { Equipo.usb(context) }
    val reproductores = remember(recarga) { Equipo.reproductores(context) }
    val primerFoco = remember { FocusRequester() }
    var mensaje by remember { mutableStateOf("") }
    var editando by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var velocidad by remember { mutableStateOf("") }
    val forma = FormaEntrada.entries.firstOrNull { it.name == ajustes.formaEntrada } ?: FormaEntrada.AUTO
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { recarga++ }
    LaunchedEffect(Unit) { runCatching { primerFoco.requestFocus() } }
    // Al volver del HDMI (o de VLC) se leen otra vez los estados: "con señal", "sin señal"…
    val ciclo = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(ciclo) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) recarga++
        }
        ciclo.lifecycle.addObserver(obs)
        onDispose { ciclo.lifecycle.removeObserver(obs) }
    }

    Box(Modifier.fillMaxSize().background(FONDO)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 64.dp, vertical = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Entradas y conexiones", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("☼  Propiedades de la TV", onTv)
                BotonTexto("← Volver", onVolver)
            }

            Seccion("Video")
            if (entradas.isEmpty()) Nota("Esta TV no reporta entradas. Use el botón de entradas del control.")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entradas.forEachIndexed { i, e ->
                    val suAlias = ajustes.aliasEntradas[e.id]
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BotonTexto((if (e.esSintonizador) "📡  " else "⎆  ") + titulo(e, suAlias), {
                            mensaje = Entradas.abrir(context, e, forma)
                        }, if (i == 0) Modifier.focusRequester(primerFoco) else Modifier)
                        Estado(e.nivel, e.textoEstado)
                        BotonTexto("✎ Nombre", { editando = e.id; alias = suAlias.orEmpty() })
                    }
                    if (editando == e.id) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            CampoTexto(alias, { alias = it },
                                if (e.esSintonizador) "Ej.: izzi, Cablevisión, Totalplay, Antena" else "Ej.: PlayStation, Nintendo, Decodificador",
                                420.dp, onListo = { ajustes.cambiarAlias(e.id, alias); editando = "" })
                            BotonTexto("Guardar", { ajustes.cambiarAlias(e.id, alias); editando = "" })
                            BotonTexto("Cancelar", { editando = "" })
                        }
                    }
                }
            }
            if (mensaje.isNotEmpty()) Nota(mensaje)
            Fila {
                BotonTexto("Forma de cambiar: ${forma.texto}", {
                    ajustes.cambiarFormaEntrada(siguiente(FormaEntrada.entries, forma).name); mensaje = ""
                })
                BotonTexto("Actualizar", { recarga++ })
            }
            Nota(when (forma) {
                FormaEntrada.AUTO -> "Automática: muestra la entrada aquí mismo; si la TV no lo permite, la aprieta en el inicio de Amazon."
                FormaEntrada.DENTRO -> "Dentro del launcher: la entrada se ve a pantalla completa. Atrás regresa aquí."
                FormaEntrada.AMAZON -> "Con el inicio de Amazon: el servicio de accesibilidad abre el inicio de Amazon y aprieta la entrada."
                FormaEntrada.AVISO -> "Solo avisar: le recuerda usar el botón de entradas del control."
            })
            Nota("Verde: con imagen o cable conectado. Amarillo: el aparato está en reposo o no manda señal. Gris: sin cable. " +
                "Para que una consola (PlayStation, Nintendo) se encienda sola al elegirla, active en la consola el " +
                "enlace de dispositivos HDMI (PS4: Ajustes → Sistema → Activar enlace de dispositivos HDMI).")
            Nota("Antena y cable usan un solo sintonizador y se abren en TV en vivo de Amazon. Si pide el PIN de Prime Video, " +
                "es el control parental de Amazon: se apaga en Ajustes de Fire TV → Preferencias → Control parental.")

            Seccion("Red")
            redes.forEach { FilaConexion(it) }
            Fila {
                if (Equipo.faltaPermisoRed(context)) {
                    BotonTexto("Mostrar nombre de la Wi-Fi", { pedirPermiso.launch(Manifest.permission.ACCESS_COARSE_LOCATION) })
                }
                BotonTexto(if (velocidad == "…") "Midiendo…" else "Medir velocidad de internet", {
                    if (velocidad != "…") {
                        velocidad = "…"
                        alcance.launch {
                            velocidad = withContext(Dispatchers.IO) {
                                runCatching { "Internet: %.0f Mbps de bajada (prueba de 10 s con Cloudflare).".format(Equipo.medirVelocidad()) }
                                    .getOrElse { "No se pudo medir: ${it.message ?: "sin conexión"}" }
                            }
                        }
                    }
                })
                BotonTexto("Ajustes de red", { Equipo.abrirPantalla(context, Equipo.PantallaTv.RED) })
            }
            if (velocidad.isNotEmpty() && velocidad != "…") Nota(velocidad)
            if (Equipo.faltaPermisoRed(context)) {
                Nota("Android 9 solo muestra el nombre de la Wi-Fi si la app tiene permiso de ubicación. No se usa la ubicación para nada más.")
            }

            Seccion("Audio")
            if (audio.isEmpty()) Nota("La TV no reporta salidas de audio.")
            audio.forEach { FilaConexion(it) }
            Fila { BotonTexto("Ajustes de sonido", { Equipo.abrirPantalla(context, Equipo.PantallaTv.SONIDO) }) }

            Seccion("USB")
            if (usb.isEmpty()) {
                Nota("No hay una memoria USB portátil conectada. Una USB \"adoptada\" como almacenamiento interno no aparece aquí.")
            }
            usb.forEach { FilaConexion(it) }
            Fila {
                reproductores.forEach { (paquete, nombre) ->
                    BotonTexto("▶  Fotos, videos y música con $nombre", { if (!Equipo.abrirApp(context, paquete)) mensaje = "No se pudo abrir $nombre." })
                }
            }
            if (reproductores.isEmpty()) Nota("Para ver fotos, videos y música de la USB, instale VLC desde la Appstore.")

            Seccion("Otras opciones")
            BotonTexto("Ir al inicio de Amazon (TV en vivo, ajustes de Amazon)", { usarInicioAmazon(context, ajustes) })
            Nota("Mientras esté en el inicio de Amazon, este launcher no se encima. Vuelve solo al abrir el launcher, " +
                "al apagar la TV o a los 30 minutos.")
        }
    }
}

@Composable
private fun Estado(nivel: Int, texto: String) {
    val color = when (nivel) { 0 -> VERDE; 1 -> AMARILLO; else -> GRIS }
    Text((if (nivel < 2) "● " else "○ ") + texto, color = color, fontSize = 16.sp)
}

@Composable
private fun FilaConexion(c: Conexion) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(c.nombre, color = Color.White, fontSize = 18.sp, modifier = Modifier.width(260.dp))
        Estado(if (c.activa) 0 else 2, if (c.activa) "Activa" else "Inactiva")
        Spacer(Modifier.width(20.dp))
        Text(c.detalle, color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
    }
}

/**
 * Propiedades de la TV: volumen aquí mismo; imagen y sonido en las pantallas de Amazon
 * (una app no puede cambiar el brillo ni el modo de imagen de una TV Fire).
 */
@Composable
internal fun PantallaTv(onVolver: () -> Unit) {
    val context = LocalContext.current
    val primerFoco = remember { FocusRequester() }
    var cambio by remember { mutableIntStateOf(0) }
    val (vol, max) = remember(cambio) { Equipo.volumen(context) }
    val mudo = remember(cambio) { Equipo.silenciada(context) }
    var mensaje by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { runCatching { primerFoco.requestFocus() } }
    fun abrir(p: Equipo.PantallaTv) { if (!Equipo.abrirPantalla(context, p)) mensaje = "Esta TV no dejó abrir esa pantalla." }

    Box(Modifier.fillMaxSize().background(FONDO)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 64.dp, vertical = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Propiedades de la TV", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver)
            }

            Seccion("Volumen: ${if (mudo) "silencio" else "$vol de $max"}")
            Fila {
                BotonTexto("−  Bajar", { Equipo.cambiarVolumen(context, -1); cambio++ }, Modifier.focusRequester(primerFoco))
                BotonTexto("+  Subir", { Equipo.cambiarVolumen(context, 1); cambio++ })
                BotonTexto("Silencio: ${siNo(mudo)}", { Equipo.cambiarVolumen(context, 0); cambio++ })
            }

            Seccion("Imagen y sonido")
            Fila {
                Equipo.PantallaTv.entries.forEach { p -> BotonTexto(p.texto, { abrir(p) }) }
                BotonTexto("Panel rápido de Fire TV", {
                    if (!Equipo.abrirPanelRapido(context)) mensaje = "Deje apretado el botón Inicio del control para ver el panel rápido."
                })
            }
            if (mensaje.isNotEmpty()) Nota(mensaje)
            Nota("El brillo, el contraste y el modo de imagen los controla la TV (Amazon y el fabricante). Una app no puede " +
                "cambiarlos directamente: estos botones abren la pantalla de la TV donde se ajustan.")
        }
    }
}
