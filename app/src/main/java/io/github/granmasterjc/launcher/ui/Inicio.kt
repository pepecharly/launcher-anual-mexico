package io.github.granmasterjc.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.Ajustes
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Clima
import io.github.granmasterjc.launcher.datos.DatosNoticias
import io.github.granmasterjc.launcher.datos.Efectos
import io.github.granmasterjc.launcher.datos.MomentoDia
import io.github.granmasterjc.launcher.datos.TemaMes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES_MX = Locale("es", "MX")
private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE", ES_MX)
private val FORMATO_FECHA = DateTimeFormatter.ofPattern("d 'de' MMMM", ES_MX)
val SOMBRA = Shadow(Color(0xCC000000), Offset(2f, 3f), 8f)

/** Pantalla principal: paisaje vivo, hora, clima y carrusel de apps decoradas con el tema del mes. */
@Composable
fun PantallaInicio(
    apps: List<AppEntrada>,
    clima: Clima?,
    ciudad: String,
    ahora: LocalDateTime,
    tema: TemaMes,
    momento: MomentoDia,
    efectos: Efectos,
    activo: Boolean,
    ajustes: Ajustes,
    agenda: List<String>,
    noticias: DatosNoticias,
    onAbrirApp: (AppEntrada) -> Unit,
    onAjustes: () -> Unit,
    onTodas: () -> Unit,
    onEntradas: () -> Unit,
    onTv: () -> Unit = {},
    /** true = miniatura de Ajustes: sin animación, sin foco y con el fondo reducido. */
    vistaPrevia: Boolean = false,
    /** Parte que se marca en la miniatura: "letra", "hora", "clima", "saludo", "apps", "agenda", "noticias", "todo". */
    resaltar: String = "",
) {
    val context = LocalContext.current
    val fuente = remember(tema.fuente) { familia(tema.fuente) }
    val acento = Color(tema.acento)
    var indice by rememberSaveable { mutableIntStateOf(0) }
    if (indice > apps.lastIndex && apps.isNotEmpty()) indice = apps.lastIndex
    val focoCarrusel = remember { FocusRequester() }
    val tiempo = if (vistaPrevia) remember { mutableFloatStateOf(12f) } else rememberReloj(activo, fpsDe(efectos))

    // Adornos del mes (unos 600 KB cada uno en memoria; solo los del mes actual).
    var decos by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    LaunchedEffect(tema.decoracion.imagenes) {
        decos = withContext(Dispatchers.IO) {
            tema.decoracion.imagenes.mapNotNull { cargarImagen(context, it, transparente = true) }
        }
    }
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty() && !vistaPrevia) runCatching { focoCarrusel.requestFocus() }
    }
    val marca = { clave: String -> Modifier.marcar(resaltar == clave || (clave == "letra" && resaltar == "fuente")) }

    Box(Modifier.fillMaxSize().then(marca("todo"))) {
        FondoTema(tema.fondo(momento), if (vistaPrevia) Efectos.RENDIMIENTO else efectos)
        CapaClima(clima, momento, tema, efectos, tiempo)

        val conLinea = ajustes.noticias && (noticias.indicadores.isNotEmpty() || noticias.titulares.isNotEmpty())
        Column(Modifier.fillMaxSize().padding(start = 48.dp, end = 48.dp, top = 22.dp, bottom = if (conLinea) 4.dp else 22.dp)) {
            BarraSuperior(tema, fuente, acento, clima, ciudad, ahora, ajustes, resaltar)
            if (ajustes.agendaLugar == "ARRIBA") LetreroAgenda(agenda, acento, activo, Modifier.padding(top = 8.dp).then(marca("agenda")))
            Spacer(Modifier.weight(1f))
            // Nombre de la app enfocada, con la letra del mes.
            val enfocada = apps.getOrNull(indice)
            Text(
                enfocada?.nombre ?: "",
                style = TextStyle(fontFamily = fuente, fontSize = 34.sp, color = acento, shadow = SOMBRA),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().then(marca("letra")),
            )
            Text(
                "${tema.titulo} · OK para abrir",
                style = TextStyle(fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f), shadow = SOMBRA),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            // Al bajar desde el carrusel, el foco va SIEMPRE a "Todas las apps" (la de la izquierda).
            // (focusRestorer no bastaba: la TV elegía el botón más cercano, Ajustes.)
            val primerBoton = remember { FocusRequester() }
            EscalaTodo(ajustes.tamanoApps.factor) {
                if (vistaPrevia) CarruselEstatico(apps, tema, decos, marca("apps"))
                else Carrusel(
                    apps = apps, indice = indice, onIndice = { indice = it }, tema = tema, decos = decos,
                    tiempo = tiempo, efectos = efectos, focusRequester = focoCarrusel,
                    onAbrir = onAbrirApp,
                    modifier = Modifier.focusProperties { down = primerBoton },
                )
            }
            if (ajustes.agendaLugar == "ABAJO") {
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                    LetreroAgenda(agenda, acento, activo, marca("agenda"))
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            ) {
                if (vistaPrevia) {
                    listOf("▦  Todas las apps", "⚙  Ajustes", "⎆  Entradas", "☼  TV").forEach { BotonFalso(it) }
                } else {
                    BotonTexto("▦  Todas las apps", onTodas, Modifier.focusRequester(primerBoton), acento = acento)
                    BotonTexto("⚙  Ajustes", onAjustes, acento = acento)
                    BotonTexto("⎆  Entradas", onEntradas, acento = acento)
                    BotonTexto("☼  TV", onTv, acento = acento)
                }
            }
            if (conLinea) LineaNoticias(noticias, activo, Modifier.padding(top = 10.dp).then(marca("noticias")))
        }
    }
}

@Composable
private fun BarraSuperior(
    tema: TemaMes, fuente: FontFamily, acento: Color, clima: Clima?, ciudad: String, ahora: LocalDateTime,
    ajustes: Ajustes,
    resaltar: String = "",
) {
    val letra = resaltar == "letra" || resaltar == "fuente"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.marcar(letra)) {
            if (ajustes.mostrarSaludo) {
                Text(tema.saludo.ifBlank { saludoHora(ahora) },
                    style = TextStyle(fontFamily = fuente, fontSize = 24.sp, color = acento, shadow = SOMBRA),
                    modifier = Modifier.marcar(resaltar == "saludo"))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.marcar(resaltar == "hora")) {
                Text(if (ajustes.hora24) horaVeinticuatro(ahora) else horaDoce(ahora), style = TextStyle(fontFamily = fuente, fontSize = 60.sp, color = Color.White, shadow = SOMBRA))
                Box(Modifier.padding(horizontal = 16.dp).width(2.dp).height(52.dp).background(acento.copy(alpha = 0.8f)))
                Column {
                    Text(ahora.format(FORMATO_DIA).replaceFirstChar { it.titlecase(ES_MX) },
                        style = TextStyle(fontFamily = fuente, fontSize = 22.sp, color = acento, shadow = SOMBRA))
                    Text(ahora.format(FORMATO_FECHA),
                        style = TextStyle(fontFamily = fuente, fontSize = 22.sp, color = Color.White, shadow = SOMBRA))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.marcar(resaltar == "clima" || letra)) {
            if (clima != null) {
                val grados = if (ajustes.fahrenheit) "${Math.round(clima.temperatura * 9 / 5.0 + 32)}°F" else "${clima.temperatura}°C"
                Text("${clima.emoji} $grados", style = TextStyle(fontSize = 32.sp, color = Color.White, shadow = SOMBRA))
                Text("${clima.tipo.texto} · $ciudad", style = TextStyle(fontSize = 15.sp, color = Color.White, shadow = SOMBRA))
                if (ajustes.detallesClima) {
                    Text("Viento ${clima.viento.toInt()} km/h · Nubes ${clima.nubosidad}%",
                        style = TextStyle(fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f), shadow = SOMBRA))
                }
            } else {
                Text("Clima · $ciudad", style = TextStyle(fontSize = 15.sp, color = Color.White.copy(alpha = 0.7f), shadow = SOMBRA))
            }
        }
    }
}

private fun saludoHora(t: LocalDateTime) = when (t.hour) {
    in 5..11 -> "¡Buenos días!"
    in 12..18 -> "¡Buenas tardes!"
    else -> "¡Buenas noches!"
}

/** Hora de 12 horas con AM/PM, por ejemplo "7:05 PM". */
fun horaDoce(t: LocalDateTime): String {
    val h = t.hour % 12
    return String.format(Locale.US, "%d:%02d %s", if (h == 0) 12 else h, t.minute, if (t.hour < 12) "AM" else "PM")
}

/** Hora de 24 horas, por ejemplo "19:05". */
fun horaVeinticuatro(t: LocalDateTime): String = String.format(Locale.US, "%d:%02d", t.hour, t.minute)

/** "Todas las apps": cuadrícula con el fondo del mes. */
@Composable
fun PantallaTodas(
    apps: List<AppEntrada>, tema: TemaMes, momento: MomentoDia, efectos: Efectos, columnas: Int,
    onAbrirApp: (AppEntrada) -> Unit, onVolver: () -> Unit,
) {
    val fuente = remember(tema.fuente) { familia(tema.fuente) }
    Box(Modifier.fillMaxSize()) {
        FondoTema(tema.fondo(momento), efectos)
        Box(Modifier.fillMaxSize().background(Color(0xB0000000)))
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Todas las apps", style = TextStyle(fontFamily = fuente, fontSize = 36.sp, color = Color(tema.acento), shadow = SOMBRA))
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver)
            }
            Spacer(Modifier.height(8.dp))
            CuadriculaApps(apps, columnas, onAbrirApp)
        }
    }
}

@Composable
private fun CuadriculaApps(apps: List<AppEntrada>, columnas: Int, onAbrirApp: (AppEntrada) -> Unit) {
    val primero = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) runCatching { primero.requestFocus() }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columnas),
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(apps, key = { _, a -> a.paquete }) { i, app ->
            TarjetaApp(app, { onAbrirApp(app) }, if (i == 0) Modifier.focusRequester(primero) else Modifier)
        }
    }
}

@Composable
private fun TarjetaApp(app: AppEntrada, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var enfocada by remember { mutableStateOf(false) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).onFocusChanged { enfocada = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
            colors = ClickableSurfaceDefaults.colors(containerColor = Color(0x33FFFFFF), focusedContainerColor = Color(0x55FFFFFF)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(3.dp, Color.White))),
        ) {
            when {
                app.banner != null -> Image(app.banner, app.nombre, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                app.icono != null -> Image(app.icono, app.nombre, Modifier.size(64.dp).align(Alignment.Center))
                else -> Text(app.nombre.take(1), color = Color.White, fontSize = 40.sp, modifier = Modifier.align(Alignment.Center))
            }
        }
        Text(
            app.nombre, color = if (enfocada) Color.White else Color.White.copy(alpha = 0.75f), fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Marco amarillo que señala en la miniatura qué parte cambia con la opción elegida. */
fun Modifier.marcar(si: Boolean): Modifier = if (!si) this else drawWithContent {
    drawContent()
    val r = CornerRadius(12.dp.toPx())
    drawRoundRect(Color(0x33FFD54F), cornerRadius = r)
    drawRoundRect(Color(0xFFFFD54F), cornerRadius = r, style = Stroke(5.dp.toPx()))
}

/** Botón que solo se ve (para la miniatura): no recibe el foco del control. */
@Composable
private fun BotonFalso(texto: String) {
    Text(
        texto, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(Color(0x55000000), RoundedCornerShape(50))
            .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 20.dp, vertical = 9.dp),
    )
}

/** Ajustes lo usa para saber sobre qué botón está el control (y marcarlo en la miniatura). */
val LocalAlEnfocar = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
fun BotonTexto(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, acento: Color = Color.White) {
    val alEnfocar = LocalAlEnfocar.current
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { if (it.isFocused) alEnfocar(texto) },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x55000000),
            contentColor = Color.White,
            focusedContainerColor = acento,
            focusedContentColor = Color.Black,
        ),
        border = ClickableSurfaceDefaults.border(border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)))),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Text(texto, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp))
    }
}
