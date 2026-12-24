package com.ecualizador.global.update

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(val version: String, val apkUrl: String)

object UpdateChecker {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/angelrosariobv-cpu/ecualizador-android/releases/latest"
    private const val TIMEOUT_MS = 15_000

    fun fetchLatestRelease(): ReleaseInfo {
        val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ecualizador-android")
        }
        try {
            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_NOT_FOUND -> throw IOException("No hay releases publicados")
                else -> throw IOException("GitHub respondió con código $code")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            val assets = json.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.getString("name").endsWith(".apk", ignoreCase = true)) {
                    return ReleaseInfo(
                        version = tag.removePrefix("v"),
                        apkUrl = asset.getString("browser_download_url")
                    )
                }
            }
            throw IOException("La última versión no tiene APK adjunto")
        } finally {
            connection.disconnect()
        }
    }

    fun isNewer(remote: String, current: String): Boolean {
        val remoteParts = parseVersion(remote)
        val currentParts = parseVersion(current)
        for (i in 0 until maxOf(remoteParts.size, currentParts.size)) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun download(context: Context, url: String, onProgress: (Int) -> Unit): File {
        val target = File(File(context.cacheDir, "updates").apply { mkdirs() }, "ecualizador-update.apk")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Descarga rechazada (código ${connection.responseCode})")
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var done = 0L
                    var read = input.read(buffer)
                    while (read != -1) {
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) onProgress((done * 100 / total).toInt())
                        read = input.read(buffer)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        return target
    }

    private fun parseVersion(version: String): List<Int> =
        version.removePrefix("v").split('.').map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
}
