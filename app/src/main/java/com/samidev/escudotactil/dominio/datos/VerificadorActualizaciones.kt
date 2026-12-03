package com.samidev.escudotactil.dominio.datos


import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.samidev.escudotactil.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed interface EstadoActualizacion {
    data object Inactivo : EstadoActualizacion
    data object Verificando : EstadoActualizacion
    data object Actualizada : EstadoActualizacion
    data class Disponible(
        val version: String,
        val urlDescarga: String,
        val notas: String
    ) : EstadoActualizacion
    data class Descargando(
        val version: String,
        val progreso: Float
    ) : EstadoActualizacion
    data class ListaParaInstalar(
        val version: String,
        val archivoApk: java.io.File
    ) : EstadoActualizacion
    data object Error : EstadoActualizacion
}

object VerificadorActualizaciones {

    private const val URL_LATEST_RELEASE =
        "https://api.github.com/repos/SamiGamin/Escudo-Tactil/releases/latest"

    suspend fun verificar(): EstadoActualizacion = withContext(Dispatchers.IO) {
        var conexion: HttpURLConnection? = null
        try {
            conexion = (URL(URL_LATEST_RELEASE).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EscudoTactil/${BuildConfig.VERSION_NAME}")
            }

            if (conexion.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext EstadoActualizacion.Error
            }

            val cuerpo = conexion.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(cuerpo)

            val tagRemoto = json.optString("tag_name").trim()
            val urlHtml = json.optString("html_url").trim()
            val notas = json.optString("body").trim()

            if (tagRemoto.isEmpty()) return@withContext EstadoActualizacion.Error

            val versionActual = BuildConfig.VERSION_NAME.substringBefore("-")
            if (!esVersionMayor(tagRemoto, versionActual)) {
                return@withContext EstadoActualizacion.Actualizada
            }

            // Busca el enlace directo al .apk en assets; si no existe, usa la página del Release
            val urlApk = extraerUrlApk(json) ?: urlHtml
            EstadoActualizacion.Disponible(
                version = tagRemoto,
                urlDescarga = urlApk,
                notas = notas
            )
        } catch (_: Exception) {
            EstadoActualizacion.Error
        } finally {
            conexion?.disconnect()
        }
    }
    suspend fun descargarApk(
        context: Context,
        version: String,
        urlDescarga: String,
        alProgresar: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        var conexion: HttpURLConnection? = null
        try {
            val carpeta = File(context.cacheDir, "actualizaciones").apply {
                if (!exists()) mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            val archivoDestino = File(carpeta, "EscudoTactil-$version.apk")

            conexion = (URL(urlDescarga).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "EscudoTactil/${BuildConfig.VERSION_NAME}")
            }

            if (conexion.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val totalBytes = conexion.contentLengthLong
            var descargados = 0L
            val buffer = ByteArray(8 * 1024)

            conexion.inputStream.use { entrada ->
                archivoDestino.outputStream().use { salida ->
                    var leidos = entrada.read(buffer)
                    while (leidos != -1) {
                        salida.write(buffer, 0, leidos)
                        descargados += leidos
                        val progreso = if (totalBytes > 0L) {
                            (descargados.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            -1f
                        }
                        alProgresar(progreso)
                        leidos = entrada.read(buffer)
                    }
                }
            }
            archivoDestino
        } catch (_: Exception) {
            null
        } finally {
            conexion?.disconnect()
        }
    }

    fun instalarApk(context: Context, archivoApk: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intentPermiso = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intentPermiso)
            return false
        }

        val uriApk = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            archivoApk
        )

        val intentInstalar = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriApk, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intentInstalar)
        return true
    }

    private fun extraerUrlApk(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val nombre = asset.optString("name")
            if (nombre.endsWith(".apk", ignoreCase = true)) {
                val url = asset.optString("browser_download_url")
                if (url.isNotBlank()) return url
            }
        }
        return null
    }

    private fun esVersionMayor(remota: String, local: String): Boolean {
        val partesRemota = normalizarVersion(remota)
        val partesLocal = normalizarVersion(local)
        val maxLen = maxOf(partesRemota.size, partesLocal.size)

        for (i in 0 until maxLen) {
            val r = partesRemota.getOrElse(i) { 0 }
            val l = partesLocal.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    private fun normalizarVersion(version: String): List<Int> {
        return version
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
    }
}