package io.github.granmasterjc.launcher.datos

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.Settings
import android.util.Log
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Una conexión de la TV que se muestra en Entradas (red, audio, USB). */
data class Conexion(val nombre: String, val activa: Boolean, val detalle: String)

/**
 * Lo que la TV deja saber sin permisos especiales: red, audio, USB y volumen.
 * El brillo y el modo de imagen los maneja Amazon/el fabricante: una app no puede cambiarlos,
 * así que solo se abren sus pantallas de ajustes.
 */
object Equipo {
    private const val TAG = "MiLauncher"

    // ---------- Red ----------

    @Suppress("DEPRECATION")
    fun redes(context: Context): List<Conexion> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = runCatching { cm.allNetworks.mapNotNull { cm.getNetworkCapabilities(it) } }.getOrDefault(emptyList())
        val conWifi = caps.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }
        val conCable = caps.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) }

        val wifi = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val info = wm.connectionInfo
            if (conWifi == null || info == null || info.networkId == -1) {
                Conexion("Wi-Fi", false, if (wm.isWifiEnabled) "Encendido, sin conectar" else "Apagado")
            } else {
                val ssid = info.ssid.orEmpty().trim('"')
                val nombre = if (ssid.isBlank() || ssid == "<unknown ssid>") "(nombre oculto: ver abajo)" else ssid
                val banda = if (info.frequency >= 4900) "5 GHz" else "2.4 GHz"
                Conexion("Wi-Fi", true, "$nombre · $banda · enlace ${info.linkSpeed} Mbps · señal ${senal(info.rssi)}")
            }
        }.getOrElse { Conexion("Wi-Fi", conWifi != null, "Sin datos") }

        val cable = if (conCable != null) {
            val mbps = conCable.linkDownstreamBandwidthKbps / 1000
            Conexion("Cable de red (UTP)", true, if (mbps > 0) "Conectado · enlace ≈ $mbps Mbps" else "Conectado")
        } else Conexion("Cable de red (UTP)", false, "Sin cable conectado")
        return listOf(wifi, cable)
    }

    /** true si el nombre de la Wi-Fi sale oculto porque falta el permiso de ubicación (Android 9). */
    fun faltaPermisoRed(context: Context) =
        context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED

    private fun senal(rssi: Int) = when {
        rssi >= -55 -> "excelente"
        rssi >= -67 -> "buena"
        rssi >= -75 -> "regular"
        else -> "débil"
    } + " ($rssi dBm)"

    /**
     * Velocidad real de internet: descarga hasta 25 MB (máximo 10 s) de Cloudflare y mide.
     * Solo corre cuando el usuario aprieta el botón. Devuelve Mbps.
     */
    fun medirVelocidad(): Double {
        val con = URL("https://speed.cloudflare.com/__down?bytes=25000000").openConnection() as HttpURLConnection
        con.connectTimeout = 8_000
        con.readTimeout = 8_000
        con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 9) LauncherAnual")
        try {
            var total = 0L
            val inicio = System.nanoTime()
            con.inputStream.use { entrada ->
                val trozo = ByteArray(64 * 1024)
                while (System.nanoTime() - inicio < 10_000_000_000L) {
                    val n = entrada.read(trozo)
                    if (n < 0) break
                    total += n
                }
            }
            val segundos = (System.nanoTime() - inicio) / 1e9
            return total * 8 / 1e6 / segundos
        } finally {
            con.disconnect()
        }
    }

    // ---------- Audio ----------

    fun audio(context: Context): List<Conexion> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        fun lista(cual: Int, salida: Boolean) = am.getDevices(cual).mapNotNull { d ->
            val tipo = tipoAudio(d.type) ?: return@mapNotNull null
            val nombre = d.productName?.toString()?.takeIf { it.isNotBlank() && !it.equals(Build.MODEL, true) }
            Conexion(tipo, true, (if (salida) "Salida" else "Entrada") + (nombre?.let { " · $it" } ?: ""))
        }
        return (lista(AudioManager.GET_DEVICES_OUTPUTS, true) + lista(AudioManager.GET_DEVICES_INPUTS, false))
            .distinctBy { it.nombre + it.detalle }
    }

    private fun tipoAudio(t: Int): String? = when (t) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Bocinas de la TV"
        AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI ARC (barra de sonido)"
        AudioDeviceInfo.TYPE_HDMI -> "HDMI"
        AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Óptica (S/PDIF)"
        AudioDeviceInfo.TYPE_LINE_ANALOG -> "Línea analógica"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Audífonos"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Micrófono de la TV"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> null // el micrófono del control: no es una conexión
        else -> null
    }

    // ---------- Volumen ----------

    fun volumen(context: Context): Pair<Int, Int> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) to am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    }

    fun silenciada(context: Context): Boolean =
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isStreamMute(AudioManager.STREAM_MUSIC)

    /** dir: 1 = subir, -1 = bajar, 0 = silencio sí/no. */
    fun cambiarVolumen(context: Context, dir: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val accion = when (dir) {
            1 -> AudioManager.ADJUST_RAISE
            -1 -> AudioManager.ADJUST_LOWER
            else -> AudioManager.ADJUST_TOGGLE_MUTE
        }
        runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, accion, AudioManager.FLAG_SHOW_UI) }
    }

    // ---------- USB ----------

    /** Memorias USB portátiles montadas. Una USB "adoptada" como almacenamiento interno no sale aquí. */
    fun usb(context: Context): List<Conexion> {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        return sm.storageVolumes.filter { it.isRemovable }.map { v ->
            val montada = v.state == android.os.Environment.MEDIA_MOUNTED ||
                v.state == android.os.Environment.MEDIA_MOUNTED_READ_ONLY
            val espacio = carpeta(v)?.takeIf { montada }?.let { f ->
                runCatching {
                    val s = StatFs(f.path)
                    "%.1f GB libres de %.1f GB".format(s.availableBytes / 1e9, s.totalBytes / 1e9)
                }.getOrNull()
            }
            Conexion("USB: ${v.getDescription(context)}", montada, espacio ?: if (montada) "Conectada" else "Sin montar")
        }
    }

    private fun carpeta(v: StorageVolume): File? =
        if (Build.VERSION.SDK_INT >= 30) v.directory
        else runCatching { v.javaClass.getMethod("getPath").invoke(v) as? String }.getOrNull()?.let(::File)

    /** Apps instaladas que saben abrir la USB (fotos, videos y música). */
    val REPRODUCTORES = listOf(
        "org.videolan.vlc" to "VLC",
        "org.xbmc.kodi" to "Kodi",
        "com.lonelycatgames.Xplore" to "X-plore",
    )

    fun reproductores(context: Context) = REPRODUCTORES.filter { (p, _) -> lanzador(context, p) != null }

    fun abrirApp(context: Context, paquete: String): Boolean {
        val i = lanzador(context, paquete) ?: return false
        return runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }

    private fun lanzador(context: Context, p: String) =
        context.packageManager.getLeanbackLaunchIntentForPackage(p) ?: context.packageManager.getLaunchIntentForPackage(p)

    // ---------- Pantallas de ajustes de la TV ----------

    /** Paquetes de ajustes de Fire TV (Amazon y el fabricante). */
    private val PAQUETES_AJUSTES = listOf("com.amazon.tv.settings.v2", "com.amazon.tv.settings.mediatek", "com.amazon.tv.settings")

    enum class PantallaTv(val texto: String, val claves: List<String>, val accion: String) {
        IMAGEN("Imagen: brillo, contraste, modo", listOf("picture", "image", "display", "brightness"), Settings.ACTION_DISPLAY_SETTINGS),
        SONIDO("Sonido y bocinas", listOf("sound", "audio"), Settings.ACTION_SOUND_SETTINGS),
        RED("Red (Wi-Fi y cable)", listOf("network", "wifi"), Settings.ACTION_WIFI_SETTINGS),
        BLUETOOTH("Controles y Bluetooth", listOf("bluetooth", "controller", "remote"), Settings.ACTION_BLUETOOTH_SETTINGS),
        TODO("Todos los ajustes de la TV", emptyList(), Settings.ACTION_SETTINGS),
    }

    /**
     * Abre una pantalla de ajustes de la TV. En Fire TV busca la actividad de Amazon cuyo nombre
     * coincide (Picture, Sound…); si no hay, usa la pantalla estándar de Android.
     */
    fun abrirPantalla(context: Context, p: PantallaTv): Boolean {
        val candidatos = if (p.claves.isEmpty()) emptyList() else actividadesAjustes(context).filter { c ->
            val n = c.className.substringAfterLast('.').lowercase()
            p.claves.any { n.contains(it) } && !n.contains("test")
        }.sortedBy { c -> p.claves.indexOfFirst { c.className.lowercase().contains(it) } }
        Log.i(TAG, "Ajustes de TV '${p.name}': ${candidatos.joinToString { it.flattenToShortString() }}")
        val intentos = candidatos.map { Intent().setComponent(it) } +
            listOf(Intent(p.accion), Intent(Settings.ACTION_SETTINGS))
        for (i in intentos) {
            try {
                context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (e: Exception) {
                Log.d(TAG, "No abrió ${i.component ?: i.action}: ${e.javaClass.simpleName}")
            }
        }
        return false
    }

    /** Panel rápido de Fire TV (el que sale al dejar apretado Inicio). */
    fun abrirPanelRapido(context: Context): Boolean {
        val pm = context.packageManager
        val i = lanzador(context, "com.amazon.tv.quicksettings.ui")
            ?: runCatching {
                pm.getPackageInfo("com.amazon.tv.quicksettings.ui", PackageManager.GET_ACTIVITIES).activities
                    ?.firstOrNull { it.exported }?.let { Intent().setComponent(ComponentName(it.packageName, it.name)) }
            }.getOrNull()
            ?: return false
        return runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }

    private fun actividadesAjustes(context: Context): List<ComponentName> = PAQUETES_AJUSTES.flatMap { paquete ->
        runCatching {
            context.packageManager.getPackageInfo(paquete, PackageManager.GET_ACTIVITIES).activities.orEmpty()
                .filter { it.exported && it.permission == null }
                .map { ComponentName(it.packageName, it.name) }
        }.getOrDefault(emptyList())
    }
}
