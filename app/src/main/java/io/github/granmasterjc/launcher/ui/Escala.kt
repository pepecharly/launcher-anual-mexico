package io.github.granmasterjc.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density

/** Cambia solo el tamaño de las letras (Ajustes → Tamaño de letra). */
@Composable
fun EscalaLetra(factor: Float, contenido: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * factor), content = contenido)
}

/** Hace todo lo de adentro más chico o más grande (Ajustes → Tamaño de apps). */
@Composable
fun EscalaTodo(factor: Float, contenido: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * factor, d.fontScale), content = contenido)
}

/** Familia de letra de un recurso R.font. 0 = la sencilla del sistema. */
fun familia(id: Int): FontFamily = if (id == 0) FontFamily.Default else FontFamily(Font(id))
