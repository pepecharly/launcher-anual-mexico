package io.github.granmasterjc.launcher.datos

import java.net.HttpURLConnection
import java.net.URL

/** Descargas pequeñas (agenda, noticias, divisas). Sin librerías extra: la TV tiene poca memoria. */
object Red {
    fun leer(direccion: String, maxBytes: Int = 2_000_000): String {
        val con = URL(direccion).openConnection() as HttpURLConnection
        con.connectTimeout = 10_000
        con.readTimeout = 15_000
        con.instanceFollowRedirects = true
        con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 9) LauncherAnual")
        try {
            if (con.responseCode !in 200..299) error("HTTP ${con.responseCode}")
            val bytes = con.inputStream.use { entrada ->
                val buf = java.io.ByteArrayOutputStream()
                val trozo = ByteArray(16 * 1024)
                while (true) {
                    val n = entrada.read(trozo)
                    if (n < 0) break
                    buf.write(trozo, 0, n)
                    if (buf.size() > maxBytes) break // un calendario enorme no debe llenar la memoria
                }
                buf.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            con.disconnect()
        }
    }
}
