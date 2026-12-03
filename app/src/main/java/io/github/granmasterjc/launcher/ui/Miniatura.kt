package io.github.granmasterjc.launcher.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pantalla chica: dibuja [contenido] al tamaño real de la TV y la reduce para que quepa en [ancho].
 * Así la vista previa de Ajustes es idéntica a la pantalla de inicio.
 */
@Composable
fun Miniatura(ancho: Dp, contenido: @Composable () -> Unit) {
    val conf = LocalConfiguration.current
    val anchoReal = conf.screenWidthDp.dp
    val altoReal = conf.screenHeightDp.dp
    val escala = ancho / anchoReal
    Box(
        Modifier
            .size(ancho, altoReal * escala)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
    ) {
        Box(
            Modifier.layout { medible, limites ->
                val p = medible.measure(Constraints.fixed(anchoReal.roundToPx(), altoReal.roundToPx()))
                layout(limites.maxWidth, limites.maxHeight) {
                    p.placeWithLayer(0, 0) {
                        scaleX = escala
                        scaleY = escala
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            },
        ) { contenido() }
    }
}
