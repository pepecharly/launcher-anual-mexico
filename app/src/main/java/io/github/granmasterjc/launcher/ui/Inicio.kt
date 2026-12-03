package io.github.granmasterjc.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Clima
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES_MX = Locale("es", "MX")
private val FORMATO_FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES_MX)

@Composable
fun PantallaInicio(
    apps: List<AppEntrada>,
    clima: Clima?,
    ciudad: String,
    ahora: LocalDateTime,
    onAbrirApp: (AppEntrada) -> Unit,
    onAjustes: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        FondoEstatico(MomentoDia.de(ahora))
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 27.dp)) {
            BarraSuperior(clima, ciudad, ahora, onAjustes)
            Spacer(Modifier.height(16.dp))
            CuadriculaApps(apps, onAbrirApp)
        }
    }
}

@Composable
private fun BarraSuperior(clima: Clima?, ciudad: String, ahora: LocalDateTime, onAjustes: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(horaDoce(ahora), color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Text(
                ahora.format(FORMATO_FECHA).replaceFirstChar { it.titlecase(ES_MX) },
                color = Color.White.copy(alpha = 0.85f), fontSize = 18.sp,
            )
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            if (clima != null) {
                Text("${clima.emoji} ${clima.temperatura}°C", color = Color.White, fontSize = 32.sp)
                Text("${clima.tipo.texto} · $ciudad", color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
            } else {
                Text("Clima · $ciudad", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
            }
        }
        Spacer(Modifier.width(24.dp))
        BotonTexto("⚙ Ajustes", onAjustes)
    }
}

/** Hora de 12 horas con AM/PM, por ejemplo "7:05 PM". */
private fun horaDoce(t: LocalDateTime): String {
    val h = t.hour % 12
    return String.format(Locale.US, "%d:%02d %s", if (h == 0) 12 else h, t.minute, if (t.hour < 12) "AM" else "PM")
}

@Composable
private fun CuadriculaApps(apps: List<AppEntrada>, onAbrirApp: (AppEntrada) -> Unit) {
    val primero = remember { FocusRequester() }
    // Al cargar las apps, el foco empieza en la primera (sin foco el control no hace nada).
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) runCatching { primero.requestFocus() }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(apps, key = { _, a -> a.paquete }) { i, app ->
            TarjetaApp(
                app = app,
                onClick = { onAbrirApp(app) },
                modifier = if (i == 0) Modifier.focusRequester(primero) else Modifier,
            )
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
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color(0x33FFFFFF),
                focusedContainerColor = Color(0x55FFFFFF),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(3.dp, Color.White)),
            ),
        ) {
            val img = app.imagen
            when {
                img != null && app.esBanner ->
                    Image(img, app.nombre, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                img != null ->
                    Image(img, app.nombre, Modifier.size(64.dp).align(Alignment.Center))
                else ->
                    Text(app.nombre.take(1), color = Color.White, fontSize = 40.sp, modifier = Modifier.align(Alignment.Center))
            }
        }
        Text(
            app.nombre,
            color = if (enfocada) Color.White else Color.White.copy(alpha = 0.75f),
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
fun BotonTexto(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x33FFFFFF),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Text(texto, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
    }
}

/** Momento del día: día 06:00–17:00, tarde 17:00–19:30, noche 19:30–06:00. */
enum class MomentoDia {
    DIA, TARDE, NOCHE;

    companion object {
        fun de(t: LocalDateTime): MomentoDia {
            val m = t.hour * 60 + t.minute
            return when {
                m in 360 until 1020 -> DIA
                m in 1020 until 1170 -> TARDE
                else -> NOCHE
            }
        }
    }
}

/** Fondo fijo de la Fase 1: cielo en degradado y cerros. Se dibuja con caché (no se repinta cada cuadro). */
@Composable
fun FondoEstatico(momento: MomentoDia) {
    val cielo = when (momento) {
        MomentoDia.DIA -> listOf(Color(0xFF1E6FB8), Color(0xFF7FC4EC))
        MomentoDia.TARDE -> listOf(Color(0xFF3B2667), Color(0xFFE9716B), Color(0xFFF6C177))
        MomentoDia.NOCHE -> listOf(Color(0xFF050B1F), Color(0xFF0B1D3A), Color(0xFF1B3A66))
    }
    val cerro = when (momento) {
        MomentoDia.DIA -> Color(0xFF2E7D32)
        MomentoDia.TARDE -> Color(0xFF4A2C4F)
        MomentoDia.NOCHE -> Color(0xFF0A1428)
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black).drawWithCache {
            val degradado = Brush.verticalGradient(cielo)
            val w = size.width
            val h = size.height
            val cerros = Path().apply {
                moveTo(0f, h * 0.82f)
                quadraticBezierTo(w * 0.2f, h * 0.70f, w * 0.42f, h * 0.84f)
                quadraticBezierTo(w * 0.65f, h * 0.72f, w, h * 0.80f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val astro = if (momento == MomentoDia.NOCHE) Color(0xFFF4F1DE) else Color(0xFFFFD54F)
            onDrawBehind {
                drawRect(degradado)
                drawCircle(astro.copy(alpha = 0.9f), radius = h * 0.06f, center = Offset(w * 0.84f, h * 0.30f))
                drawPath(cerros, cerro)
                drawRect(Color.Black.copy(alpha = 0.25f)) // oscurece un poco para leer el texto
            }
        }
    )
}
