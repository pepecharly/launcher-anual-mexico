package io.github.granmasterjc.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import io.github.granmasterjc.launcher.datos.AppEntrada
import io.github.granmasterjc.launcher.datos.Efectos
import io.github.granmasterjc.launcher.datos.TemaMes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

private val ANCHO = 150.dp   // tamaño del adorno enfocado (las imágenes miden 360×420)
private val ALTO = 175.dp
private val Y_CUERDA = 14.dp // altura de la cuerda en las orillas
private val COMBA = 28.dp    // cuánto baja la cuerda en el centro

/** Desplazamiento horizontal (dp) según la distancia al centro: 0, 1, 2, 3 y 4 lugares. */
private val POSICIONES = floatArrayOf(0f, 178f, 318f, 430f, 520f)
private val ESCALAS = floatArrayOf(1f, 0.8f, 0.66f, 0.55f, 0.47f)

private fun interpolar(tabla: FloatArray, d: Float): Float {
    val a = abs(d).coerceAtMost(tabla.size - 1f - 0.001f)
    val i = a.toInt()
    val f = a - i
    return tabla[i] + (tabla[i + 1] - tabla[i]) * f
}

/**
 * Carrusel de apps al estilo del PS3: izquierda/derecha lo desliza, OK abre la app.
 * Cada app va dentro del adorno del mes (esfera, regalo, corazón…).
 */
@Composable
fun Carrusel(
    apps: List<AppEntrada>,
    indice: Int,
    onIndice: (Int) -> Unit,
    tema: TemaMes,
    decos: List<ImageBitmap>,
    tiempo: State<Float>,
    efectos: Efectos,
    focusRequester: FocusRequester,
    onAbrir: (AppEntrada) -> Unit,
    modifier: Modifier = Modifier,
) {
    val alcance = rememberCoroutineScope()
    val pos = remember { Animatable(indice.toFloat()) }
    val abrir = remember { Animatable(0f) }
    var abriendo by remember { mutableIntStateOf(-1) }
    var enfocado by remember { mutableStateOf(false) }
    val cambio = remember { floatArrayOf(-100f, 1f) } // [momento del último cambio, dirección]
    val colgar = tema.decoracion.movimiento == "colgar"
    val densidad = LocalDensity.current

    LaunchedEffect(indice) { pos.animateTo(indice.toFloat(), tween(320, easing = FastOutSlowInEasing)) }

    fun mover(nuevo: Int) {
        if (nuevo !in apps.indices || nuevo == indice) return
        cambio[0] = tiempo.value
        cambio[1] = sign((nuevo - indice).toFloat())
        onIndice(nuevo)
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(ALTO + Y_CUERDA + COMBA + 40.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { enfocado = it.isFocused }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown || abriendo >= 0) return@onKeyEvent false
                when (e.key) {
                    Key.DirectionLeft -> { mover(indice - 1); true }
                    Key.DirectionRight -> { mover(indice + 1); true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        val app = apps.getOrNull(indice) ?: return@onKeyEvent true
                        alcance.launch {
                            abriendo = indice
                            abrir.snapTo(0f)
                            abrir.animateTo(1f, tween(450, easing = LinearEasing))
                            onAbrir(app)
                            delay(400)
                            abrir.snapTo(0f)
                            abriendo = -1
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
    ) {
        val anchoPx = with(densidad) { maxWidth.toPx() }
        val yCuerda = with(densidad) { Y_CUERDA.toPx() }
        val comba = with(densidad) { COMBA.toPx() }
        // Altura de la cuerda en una x (parábola que baja al centro).
        fun alturaCuerda(x: Float): Float {
            val u = ((x - anchoPx / 2f) / (anchoPx / 2f)).coerceIn(-1f, 1f)
            return yCuerda + comba * (1f - u * u)
        }

        if (colgar && tema.decoracion.cuerda != null) Cuerda(tema.decoracion.cuerda, ::alturaCuerda)

        if (apps.isEmpty()) {
            Text("Cargando apps…", color = Color.White, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
            return@BoxWithConstraints
        }

        val desde = (indice - 5).coerceAtLeast(0)
        val hasta = (indice + 5).coerceAtMost(apps.size - 1)
        // Primero las de las orillas, al final la del centro (queda encima).
        val orden = (desde..hasta).sortedByDescending { abs(it - indice) }
        for (i in orden) {
            val app = apps[i]
            val deco = if (decos.isEmpty()) null else decos[abs(app.paquete.hashCode()) % decos.size]
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(ANCHO, ALTO)
                    .graphicsLayer {
                        val t = tiempo.value
                        val d = i - pos.value
                        val ad = abs(d)
                        val x = sign(d) * interpolar(POSICIONES, d) * density
                        var escala = interpolar(ESCALAS, d) * (if (ad < 0.5f && enfocado) 1.06f else 1f)
                        var ty: Float
                        var rot = 0f
                        if (colgar) {
                            ty = alturaCuerda(anchoPx / 2f + x) - 6f * density
                            // Se mecen: fuerte al moverse el carrusel y luego se calman.
                            val dt = t - cambio[0]
                            rot = -cambio[1] * 11f * exp(-dt * 1.5f) * sin(dt * 6f + i * 0.6f) +
                                1.8f * sin(t * 1.1f + i * 0.9f)
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        } else {
                            ty = 34f * density + 7f * density * sin(t * 1.4f + i * 1.3f)
                            transformOrigin = TransformOrigin.Center
                        }
                        if (efectos != Efectos.RENDIMIENTO) {
                            rotationY = -d.coerceIn(-1.5f, 1.5f) * 16f
                            cameraDistance = 14f * density
                        }
                        var a = (1f - ad * 0.16f).coerceIn(0.35f, 1f)
                        if (i == abriendo) {
                            val p = abrir.value
                            when (tema.abrir) {
                                "girar" -> { rotationY = 360f * p; escala *= 1f + 0.35f * p }
                                "rebote" -> ty -= abs(sin(p * PI.toFloat() * 2f)) * 46f * density * (1f - p * 0.4f)
                                "latido" -> escala *= 1f + 0.24f * abs(sin(p * PI.toFloat() * 3f))
                                "subir" -> { ty -= p * p * 520f * density; a *= 1f - p * 0.5f }
                                "temblar" -> rot += sin(p * 70f) * 13f * (1f - p)
                                else -> { escala *= 1f + 0.7f * p; a *= 1f - p * 0.8f }
                            }
                        }
                        translationX = x
                        translationY = ty
                        rotationZ = rot
                        scaleX = escala
                        scaleY = escala
                        alpha = a
                    }
                    .drawBehind {
                        if (i == indice && enfocado) { // brillo del color del mes detrás del enfocado
                            drawCircle(
                                Brush.radialGradient(listOf(Color(tema.acento).copy(alpha = 0.7f), Color.Transparent),
                                    center, size.width * 0.75f),
                                size.width * 0.75f, center,
                            )
                        }
                    },
            ) {
                Adorno(app, deco, tema)
            }
        }
    }
}

/**
 * Carrusel quieto para la vista previa de Ajustes: misma posición y tamaño que el real,
 * sin animación y sin tomar el foco del control.
 */
@Composable
fun CarruselEstatico(apps: List<AppEntrada>, tema: TemaMes, decos: List<ImageBitmap>, modifier: Modifier = Modifier) {
    val colgar = tema.decoracion.movimiento == "colgar"
    val densidad = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().height(ALTO + Y_CUERDA + COMBA + 40.dp)) {
        val anchoPx = with(densidad) { maxWidth.toPx() }
        val yCuerda = with(densidad) { Y_CUERDA.toPx() }
        val comba = with(densidad) { COMBA.toPx() }
        fun alturaCuerda(x: Float): Float {
            val u = ((x - anchoPx / 2f) / (anchoPx / 2f)).coerceIn(-1f, 1f)
            return yCuerda + comba * (1f - u * u)
        }
        if (colgar && tema.decoracion.cuerda != null) Cuerda(tema.decoracion.cuerda, ::alturaCuerda)
        val lista = apps.take(5)
        for (i in lista.indices.reversed()) {
            val app = lista[i]
            val deco = if (decos.isEmpty()) null else decos[abs(app.paquete.hashCode()) % decos.size]
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(ANCHO, ALTO)
                    .graphicsLayer {
                        val d = i.toFloat()
                        val x = interpolar(POSICIONES, d) * density
                        val escala = interpolar(ESCALAS, d)
                        if (colgar) {
                            translationY = alturaCuerda(anchoPx / 2f + x) - 6f * density
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        } else {
                            translationY = 34f * density
                        }
                        translationX = x
                        scaleX = escala
                        scaleY = escala
                        alpha = (1f - d * 0.16f).coerceIn(0.35f, 1f)
                    },
            ) { Adorno(app, deco, tema) }
        }
    }
}

@Composable
private fun Adorno(app: AppEntrada, deco: ImageBitmap?, tema: TemaMes) {
    Box(Modifier.fillMaxSize()) {
        if (deco != null) Image(deco, null, Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Color(tema.acento)))
        val v = tema.decoracion.ventana
        if (v.circulo) {
            val d = ANCHO * (2 * v.r)
            Box(
                Modifier
                    .offset(ANCHO * (v.x - v.r), ALTO * v.y - ANCHO * v.r)
                    .size(d)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                val img = app.icono ?: app.banner
                if (img != null) Image(img, app.nombre, Modifier.fillMaxSize().padding(d * 0.14f), contentScale = ContentScale.Fit)
                else Inicial(app)
            }
        } else {
            Box(
                Modifier
                    .offset(ANCHO * v.x, ALTO * v.y)
                    .size(ANCHO * v.w, ALTO * v.h)
                    .clip(RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    app.banner != null -> Image(app.banner, app.nombre, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    app.icono != null -> Image(app.icono, app.nombre, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
                    else -> Inicial(app)
                }
            }
        }
    }
}

@Composable
private fun Inicial(app: AppEntrada) {
    Text(app.nombre.take(1).uppercase(), color = Color(0xFF333333), fontSize = 34.sp)
}

/** La cuerda de la que cuelgan los adornos: escarcha navideña o cordel. Se dibuja una sola vez. */
@Composable
private fun Cuerda(tipo: String, altura: (Float) -> Float) {
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val linea = Path().apply {
                moveTo(0f, altura(0f))
                var x = 0f
                while (x <= size.width) { lineTo(x, altura(x)); x += 12f }
            }
            val pelitos = if (tipo == "escarcha") {
                val r = Random(3)
                List(420) {
                    val x = r.nextFloat() * size.width
                    val a = r.nextFloat() * 6.28f
                    val l = (5f + r.nextFloat() * 9f) * density
                    Triple(Offset(x, altura(x)), Offset(kotlin.math.cos(a) * l, kotlin.math.sin(a) * l), r.nextInt(4))
                }
            } else emptyList()
            val colores = listOf(Color(0xFFDDE7F2), Color(0xFFB8C7D9), Color(0xFF7FC8A0), Color(0xFFFFFFFF))
            onDrawBehind {
                if (tipo == "escarcha") {
                    drawPath(linea, Color(0xFF9FB3C8), style = Stroke(5f * density))
                    for ((p, d, c) in pelitos) {
                        drawLine(colores[c], p, p + d, strokeWidth = 1.6f * density, cap = StrokeCap.Round)
                    }
                } else {
                    drawPath(linea, Color(0xFFEDE3D2), style = Stroke(2.5f * density))
                }
            }
        }
    )
}
