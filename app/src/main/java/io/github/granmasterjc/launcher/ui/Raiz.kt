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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import io.github.granmasterjc.launcher.datos.Lugar
import io.github.granmasterjc.launcher.datos.ServicioClima
import io.github.granmasterjc.launcher.servicio.HomeRedirectService
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private const val TAG = "MiLauncher"

enum class Pantalla { INICIO, AJUSTES }

/** Elige qué pantalla se muestra. */
@Composable
fun RaizLauncher(
    pantalla: Pantalla,
    apps: List<AppEntrada>,
    clima: Clima?,
    ciudad: String,
    ahora: LocalDateTime,
    onAbrirApp: (AppEntrada) -> Unit,
    onCambiarPantalla: (Pantalla) -> Unit,
    onLugarElegido: (Lugar) -> Unit,
    ajustes: Ajustes,
) {
    when (pantalla) {
        Pantalla.INICIO -> PantallaInicio(
            apps = apps,
            clima = clima,
            ciudad = ciudad,
            ahora = ahora,
            onAbrirApp = onAbrirApp,
            onAjustes = { onCambiarPantalla(Pantalla.AJUSTES) },
        )
        Pantalla.AJUSTES -> PantallaAjustes(
            ciudad = ciudad,
            ajustes = ajustes,
            onLugarElegido = { onLugarElegido(it); onCambiarPantalla(Pantalla.INICIO) },
            onVolver = { onCambiarPantalla(Pantalla.INICIO) },
        )
    }
}

/** Ajustes: ubicación del clima y el botón Inicio de Fire TV. */
@Composable
private fun PantallaAjustes(
    ciudad: String,
    ajustes: Ajustes,
    onLugarElegido: (Lugar) -> Unit,
    onVolver: () -> Unit,
) {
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
        Column(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 36.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ajustes", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                BotonTexto("← Volver", onVolver, Modifier.focusRequester(primerFoco))
            }
            Spacer(Modifier.height(24.dp))

            // --- Ubicación del clima ---
            Text("Ubicación del clima: $ciudad", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.height(12.dp))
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
                        .border(
                            if (campoEnfocado) 3.dp else 1.dp,
                            Color.White.copy(alpha = if (campoEnfocado) 1f else 0.5f),
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { campo ->
                        if (texto.isEmpty()) {
                            Text("Escriba su ciudad o alcaldía", color = Color.White.copy(alpha = 0.5f), fontSize = 20.sp)
                        }
                        campo()
                    },
                )
                Spacer(Modifier.width(16.dp))
                BotonTexto(if (buscando) "Buscando…" else "Buscar", { buscar() })
            }
            if (mensaje.isNotEmpty()) {
                Text(mensaje, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
            }
            if (resultados.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(220.dp).padding(top = 12.dp),
                ) {
                    items(resultados) { lugar ->
                        BotonTexto("${lugar.nombre} · ${lugar.detalle}", { onLugarElegido(lugar) })
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // --- Botón Inicio (Fire TV) ---
            Text("Botón Inicio del control", color = Color.White, fontSize = 22.sp)
            Text(
                if (servicioActivo) "El servicio de accesibilidad está ACTIVADO."
                else "El servicio de accesibilidad está APAGADO. Sin él, Inicio abre la pantalla de Amazon.",
                color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BotonTexto(
                    if (redirigir) "Inicio abre este launcher: SÍ" else "Inicio abre este launcher: NO",
                    {
                        redirigir = !redirigir
                        ajustes.redirigirHome = redirigir
                    },
                )
                BotonTexto("Usar el inicio de Amazon 30 min", {
                    // Para entrar a HDMI, TV en vivo o ajustes de Amazon sin que este launcher se encime.
                    ajustes.pausaHasta = System.currentTimeMillis() + 30 * 60_000L
                    abrirInicioAmazon(context)
                })
                BotonTexto("Abrir ajustes de accesibilidad", { abrirAccesibilidad(context) })
            }
        }
    }
}

/** ¿Está activado nuestro servicio de accesibilidad? */
private fun servicioActivo(context: Context): Boolean {
    val activos = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    val nuestro = ComponentName(context, HomeRedirectService::class.java).flattenToString()
    return activos.split(':').any { it.equals(nuestro, ignoreCase = true) }
}

private fun abrirInicioAmazon(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .setPackage(HomeRedirectService.LAUNCHER_AMAZON)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.w(TAG, "No hay inicio de Amazon en este equipo", e)
    }
}

private fun abrirAccesibilidad(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.w(TAG, "Este equipo no tiene pantalla de accesibilidad", e)
    }
}
