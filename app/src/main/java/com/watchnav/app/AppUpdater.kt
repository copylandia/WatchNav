package com.watchnav.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object AppUpdater {
    enum class Phase { IDLE, CHECKING, CURRENT, AVAILABLE, DOWNLOADING, READY, ERROR }
    data class Release(val tag: String, val apkUrl: String, val checksumUrl: String)
    data class State(val phase: Phase = Phase.IDLE, val message: String = "Check for updates on GitHub",
        val release: Release? = null, val progress: Int = 0, val file: File? = null)
    private val mutableState = MutableStateFlow(State())
    val state = mutableState.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var checkedThisProcess = false
    private const val API = "https://api.github.com/repos/copylandia/WatchNav/releases/latest"
    private const val MAX_BYTES = 200L * 1024 * 1024

    fun check(context: Context, automatic: Boolean = false) {
        if (automatic && checkedThisProcess) return
        if (state.value.phase in setOf(Phase.CHECKING, Phase.DOWNLOADING)) return
        checkedThisProcess = true
        val app = context.applicationContext
        mutableState.value = State(Phase.CHECKING, "Checking GitHub…")
        scope.launch {
            try {
                val json = JSONObject(readText(API, 1024 * 1024))
                val tag = json.getString("tag_name")
                require(tag.matches(Regex("""v\d+\.\d+\.\d+"""))) { "Unsupported release version" }
                val installed = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
                if (compareVersions(tag.removePrefix("v"), installed) <= 0) {
                    mutableState.value = State(Phase.CURRENT, "You have the latest version")
                } else {
                    val assets = json.getJSONArray("assets")
                    val name = "WatchNav-$tag.apk"
                    fun assetUrl(assetName: String): String {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            if (asset.getString("name") == assetName) {
                                val url = asset.getString("browser_download_url")
                                require(url == "https://github.com/copylandia/WatchNav/releases/download/$tag/$assetName")
                                return url
                            }
                        }
                        error("Release files are missing")
                    }
                    val release = Release(tag, assetUrl(name), assetUrl("$name.sha256"))
                    mutableState.value = State(Phase.AVAILABLE, "$tag is available", release)
                }
            } catch (_: Exception) {
                mutableState.value = State(Phase.ERROR, "Could not check GitHub. Try again later.")
            }
        }
    }

    fun download(context: Context) {
        val release = state.value.release ?: return
        if (state.value.phase != Phase.AVAILABLE) return
        val app = context.applicationContext
        mutableState.value = State(Phase.DOWNLOADING, "Downloading update…", release)
        scope.launch {
            val dir = File(app.cacheDir, "updates")
            dir.mkdirs()
            val partial = File(dir, "download.part.apk")
            val apk = File(dir, "WatchNav-${release.tag}.apk")
            try {
                val expected = readText(release.checksumUrl, 1024).trim().substringBefore(' ').lowercase()
                require(expected.matches(Regex("[0-9a-f]{64}"))) { "Invalid checksum" }
                val digest = MessageDigest.getInstance("SHA-256")
                connect(release.apkUrl).let { connection ->
                    try {
                        val length = connection.contentLengthLong
                        require(length <= MAX_BYTES)
                        var total = 0L
                        connection.inputStream.use { input ->
                            partial.outputStream().use { output ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    val n = input.read(buffer)
                                    if (n < 0) break
                                    total += n
                                    require(total <= MAX_BYTES)
                                    output.write(buffer, 0, n)
                                    digest.update(buffer, 0, n)
                                    if (length > 0) mutableState.value = State(Phase.DOWNLOADING,
                                        "Downloading update…", release, (total * 100 / length).toInt().coerceIn(0, 100))
                                }
                            }
                        }
                    } finally { connection.disconnect() }
                }
                require(digest.digest().joinToString("") { "%02x".format(it) } == expected) { "Checksum mismatch" }
                verifyApk(app, partial, release.tag)
                if (apk.exists()) apk.delete()
                require(partial.renameTo(apk))
                mutableState.value = State(Phase.READY, "Verified update ready to install", release, 100, apk)
            } catch (_: Exception) {
                partial.delete()
                mutableState.value = State(Phase.AVAILABLE, "Download or verification failed. Try again.", release)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApk(context: Context, file: File, tag: String) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val installed = pm.getPackageInfo(context.packageName, flags)
        val archive = requireNotNull(pm.getPackageArchiveInfo(file.absolutePath, flags))
        require(archive.packageName == context.packageName && archive.versionName == tag.removePrefix("v"))
        fun code(info: PackageInfo) = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        require(code(archive) > code(installed))
        fun signatures(info: PackageInfo): Set<String> =
            (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures)
                ?.map { it.toCharsString() }?.toSet().orEmpty()
        val trusted = signatures(installed)
        require(trusted.isNotEmpty() && signatures(archive) == trusted)
    }

    fun install(context: Context) {
        val file = state.value.file ?: return
        if (!file.isFile) { mutableState.value = State(Phase.ERROR, "Update file expired. Check again."); return }
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (_: Exception) {
            mutableState.value = State(Phase.ERROR, "Could not open the Android installer.")
        }
    }

    private fun readText(url: String, limit: Int): String {
        val connection = connect(url)
        return try {
            connection.inputStream.use { input ->
                val bytes = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(bytes.size() + count <= limit)
                    bytes.write(buffer, 0, count)
                }
                bytes.toString("UTF-8")
            }
        } finally { connection.disconnect() }
    }

    private fun connect(address: String): HttpURLConnection {
        var url = URL(address)
        repeat(6) {
            require(url.protocol == "https" && url.host in setOf("api.github.com", "github.com",
                "release-assets.githubusercontent.com", "objects.githubusercontent.com"))
            val connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", "WatchNav-Android")
            }
            val status = connection.responseCode
            if (status in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                url = URL(url, requireNotNull(location))
            } else {
                if (status !in 200..299) { connection.disconnect(); error("HTTP $status") }
                return connection
            }
        }
        error("Too many redirects")
    }
}

internal fun compareVersions(first: String, second: String): Int {
    val a = first.split('.').map { it.toIntOrNull() ?: 0 }
    val b = second.split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
        if (difference != 0) return difference
    }
    return 0
}
