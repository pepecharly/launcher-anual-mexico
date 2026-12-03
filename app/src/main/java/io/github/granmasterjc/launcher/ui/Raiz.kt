package io.github.granmasterjc.launcher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.Ajustes
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Clima
import io.github.granmasterjc.launcher.datos.Efectos
import io.github.granmasterjc.launcher.datos.Entradas
import io.github.granmasterjc.launcher.datos.Lugar
import io.github.granmasterjc.launcher.datos.MomentoDia
import io.github.granmasterjc.launcher.datos.ServicioClima
import io.github.granmasterjc.launcher.datos.Temas
import io.github.granmasterjc.launcher.datos.TipoClima
import io.github.granmasterjc.launcher.servicio.HomeRedirectService
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private const val TAG = "MiLauncher"

enum class Pantalla { INICIO, TODAS, AJUSTES, ENTRADAS }

private val NOMBRES_MES = listOf("Automático", "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio",
    "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")

/** Elige el tema (mes, hora y clima, reales o de prueba) y qué pantalla se muestra. */
@Composable
fun RaizLauncher(
    pantalla: Pantalla,
    apps: List<AppEntrada>,
    climaReal: Clima?,
    ahora: LocalDateTime,
    activo: Boolean,
    ajustes: Ajustes,
    onAbrirApp: (AppEntrada) -> Unit,
    onCambiarPantalla: (Pantalla) -> Unit,
    onLugarElegido: (Lugar) -> Unit,
) {
    val context = LocalContext.current
    val mes = if (ajustes.mesPrueba in 1..12) ajustes.mesPrueba else ahora.monthValue
    val tema = remember(ajustes.paquete, mes) { Temas.cargar(context, ajustes.paquete, mes) }
    val momento = MomentoDia.deClave(ajustes.momentoPrueba) ?: MomentoDia.de(ahora)
    val clima = ajustes.climaPrueba.takeIf { it.isNotEmpty() }
        ?.let { ServicioClima.dePrueba(TipoClima.valueOf(it), climaReal) } ?: climaReal

    when (pantalla) {
        Pantalla.INICIO -> PantallaInicio(
            apps = apps, clima = clima, ciudad = ajustes.ciudad, ahora = ahora, tema = tema, momento = momento,
            efectos = ajustes.efectos, activo = activo, onAbrirApp = onAbrirApp,
            onAjustes = { onCambiarPantalla(Pantalla.AJUSTES) },
            onTodas = { onCambiarPantalla(Pantalla.TODAS) },
            onEntradas = { onCambiarPantalla(Pantalla.ENTRADAS) },
        )
        Pantalla.TODAS -> PantallaTodas(
            apps = apps, tema = tema, momento = momento, efectos = ajustes.efectos,
            onAbrirApp = onAbrirApp, onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
        Pantalla.ENTRADAS -> PantallaEntradas(
            ajustes = ajustes,
            onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
        Pantalla.AJUSTES -> PantallaAjustes(
            ajustes = ajustes,
            onLugarElegido = { onLugarElegido(it); onCambiarPantalla(Pantalla.INICIO) },
            onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
    }
}

/** Ajustes: ubicación del clima, apariencia, modo de prueba y el botón Inicio de Fire TV. */
@Composable
private fun PantallaAjustes(ajustes: Ajustes, onLugarElegido: (Lugar) -> Unit, onVolver: () -> Unit) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var texto by remember { mutableStateOf("") }
    var resultados by remember { mutableStateOf<List<Lugar>>(emptyList()) }
    var buscando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var redirigir by remember { mutableStateOf(ajustes.redirigirHome) }
    var campoEnfocado by remember { mutableStateOf(false) }
    val primerFoco = remember { FocusRequester() }
    val servicioActivo = remember { servicioActivo(context) }
    val paquetes = remember { Temas.paquetes(context) }

    LaunchedEffect(Unit) { runCatching { primerFoco.requestFocus() } }

    fun buscar() {
        if (texto.isBlank()) return
        buscando = true
        mensaje = "Buscando…"
        alcance.launch {
            resultados = ServicioClima.buscarLugar(texto)
            buscando = false
            mensaje = if (resultados.isEmpty()) "No encontré ese lugar. Pruebe con otro nombre." else ""
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B1D3A))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 64.dp, vertical = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ajustes", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver, Modifier.focusRequester(primerFoco))
            }

            Seccion("Apariencia")
            Fila {
                BotonTexto("Efectos: ${ajustes.efectos.texto}", {
                    ajustes.cambiarEfectos(Efectos.entries[(ajustes.efectos.ordinal + 1) % Efectos.entries.size])
                })
                if (paquetes.size > 1) {
                    val actual = paquetes.indexOfFirst { it.carpeta == ajustes.paquete }.coerceAtLeast(0)
                    BotonTexto("Tema: ${paquetes[actual].nombre}", {
                        ajustes.cambiarPaquete(paquetes[(actual + 1) % paquetes.size].carpeta)
                    })
                }
            }
            Nota("Rendimiento: menos partículas y carrusel plano (recomendado si la TV va lenta). Completo: todo a 60 cuadros.")

            Seccion("Modo de prueba (se borra al reiniciar la app)")
            Fila {
                BotonTexto("Mes: ${NOMBRES_MES[ajustes.mesPrueba]}", { ajustes.mesPrueba = (ajustes.mesPrueba + 1) % 13 })
                val horas = listOf("", "dia", "tarde", "noche")
                BotonTexto("Hora: ${MomentoDia.deClave(ajustes.momentoPrueba)?.name?.lowercase() ?: "real"}", {
                    ajustes.momentoPrueba = horas[(horas.indexOf(ajustes.momentoPrueba) + 1) % horas.size]
                })
                val climas = listOf("") + TipoClima.entries.map { it.name }
                BotonTexto("Clima: ${ajustes.climaPrueba.takeIf { it.isNotEmpty() }?.let { TipoClima.valueOf(it).texto } ?: "real"}", {
                    ajustes.climaPrueba = climas[(climas.indexOf(ajustes.climaPrueba) + 1) % climas.size]
                })
            }

            Seccion("Ubicación del clima: ${ajustes.ciudad}")
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { buscar() }),
                    modifier = Modifier
                        .width(480.dp)
                        .onFocusChanged { campoEnfocado = it.isFocused }
                        .border(if (campoEnfocado) 3.dp else 1.dp, Color.White.copy(alpha = if (campoEnfocado) 1f else 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { campo ->
                        if (texto.isEmpty()) Text("Escriba su ciudad o alcaldía", color = Color.White.copy(alpha = 0.5f), fontSize = 20.sp)
                        campo()
                    },
                )
                Spacer(Modifier.width(16.dp))
                BotonTexto(if (buscando) "Buscando…" else "Buscar", { buscar() })
            }
            if (mensaje.isNotEmpty()) Nota(mensaje)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                resultados.forEach { lugar -> BotonTexto("${lugar.nombre} · ${lugar.detalle}", { onLugarElegido(lugar) }) }
            }

            Seccion("Botón Inicio del control")
            Nota(
                if (servicioActivo) "El servicio de accesibilidad está ACTIVADO."
                else "El servicio de accesibilidad está APAGADO. Sin él, Inicio abre la pantalla de Amazon."
            )
            Fila {
                BotonTexto(if (redirigir) "Inicio abre este launcher: SÍ" else "Inicio abre este launcher: NO", {
                    redirigir = !redirigir
                    ajustes.redirigirHome = redirigir
                })
                BotonTexto("Usar el inicio de Amazon 30 min", { usarInicioAmazon(context, ajustes) })
                BotonTexto("Abrir ajustes de accesibilidad", { abrirAccesibilidad(context) })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Entradas de la TV (HDMI…): cambia directo, sin pasar por el inicio de Amazon y sin pausar nada. */
@Composable
private fun PantallaEntradas(ajustes: Ajustes, onVolver: () -> Unit) {
    val context = LocalContext.current
    val entradas = remember { Entradas.listar(context) }
    val primerFoco = remember { FocusRequester() }
    var mensaje by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { runCatching { primerFoco.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B1D3A))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 64.dp, vertical = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Entradas", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver)
            }
            if (entradas.isEmpty()) {
                Nota("Esta TV no reporta entradas HDMI. Puede usarlas desde el inicio de Amazon (abajo).")
            } else {
                Seccion("Elija una entrada")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    entradas.forEachIndexed { i, e ->
                        BotonTexto("⎆  ${e.nombre}", {
                            if (!Entradas.abrir(context, e)) mensaje = "No se pudo abrir ${e.nombre}. Pruebe desde el inicio de Amazon."
                        }, if (i == 0) Modifier.focusRequester(primerFoco) else Modifier)
                    }
                }
            }
            if (mensaje.isNotEmpty()) Nota(mensaje)
            Seccion("Otras opciones")
            BotonTexto("Ir al inicio de Amazon (TV en vivo, ajustes de Amazon)", { usarInicioAmazon(context, ajustes) },
                if (entradas.isEmpty()) Modifier.focusRequester(primerFoco) else Modifier)
            Nota("Mientras esté en el inicio de Amazon, este launcher no se encima. Vuelve solo al abrir el launcher, " +
                "al apagar la TV o a los 30 minutos.")
        }
    }
}

@Composable
private fun Seccion(texto: String) {
    Text(texto, color = Color.White, fontSize = 22.sp, modifier = Modifier.padding(top = 26.dp, bottom = 10.dp))
}

@Composable
private fun Nota(texto: String) {
    Text(texto, color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp, modifier = Modifier.padding(vertical = 6.dp))
}

@Composable
private fun Fila(contenido: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { contenido() }
}

/** ¿Está activado nuestro servicio de accesibilidad? */
private fun servicioActivo(context: Context): Boolean {
    val activos = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    val nuestro = ComponentName(context, HomeRedirectService::class.java).flattenToString()
    return activos.split(':').any { it.equals(nuestro, ignoreCase = true) }
}

/** Abre el inicio de Amazon (entradas HDMI, TV en vivo) y pausa la redirección 30 minutos. */
private fun usarInicioAmazon(context: Context, ajustes: Ajustes) {
    ajustes.pausaHasta = System.currentTimeMillis() + 30 * 60_000L
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .setPackage(HomeRedirectService.LAUNCHER_AMAZON)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.w(TAG, "No hay inicio de Amazon en este equipo", e)
        try { // Android TV: ajustes de entradas
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }
}

private fun abrirAccesibilidad(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.w(TAG, "Este equipo no tiene pantalla de accesibilidad", e)
    }
}
