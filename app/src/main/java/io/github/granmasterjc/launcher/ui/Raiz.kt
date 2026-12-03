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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.CompositionLocalProvider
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
import io.github.granmasterjc.launcher.datos.Actividad
import io.github.granmasterjc.launcher.datos.Agenda
import io.github.granmasterjc.launcher.datos.Ajustes
import io.github.granmasterjc.launcher.datos.DatosNoticias
import io.github.granmasterjc.launcher.datos.Fuente
import io.github.granmasterjc.launcher.datos.RegionNoticias
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Clima
import io.github.granmasterjc.launcher.datos.Efectos
import io.github.granmasterjc.launcher.datos.Entradas
import io.github.granmasterjc.launcher.datos.FUENTES
import io.github.granmasterjc.launcher.datos.Tamano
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
    actividades: List<Actividad>,
    noticias: DatosNoticias,
    ahora: LocalDateTime,
    activo: Boolean,
    ajustes: Ajustes,
    onAbrirApp: (AppEntrada) -> Unit,
    onCambiarPantalla: (Pantalla) -> Unit,
    onLugarElegido: (Lugar) -> Unit,
    onActualizarClima: () -> Unit,
    onRecargarApps: () -> Unit,
    onRecargarAgenda: () -> Unit,
    onRecargarNoticias: () -> Unit,
) {
    val context = LocalContext.current
    val hoy = ahora.toLocalDate()
    val agenda = remember(actividades, hoy, ajustes.hora24) { Agenda.mensajes(actividades, hoy, ajustes.hora24) }
    val mes = if (ajustes.mesPrueba in 1..12) ajustes.mesPrueba else ahora.monthValue
    val temaMes = remember(ajustes.paquete, mes) { Temas.cargar(context, ajustes.paquete, mes) }
    // La letra elegida en Ajustes reemplaza a la del mes.
    val tema = remember(temaMes, ajustes.fuente) {
        if (ajustes.fuente.isEmpty()) temaMes else temaMes.copy(fuente = Temas.fuente(ajustes.fuente))
    }
    val ordenadas = remember(apps, ajustes.ordenUso) {
        if (ajustes.ordenUso) apps else apps.sortedBy { it.nombre.lowercase() }
    }
    val enCarrusel = remember(ordenadas, ajustes.ocultas) { ordenadas.filter { it.paquete !in ajustes.ocultas } }
    val columnas = when (ajustes.tamanoApps) { Tamano.CHICO -> 7; Tamano.MEDIANO -> 6; Tamano.GRANDE -> 5 }
    val momento = MomentoDia.deClave(ajustes.momentoPrueba) ?: MomentoDia.de(ahora)
    val clima = ajustes.climaPrueba.takeIf { it.isNotEmpty() }
        ?.let { ServicioClima.dePrueba(TipoClima.valueOf(it), climaReal) } ?: climaReal

    EscalaLetra(ajustes.tamanoLetra.factor) { when (pantalla) {
        Pantalla.INICIO -> PantallaInicio(
            apps = enCarrusel, clima = clima, ciudad = ajustes.ciudad, ahora = ahora, tema = tema, momento = momento,
            efectos = ajustes.efectos, activo = activo, ajustes = ajustes, agenda = agenda,
            noticias = if (ajustes.noticias) noticias else DatosNoticias(), onAbrirApp = onAbrirApp,
            onAjustes = { onCambiarPantalla(Pantalla.AJUSTES) },
            onTodas = { onCambiarPantalla(Pantalla.TODAS) },
            onEntradas = { onCambiarPantalla(Pantalla.ENTRADAS) },
        )
        Pantalla.TODAS -> PantallaTodas(
            apps = ordenadas, tema = tema, momento = momento, efectos = ajustes.efectos, columnas = columnas,
            onAbrirApp = onAbrirApp, onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
        Pantalla.ENTRADAS -> PantallaEntradas(
            ajustes = ajustes,
            onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
        Pantalla.AJUSTES -> PantallaAjustes(
            ajustes = ajustes,
            apps = ordenadas,
            onLugarElegido = { onLugarElegido(it); onCambiarPantalla(Pantalla.INICIO) },
            onActualizarClima = onActualizarClima,
            onRecargarApps = onRecargarApps,
            onRecargarAgenda = onRecargarAgenda,
            onRecargarNoticias = onRecargarNoticias,
            onVolver = { onCambiarPantalla(Pantalla.INICIO) },
            vistaPrevia = { resalto ->
                PantallaInicio(
                    apps = enCarrusel, clima = clima, ciudad = ajustes.ciudad, ahora = ahora, tema = tema, momento = momento,
                    efectos = ajustes.efectos, activo = false, ajustes = ajustes, agenda = agenda,
                    noticias = if (ajustes.noticias) noticias else DatosNoticias(), onAbrirApp = {},
                    onAjustes = {}, onTodas = {}, onEntradas = {}, vistaPrevia = true, resaltar = resalto,
                )
            },
        )
    } }
}

/** Ajustes: apariencia, pantalla de inicio, apps, clima, botón Inicio, Fire TV, modo de prueba y versión. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantallaAjustes(
    ajustes: Ajustes,
    apps: List<AppEntrada>,
    onLugarElegido: (Lugar) -> Unit,
    onActualizarClima: () -> Unit,
    onRecargarApps: () -> Unit,
    onRecargarAgenda: () -> Unit,
    onRecargarNoticias: () -> Unit,
    onVolver: () -> Unit,
    vistaPrevia: @Composable (String) -> Unit,
) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()
    var resalto by remember { mutableStateOf("") }
    var texto by remember { mutableStateOf("") }
    var resultados by remember { mutableStateOf<List<Lugar>>(emptyList()) }
    var buscando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var avisoApps by remember { mutableStateOf("") }
    var redirigir by remember { mutableStateOf(ajustes.redirigirHome) }
    var campoEnfocado by remember { mutableStateOf(false) }
    var verOcultar by remember { mutableStateOf(false) }
    var calendario by remember { mutableStateOf(ajustes.calendarioUrl) }
    var zona by remember { mutableStateOf(ajustes.zonaNoticias) }
    var avisoAgenda by remember { mutableStateOf("") }
    val primerFoco = remember { FocusRequester() }
    val servicioActivo = remember { servicioActivo(context) }
    val paquetes = remember { Temas.paquetes(context) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    fun siNo(v: Boolean) = if (v) "SÍ" else "NO"
    fun <T> siguiente(lista: List<T>, actual: T): T = lista[(lista.indexOf(actual) + 1) % lista.size]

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

    CompositionLocalProvider(LocalAlEnfocar provides { resalto = zonaDe(it) }) {
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1D3A))) {
      Row(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 24.dp)) {
        // Izquierda: las opciones. Derecha: pantalla chica que muestra el resultado.
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ajustes", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver, Modifier.focusRequester(primerFoco))
            }
            Nota("Cada botón cambia la opción al presionar OK. Los cambios se guardan solos.")

            Seccion("Apariencia")
            Fila {
                BotonTexto("Tamaño de letra: ${ajustes.tamanoLetra.texto}", {
                    ajustes.cambiarTamanoLetra(siguiente(Tamano.entries, ajustes.tamanoLetra))
                })
                BotonTexto("Tamaño de apps: ${ajustes.tamanoApps.texto}", {
                    ajustes.cambiarTamanoApps(siguiente(Tamano.entries, ajustes.tamanoApps))
                })
                val claves = FUENTES.map { it.first }
                BotonTexto("Tipo de letra: ${FUENTES.firstOrNull { it.first == ajustes.fuente }?.second ?: "La del mes"}", {
                    ajustes.cambiarFuente(siguiente(claves, ajustes.fuente.takeIf { it in claves } ?: ""))
                })
                BotonTexto("Efectos: ${ajustes.efectos.texto}", {
                    ajustes.cambiarEfectos(siguiente(Efectos.entries, ajustes.efectos))
                })
                if (paquetes.size > 1) {
                    val actual = paquetes.indexOfFirst { it.carpeta == ajustes.paquete }.coerceAtLeast(0)
                    BotonTexto("Tema: ${paquetes[actual].nombre}", {
                        ajustes.cambiarPaquete(paquetes[(actual + 1) % paquetes.size].carpeta)
                    })
                }
            }
            Nota("\"La del mes\" usa la letra de cada tema (Navidad, Halloween…). Efectos: Rendimiento si la TV va lenta.")

            Seccion("Pantalla de inicio")
            Fila {
                BotonTexto("Hora: ${if (ajustes.hora24) "24 horas (19:30)" else "12 horas (7:30 PM)"}", {
                    ajustes.cambiarHora24(!ajustes.hora24)
                })
                BotonTexto("Temperatura: ${if (ajustes.fahrenheit) "°F" else "°C"}", { ajustes.cambiarFahrenheit(!ajustes.fahrenheit) })
                BotonTexto("Saludo del mes: ${siNo(ajustes.mostrarSaludo)}", { ajustes.cambiarMostrarSaludo(!ajustes.mostrarSaludo) })
                BotonTexto("Viento y nubes: ${siNo(ajustes.detallesClima)}", { ajustes.cambiarDetallesClima(!ajustes.detallesClima) })
            }

            Seccion("Apps")
            Fila {
                BotonTexto("Orden: ${if (ajustes.ordenUso) "las más usadas primero" else "por nombre (A-Z)"}", {
                    ajustes.cambiarOrdenUso(!ajustes.ordenUso)
                })
                BotonTexto(if (verOcultar) "Ocultar apps ▲" else "Ocultar apps del carrusel ▼", { verOcultar = !verOcultar })
                BotonTexto("Reiniciar \"más usadas\"", {
                    ajustes.borrarUsos(); onRecargarApps(); avisoApps = "Listo: el orden por uso empieza de cero."
                })
            }
            if (avisoApps.isNotEmpty()) Nota(avisoApps)
            if (verOcultar) {
                Nota("Las apps ocultas no salen en el carrusel, pero siguen en \"Todas las apps\". " +
                    "Ocultas: ${ajustes.ocultas.size} de ${apps.size}.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    apps.forEach { app ->
                        val oculta = app.paquete in ajustes.ocultas
                        BotonTexto(if (oculta) "✕ ${app.nombre} (oculta)" else "✓ ${app.nombre}", { ajustes.alternarOculta(app.paquete) })
                    }
                }
            }

            Seccion("Clima: ${ajustes.ciudad}")
            FlowRow(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { buscar() }),
                    modifier = Modifier
                        .width(320.dp)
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
                Spacer(Modifier.width(16.dp))
                BotonTexto("Actualizar clima ahora", { onActualizarClima(); mensaje = "Clima actualizado." })
            }
            if (mensaje.isNotEmpty()) Nota(mensaje)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                resultados.forEach { lugar -> BotonTexto("${lugar.nombre} · ${lugar.detalle}", { onLugarElegido(lugar) }) }
            }

            Seccion("Agenda del día")
            Fila {
                BotonTexto("Mostrar agenda: ${when (ajustes.agendaLugar) { "ARRIBA" -> "arriba"; "ABAJO" -> "abajo"; else -> "NO" }}", {
                    ajustes.cambiarAgendaLugar(siguiente(listOf("ARRIBA", "ABAJO", "NO"), ajustes.agendaLugar))
                })
                BotonTexto("Leer la agenda otra vez", { onRecargarAgenda(); avisoAgenda = "Leyendo la agenda…" })
            }
            CampoTexto(calendario, { calendario = it }, "Pegue aquí el enlace iCal de Google Calendar", 440.dp)
            Fila {
                BotonTexto("Guardar enlace", {
                    ajustes.cambiarCalendarioUrl(calendario); onRecargarAgenda()
                    avisoAgenda = if (calendario.isBlank()) "Se quitó el calendario." else "Guardado. Leyendo el calendario…"
                })
            }
            if (avisoAgenda.isNotEmpty()) Nota(avisoAgenda)
            Nota("En Google Calendar (en la computadora): Configuración → su calendario → \"Dirección secreta en formato iCal\". " +
                "Ese enlace solo se guarda en esta TV. Las fechas fijas (cumpleaños, pagos) se escriben en el monitor, pestaña Agenda.")

            Seccion("Línea de noticias (abajo, discreta)")
            Fila {
                BotonTexto("Mostrar: ${siNo(ajustes.noticias)}", { ajustes.cambiarNoticias(!ajustes.noticias); onRecargarNoticias() })
                BotonTexto("Región: ${ajustes.regionNoticias.texto}", {
                    ajustes.cambiarRegionNoticias(siguiente(RegionNoticias.entries, ajustes.regionNoticias)); onRecargarNoticias()
                })
            }
            if (ajustes.noticias) {
                Fila {
                    Fuente.entries.forEach { f ->
                        val si = f in ajustes.fuentesNoticias
                        BotonTexto(if (si) "✓ ${f.texto}" else "✕ ${f.texto}", { ajustes.alternarFuente(f); onRecargarNoticias() })
                    }
                }
                Nota("Zona de \"Noticias de mi zona\": ${ajustes.zonaNoticias.ifBlank { "${ajustes.ciudad} (la del clima)" }}")
                FlowRow(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampoTexto(zona, { zona = it }, "Otra zona (vacío = la del clima)", 300.dp)
                    Spacer(Modifier.width(16.dp))
                    BotonTexto("Guardar zona", { ajustes.cambiarZonaNoticias(zona); onRecargarNoticias() })
                }
                Nota("Dólar y euro: Banco Central Europeo (una vez al día). IPC: Yahoo Finanzas, con retraso. Titulares: Google Noticias.")
            }

            Seccion("Botón Inicio del control")
            Nota(
                if (servicioActivo) "El servicio de accesibilidad está ACTIVADO."
                else "El servicio de accesibilidad está APAGADO. Sin él, Inicio abre la pantalla de Amazon."
            )
            Fila {
                BotonTexto("Inicio abre este launcher: ${siNo(redirigir)}", {
                    redirigir = !redirigir
                    ajustes.redirigirHome = redirigir
                })
                BotonTexto("Usar el inicio de Amazon un rato", { usarInicioAmazon(context, ajustes) })
                BotonTexto("Abrir ajustes de accesibilidad", { abrirAccesibilidad(context) })
            }

            Seccion("Anuncios y actualizaciones de Fire TV")
            Nota("Este launcher no puede bloquear las actualizaciones del sistema: eso se hace desde la red de la casa " +
                "(proyecto WiFi). Lo que sí puede apagar usted en los ajustes de Fire TV:")
            Nota("1. Aplicaciones → Appstore → Actualizaciones automáticas: NO.")
            Nota("2. Preferencias → Contenido destacado: reproducción automática de video y de audio: NO.")
            Nota("3. Preferencias → Configuración de privacidad: anuncios basados en intereses, datos de uso del dispositivo " +
                "y datos de uso de apps: NO.")
            Nota("4. Preferencias → Supervisión de datos: SÍ (descarga menos contenido de fondo).")
            Fila {
                BotonTexto("Abrir ajustes de Fire TV", { abrirAjustesSistema(context) })
            }

            Seccion("Modo de prueba (se borra al reiniciar la app)")
            Fila {
                BotonTexto("Mes: ${NOMBRES_MES[ajustes.mesPrueba]}", { ajustes.mesPrueba = (ajustes.mesPrueba + 1) % 13 })
                val horas = listOf("", "dia", "tarde", "noche")
                BotonTexto("Hora: ${MomentoDia.deClave(ajustes.momentoPrueba)?.name?.lowercase() ?: "real"}", {
                    ajustes.momentoPrueba = siguiente(horas, ajustes.momentoPrueba)
                })
                val climas = listOf("") + TipoClima.entries.map { it.name }
                BotonTexto("Clima: ${ajustes.climaPrueba.takeIf { it.isNotEmpty() }?.let { TipoClima.valueOf(it).texto } ?: "real"}", {
                    ajustes.climaPrueba = siguiente(climas, ajustes.climaPrueba)
                })
            }

            Seccion("Acerca de")
            Nota("Launcher Anual México $version · github.com/pepecharly/launcher-anual-mexico · © 2026 pepecharly · Uso libre sin fines comerciales")
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.width(400.dp)) {
            Text("Así se verá", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Miniatura(400.dp) { vistaPrevia(resalto) }
            Spacer(Modifier.height(10.dp))
            Text(DESCRIPCION[resalto] ?: DESCRIPCION.getValue(""), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
            if (resalto.isNotEmpty() && resalto != "todo") {
                Text("El marco amarillo señala lo que cambia.", color = Color(0xFFFFD54F), fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
      }
    }
    }
}

/** Qué parte de la pantalla cambia con cada botón de Ajustes (según su texto). */
private fun zonaDe(t: String): String = when {
    t.startsWith("Tamaño de letra") -> "letra"
    t.startsWith("Tipo de letra") -> "fuente"
    t.startsWith("Hora:") && t.contains("horas") -> "hora"
    t.startsWith("Temperatura") || t.startsWith("Viento y nubes") || t.startsWith("Actualizar clima") ||
        t.startsWith("Buscar") || t.contains(" · ") -> "clima"
    t.startsWith("Saludo") -> "saludo"
    t.startsWith("Mostrar agenda") || t.startsWith("Leer la agenda") || t.startsWith("Guardar enlace") -> "agenda"
    t.startsWith("Mostrar:") || t.startsWith("Región") || t.startsWith("Guardar zona") -> "noticias"
    (t.startsWith("✓ ") || t.startsWith("✕ ")) && Fuente.entries.any { t.endsWith(it.texto) } -> "noticias"
    t.startsWith("Tamaño de apps") || t.startsWith("Orden") || t.startsWith("Ocultar") || t.startsWith("Reiniciar") ||
        t.startsWith("✓ ") || t.startsWith("✕ ") -> "apps"
    t.startsWith("Efectos") || t.startsWith("Tema:") || t.startsWith("Mes:") || t.startsWith("Hora:") || t.startsWith("Clima:") -> "todo"
    else -> ""
}

private val DESCRIPCION = mapOf(
    "" to "Mueva el control por las opciones: aquí verá cómo queda la pantalla de inicio.",
    "letra" to "Tamaño de letra: cambia la hora, la fecha, el saludo, el clima y el nombre de la app.",
    "fuente" to "Tipo de letra: se usa en el saludo, la hora, la fecha y el nombre de la app.",
    "hora" to "Formato de la hora: 12 horas (7:30 PM) o 24 horas (19:30).",
    "clima" to "Clima: temperatura, ciudad, viento y nubes (arriba a la derecha).",
    "saludo" to "El saludo del mes, arriba de la hora.",
    "apps" to "Carrusel de apps: tamaño, orden y cuáles aparecen.",
    "agenda" to "Letrero de la agenda: actividades de hoy y mañana.",
    "noticias" to "Línea de noticias: dólar, euro, IPC y titulares, hasta abajo.",
    "todo" to "Cambia toda la pantalla: tema, mes, hora del día, clima o efectos.",
)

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
private fun CampoTexto(valor: String, onCambio: (String) -> Unit, pista: String, ancho: androidx.compose.ui.unit.Dp) {
    var enfocado by remember { mutableStateOf(false) }
    BasicTextField(
        value = valor,
        onValueChange = onCambio,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
        cursorBrush = SolidColor(Color.White),
        modifier = Modifier
            .padding(vertical = 6.dp)
            .width(ancho)
            .onFocusChanged { enfocado = it.isFocused }
            .border(if (enfocado) 3.dp else 1.dp, Color.White.copy(alpha = if (enfocado) 1f else 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        decorationBox = { campo ->
            if (valor.isEmpty()) Text(pista, color = Color.White.copy(alpha = 0.5f), fontSize = 18.sp)
            campo()
        },
    )
}

@Composable
private fun Seccion(texto: String) {
    Text(texto, color = Color.White, fontSize = 22.sp, modifier = Modifier.padding(top = 26.dp, bottom = 10.dp))
}

@Composable
private fun Nota(texto: String) {
    Text(texto, color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp, modifier = Modifier.padding(vertical = 6.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Fila(contenido: @Composable () -> Unit) {
    // Si no caben en una línea, bajan a la siguiente.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { contenido() }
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

private fun abrirAjustesSistema(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.w(TAG, "No se pudieron abrir los ajustes del sistema", e)
    }
}

private fun abrirAccesibilidad(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.w(TAG, "Este equipo no tiene pantalla de accesibilidad", e)
    }
}
