package io.github.granmasterjc.launcher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.util.Log
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.granmasterjc.launcher.datos.Clima
import io.github.granmasterjc.launcher.datos.Efectos
import io.github.granmasterjc.launcher.datos.MomentoDia
import io.github.granmasterjc.launcher.datos.TemaMes
import io.github.granmasterjc.launcher.datos.TipoClima
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "MiLauncher"

// ------------------------------------------------------------------ reloj de animación

/**
 * Tiempo en segundos para las animaciones del paisaje. Solo avanza con [activo] = true
 * (la pantalla de inicio visible): en onPause todo se detiene.
 */
@Composable
fun rememberReloj(activo: Boolean, fps: Int): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(activo, fps) {
        if (!activo) return@LaunchedEffect
        val base = t.floatValue
        val inicio = withFrameNanos { it }
        val espera = (1000L / fps - 16L).coerceAtLeast(0L)
        while (true) {
            withFrameNanos { n -> t.floatValue = base + (n - inicio) / 1_000_000_000f }
            if (espera > 0) delay(espera)
        }
    }
    return t
}

fun fpsDe(e: Efectos) = when (e) {
    Efectos.RENDIMIENTO -> 20
    Efectos.EQUILIBRADO -> 30
    Efectos.COMPLETO -> 60
}

// ------------------------------------------------------------------ imagen de fondo

/** Lee una imagen de assets. Los fondos van en RGB_565 (la mitad de memoria). */
fun cargarImagen(context: Context, ruta: String, transparente: Boolean = false, reducir: Int = 1): ImageBitmap? = try {
    val op = BitmapFactory.Options().apply {
        inPreferredConfig = if (transparente) android.graphics.Bitmap.Config.ARGB_8888 else android.graphics.Bitmap.Config.RGB_565
        inSampleSize = reducir
    }
    context.assets.open(ruta).use { BitmapFactory.decodeStream(it, null, op) }?.asImageBitmap()
} catch (e: Exception) {
    Log.w(TAG, "No se pudo leer la imagen $ruta", e)
    null
}

/** Fondo del mes con cambio suave (1.5 s) al pasar de día a tarde o noche, o de mes. */
@Composable
fun FondoTema(ruta: String, efectos: Efectos) {
    val context = LocalContext.current
    var imagen by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(ruta, efectos) {
        val reducir = if (efectos == Efectos.RENDIMIENTO) 2 else 1
        imagen = withContext(Dispatchers.IO) { cargarImagen(context, ruta, reducir = reducir) }
    }
    Crossfade(targetState = imagen, animationSpec = tween(1500), label = "fondo") { img ->
        if (img != null) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF0B1D3A)))
        }
    }
}

// ------------------------------------------------------------------ capa de clima y partículas

/** Nubes suaves pintadas una sola vez (luego solo se mueven). */
private fun crearNubes(): List<ImageBitmap> = (0 until 3).map { k ->
    val w = 360
    val h = 150
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val rnd = Random(k * 31 + 7)
    val pincel = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(9f, BlurMaskFilter.Blur.NORMAL)
    }
    repeat(26) {
        val cx = rnd.nextFloat() * (w - 120) + 60
        val dist = abs(cx - w / 2f) / (w / 2f)
        val r = (30 + rnd.nextFloat() * 34) * (1.1f - dist * 0.5f)
        val cy = h * 0.66f - rnd.nextFloat() * (h * 0.36f) * (1f - dist * 0.6f)
        // abajo un poco gris, arriba blanco: parece iluminada desde arriba
        val gris = (225 + (cy / h) * -30 + 30).toInt().coerceIn(200, 255)
        pincel.color = android.graphics.Color.rgb(gris, gris, (gris + 6).coerceAtMost(255))
        c.drawCircle(cx, cy, r, pincel)
    }
    // base plana
    val borrar = android.graphics.Paint().apply {
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
    }
    c.drawRect(0f, h * 0.80f, w.toFloat(), h.toFloat(), borrar)
    bmp.asImageBitmap()
}

private class Elemento(val x: Float, val y: Float, val v: Float, val tam: Float, val fase: Float, val extra: Int)

private fun elementos(n: Int, semilla: Int) = Random(semilla).let { r ->
    List(n) { Elemento(r.nextFloat(), r.nextFloat(), 0.7f + r.nextFloat() * 0.6f, r.nextFloat(), r.nextFloat() * 6.28f, r.nextInt(1000)) }
}

private fun corazonUnitario() = Path().apply {
    // corazón de 1×1 centrado en (0,0)
    moveTo(0f, 0.35f)
    cubicTo(-0.55f, -0.05f, -0.35f, -0.6f, 0f, -0.25f)
    cubicTo(0.35f, -0.6f, 0.55f, -0.05f, 0f, 0.35f)
    close()
}

/**
 * Todo lo que se mueve encima de la imagen del mes: sol o luna, estrellas, nubes según la nubosidad
 * y el viento real, lluvia, rayos, nieve, neblina y las partículas del tema.
 */
@Composable
fun CapaClima(clima: Clima?, momento: MomentoDia, tema: TemaMes, efectos: Efectos, tiempo: State<Float>) {
    val nubes = remember { crearNubes() }
    val gotas = remember(efectos) {
        elementos(when (efectos) { Efectos.RENDIMIENTO -> 80; Efectos.EQUILIBRADO -> 140; Efectos.COMPLETO -> 230 }, 11)
    }
    val estrellas = remember { elementos(90, 21) }
    val particulas = remember(efectos) {
        elementos(when (efectos) { Efectos.RENDIMIENTO -> 12; Efectos.EQUILIBRADO -> 24; Efectos.COMPLETO -> 40 }, 31)
    }
    val formaNubes = remember { elementos(12, 41) }
    val corazon = remember { corazonUnitario() }
    val rayos = remember { HashMap<Int, Path>() }

    Canvas(Modifier.fillMaxSize().graphicsLayer()) {
        val t = tiempo.value
        val tipo = clima?.tipo ?: TipoClima.DESPEJADO
        val nubosidad = clima?.nubosidad ?: 20
        val viento = clima?.viento ?: 8f
        val lluvioso = tipo == TipoClima.LLUVIA || tipo == TipoClima.TORMENTA
        val k = size.height / 1080f // 1 en una TV de 1080p

        if (lluvioso || tipo == TipoClima.NIEBLA) {
            drawRect(Brush.verticalGradient(0f to Color(0xB0303844), 0.7f to Color(0x40303844), 1f to Color(0x30303844)))
        }
        if (momento == MomentoDia.NOCHE && nubosidad < 85 && !lluvioso) dibujarEstrellas(estrellas, t)
        if (!lluvioso) dibujarAstro(tema, momento, tipo, t, k)

        // Nubes: más nubes con más nubosidad, más rápidas con más viento. Pasan por encima del sol.
        var n = when (tipo) {
            TipoClima.DESPEJADO -> (nubosidad / 25).coerceIn(0, 3)
            TipoClima.NUBLADO, TipoClima.NIEBLA -> 4 + nubosidad / 25
            TipoClima.LLUVIA, TipoClima.TORMENTA -> 12
            TipoClima.NIEVE -> 8
        }
        if (efectos == Efectos.RENDIMIENTO) n = n.coerceAtMost(6)
        val tinte = when {
            lluvioso -> if (momento == MomentoDia.NOCHE) Color(0xFF2A303C) else Color(0xFF79808C)
            momento == MomentoDia.TARDE -> Color(0xFFFFD2C2)
            momento == MomentoDia.NOCHE -> Color(0xFF4A5675)
            else -> Color.White
        }
        val filtro = ColorFilter.tint(tinte, BlendMode.Modulate)
        for (i in 0 until n) {
            val f = formaNubes[i]
            val prof = 0.6f + f.tam * 0.6f // las lejanas, más chicas y lentas
            val ancho = size.width * (if (lluvioso) 0.42f else 0.26f) * prof
            val alto = ancho * 150f / 360f
            val vel = (8f + viento * 1.8f) * prof * k
            val recorrido = size.width + ancho
            val x = ((f.x * recorrido + t * vel) % recorrido) - ancho
            val y = size.height * (if (lluvioso) 0.0f + f.y * 0.32f else 0.04f + f.y * 0.30f)
            drawImage(
                nubes[f.extra % nubes.size], IntOffset.Zero, IntSize(360, 150),
                IntOffset(x.toInt(), y.toInt()), IntSize(ancho.toInt(), alto.toInt()),
                alpha = if (lluvioso) 0.95f else 0.9f, colorFilter = filtro,
            )
        }
        if (tipo == TipoClima.NIEBLA) dibujarNiebla(t)
        if (lluvioso) dibujarLluvia(gotas, t, viento, k, if (tipo == TipoClima.TORMENTA) 1f else 0.7f)
        if (tipo == TipoClima.TORMENTA) dibujarRayo(t, rayos)
        if (tipo == TipoClima.NIEVE) dibujarNieve(gotas, t, viento, k, 1f)

        tema.particulas?.let { p ->
            dibujarParticulas(p.tipo, Color(p.color), particulas, t, k, momento, lluvioso, corazon)
        }

        // Oscurecer arriba y abajo para que el texto siempre se lea.
        drawRect(Brush.verticalGradient(0f to Color(0x99000000), 0.28f to Color.Transparent, 0.72f to Color.Transparent, 1f to Color(0xAA000000)))
    }
}

private fun DrawScope.dibujarEstrellas(estrellas: List<Elemento>, t: Float) {
    for (e in estrellas) {
        val brillo = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * (0.8f + e.v) + e.fase))
        drawCircle(Color(0xFFFFFDF0).copy(alpha = brillo), radius = 1.2f + e.tam * 1.8f,
            center = Offset(e.x * size.width, e.y * size.height * 0.48f))
    }
}

private fun DrawScope.dibujarAstro(tema: TemaMes, momento: MomentoDia, tipo: TipoClima, t: Float, k: Float) {
    val tenue = if (tipo == TipoClima.NUBLADO || tipo == TipoClima.NIEBLA) 0.55f else 1f
    val pulso = 0.5f + 0.5f * sin(t * 1.3f)
    when (momento) {
        MomentoDia.NOCHE -> {
            val c = Offset(tema.solX * size.width, tema.solY * size.height)
            val r = 46f * k
            drawCircle(Brush.radialGradient(listOf(Color(0x66C8D8FF), Color.Transparent), c, r * 4f), r * 4f, c, alpha = tenue)
            drawCircle(Color(0xFFF4F1DE), r, c, alpha = tenue)
            drawCircle(Color(0x22000000), r * 0.22f, c + Offset(-r * 0.3f, -r * 0.2f))
            drawCircle(Color(0x1A000000), r * 0.15f, c + Offset(r * 0.35f, r * 0.25f))
            drawCircle(Color(0x16000000), r * 0.1f, c + Offset(-r * 0.05f, r * 0.45f))
        }
        else -> {
            val tarde = momento == MomentoDia.TARDE
            val c = Offset(tema.solX * size.width, (tema.solY + if (tarde) 0.15f else 0f) * size.height)
            val r = (if (tarde) 78f else 56f) * k
            val nucleo = if (tarde) Color(0xFFFFB04A) else Color(0xFFFFF0A0)
            val halo = if (tarde) Color(0xFFFF8A3D) else Color(0xFFFFF6C8)
            // resplandor que "respira"
            drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = 0.55f), Color.Transparent), c, r * (3.6f + pulso * 0.6f)),
                r * (3.6f + pulso * 0.6f), c, alpha = tenue)
            if (!tarde) { // rayos que giran despacio
                rotate(t * 6f, c) {
                    for (i in 0 until 12) {
                        val a = i * PI.toFloat() / 6f
                        val largo = r * (1.9f + 0.25f * sin(t * 2f + i))
                        drawLine(Color(0x66FFF3B0), c + Offset(cos(a), sin(a)) * (r * 1.25f), c + Offset(cos(a), sin(a)) * largo,
                            strokeWidth = 5f * k, cap = StrokeCap.Round, alpha = tenue)
                    }
                }
            }
            drawCircle(nucleo, r, c, alpha = tenue)
        }
    }
}

private fun DrawScope.dibujarLluvia(gotas: List<Elemento>, t: Float, viento: Float, k: Float, intensidad: Float) {
    val largo = 30f * k
    val inclinacion = (viento / 40f).coerceIn(0.05f, 0.9f) // proporción horizontal por unidad vertical
    val color = Color(0xAAD2DCEC)
    val cuantas = (gotas.size * intensidad).toInt()
    for (i in 0 until cuantas) {
        val g = gotas[i]
        val y = ((g.y + t * g.v * 1.3f) % 1f) * (size.height * 1.1f) - size.height * 0.05f
        val x = ((g.x * size.width + y * inclinacion) % size.width)
        drawLine(color, Offset(x, y), Offset(x - largo * inclinacion, y - largo), strokeWidth = 2f * k)
    }
}

private fun DrawScope.dibujarNieve(copos: List<Elemento>, t: Float, viento: Float, k: Float, intensidad: Float) {
    val cuantos = (copos.size * intensidad * 0.6f).toInt()
    for (i in 0 until cuantos) {
        val c = copos[i]
        val y = ((c.y + t * c.v * 0.07f) % 1f) * size.height
        val x = ((c.x * size.width + sin(t * 0.9f + c.fase) * 22f * k + t * viento * 0.6f * k) % size.width + size.width) % size.width
        drawCircle(Color.White.copy(alpha = 0.85f), (2f + c.tam * 3.5f) * k, Offset(x, y))
    }
}

private fun DrawScope.dibujarNiebla(t: Float) {
    for (i in 0 until 3) {
        val ancho = size.width * 0.9f
        val x = ((t * (12f + i * 6f) + i * 600f) % (size.width + ancho)) - ancho / 2
        val y = size.height * (0.52f + i * 0.14f)
        drawOval(Brush.radialGradient(listOf(Color(0x55FFFFFF), Color.Transparent), Offset(x, y), ancho / 2),
            Offset(x - ancho / 2, y - size.height * 0.12f), Size(ancho, size.height * 0.24f))
    }
}

/** Un rayo cada ~6.5 s, en un lugar distinto cada vez: destello de pantalla y relámpago quebrado. */
private fun DrawScope.dibujarRayo(t: Float, cache: HashMap<Int, Path>) {
    val periodo = 6.5f
    val ciclo = floor(t / periodo).toInt()
    val r = Random(ciclo)
    val inicio = r.nextFloat() * 3f
    val lt = t - ciclo * periodo - inicio
    if (lt < 0f || lt > 0.45f) return
    val destello = if (lt < 0.07f || (lt > 0.13f && lt < 0.19f)) 0.5f else 0.12f
    drawRect(Color.White.copy(alpha = destello * (1f - lt / 0.45f)))
    if (lt < 0.22f) {
        val path = cache.getOrPut(ciclo) {
            if (cache.size > 4) cache.clear()
            Path().apply {
                var x = size.width * (0.2f + r.nextFloat() * 0.6f)
                var y = 0f
                moveTo(x, y)
                repeat(9) {
                    x += (r.nextFloat() - 0.5f) * size.width * 0.06f
                    y += size.height * 0.06f
                    lineTo(x, y)
                }
            }
        }
        drawPath(path, Color(0x55AFC8FF), style = Stroke(width = 14f, cap = StrokeCap.Round))
        drawPath(path, Color.White, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.dibujarParticulas(
    tipo: String, color: Color, ps: List<Elemento>, t: Float, k: Float,
    momento: MomentoDia, lluvioso: Boolean, corazon: Path,
) {
    val w = size.width
    val h = size.height
    when (tipo) {
        "nieve" -> dibujarNieve(ps, t, 6f, k, 1.6f)
        "destellos" -> for (p in ps) {
            val b = (sin(t * (1.2f + p.v) + p.fase)).coerceAtLeast(0f)
            if (b < 0.05f) continue
            val c = Offset(p.x * w, p.y * h * 0.55f)
            val r = (6f + p.tam * 10f) * k * b
            drawLine(color, c - Offset(r, 0f), c + Offset(r, 0f), 2f * k, alpha = b)
            drawLine(color, c - Offset(0f, r), c + Offset(0f, r), 2f * k, alpha = b)
            drawCircle(color, 2.5f * k, c, alpha = b)
        }
        "corazones", "burbujas" -> for (p in ps) {
            val y = h * (1.05f - ((p.y + t * p.v * 0.045f) % 1f) * 1.1f)
            val x = p.x * w + sin(t * 0.7f + p.fase) * 30f * k
            val tam = (16f + p.tam * 22f) * k
            if (tipo == "corazones") {
                withTransform({ translate(x, y); scale(tam, tam, Offset.Zero) }) {
                    drawPath(corazon, color, alpha = 0.75f)
                }
            } else {
                drawCircle(color, tam * 0.6f, Offset(x, y), alpha = 0.55f, style = Stroke(2f * k))
                drawCircle(Color.White, tam * 0.12f, Offset(x - tam * 0.2f, y - tam * 0.2f), alpha = 0.7f)
            }
        }
        "petalos", "hojas" -> for (p in ps) {
            val y = ((p.y + t * p.v * 0.05f) % 1f) * h * 1.1f - h * 0.05f
            val x = ((p.x * w + sin(t * 0.8f + p.fase) * 50f * k + t * 14f * k) % w + w) % w
            val tam = (10f + p.tam * 12f) * k
            val c = if (tipo == "hojas" && p.extra % 3 == 0) Color(0xFF8D4A1E) else color
            rotate(t * 70f * (if (p.extra % 2 == 0) 1 else -1) + p.fase * 57f, Offset(x, y)) {
                drawOval(c, Offset(x - tam, y - tam * 0.45f), Size(tam * 2f, tam * 0.9f), alpha = 0.85f)
            }
        }
        "fuegos" -> if (momento != MomentoDia.DIA && !lluvioso) {
            val colores = listOf(Color(0xFF00A651), Color.White, Color(0xFFE53935), Color(0xFFFFD54F))
            for (j in 0 until 3) {
                val periodo = 3.4f
                val tt = t + j * 1.13f
                val ciclo = floor(tt / periodo).toInt() * 3 + j
                val prog = (tt % periodo) / 1.6f
                if (prog > 1f) continue
                val r = Random(ciclo)
                val c = Offset(w * (0.25f + r.nextFloat() * 0.5f), h * (0.12f + r.nextFloat() * 0.22f))
                val col = colores[r.nextInt(colores.size)]
                val radio = 150f * k * (1f - (1f - prog) * (1f - prog))
                for (i in 0 until 26) {
                    val a = i * 2f * PI.toFloat() / 26f
                    drawCircle(col, 3.5f * k, c + Offset(cos(a), sin(a) + prog * 0.3f) * radio, alpha = 1f - prog)
                }
            }
        }
    }
}
