package io.github.granmasterjc.launcher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.DatosNoticias
import kotlinx.coroutines.delay

/** Va mostrando los textos uno por uno. Se detiene si la pantalla no está activa. */
@Composable
private fun rememberRotacion(n: Int, activo: Boolean, cadaMs: Long): Int {
    var i by remember(n) { mutableIntStateOf(0) }
    LaunchedEffect(n, activo) {
        if (!activo || n < 2) return@LaunchedEffect
        while (true) { delay(cadaMs); i = (i + 1) % n }
    }
    return if (n == 0) 0 else i % n
}

/** Agenda del día: "Hoy: cumpleaños de Juan", "Pagar la luz: el 5 de diciembre (en 2 días)"… */
@Composable
fun LetreroAgenda(mensajes: List<String>, acento: Color, activo: Boolean, modifier: Modifier = Modifier) {
    if (mensajes.isEmpty()) return
    val i = rememberRotacion(mensajes.size, activo, 7_000L)
    Row(
        modifier
            .background(Color(0x59000000), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(16.dp).background(acento, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Crossfade(mensajes[i], animationSpec = tween(600), label = "agenda") { texto ->
            Text(texto, style = TextStyle(fontSize = 15.sp, color = Color.White, shadow = SOMBRA),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (mensajes.size > 1) {
            Text("  ${i + 1}/${mensajes.size}", style = TextStyle(fontSize = 11.sp, color = Color.White.copy(alpha = 0.55f)))
        }
    }
}

/** Línea discreta de abajo: indicadores fijos (dólar, euro, IPC) y titulares que cambian cada 9 s. */
@Composable
fun LineaNoticias(datos: DatosNoticias, activo: Boolean, modifier: Modifier = Modifier) {
    if (datos.indicadores.isEmpty() && datos.titulares.isEmpty()) return
    val i = rememberRotacion(datos.titulares.size, activo, 9_000L)
    val estilo = TextStyle(fontSize = 12.sp, color = Color.White.copy(alpha = 0.62f), shadow = SOMBRA)
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x55000000), Color(0x55000000), Color.Transparent)))
            .padding(horizontal = 24.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (datos.indicadores.isNotEmpty()) {
            Text(datos.indicadores.joinToString("   ·   "), style = estilo.copy(color = Color.White.copy(alpha = 0.8f)), maxLines = 1)
            if (datos.titulares.isNotEmpty()) Text("     |     ", style = estilo)
        }
        if (datos.titulares.isNotEmpty()) {
            Crossfade(datos.titulares[i], animationSpec = tween(700), label = "noticias", modifier = Modifier.weight(1f)) { t ->
                Text(t, style = estilo, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
