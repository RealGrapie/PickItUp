package com.grapie.pickitup

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipFile

/** The watchapp of a GitHub release: its .pbw and the version inside it. */
data class WatchappRelease(val version: String, val file: File)

/**
 * Beta watchapps. With beta updates on, [Updater] hands over the .pbw of the release it found:
 * it is downloaded (small) and read for its version; when that is newer than the version the
 * watchapp reports with every request, a card offers [install]. Core Devices has no API for
 * this: the file is opened in it (its own "replace the appstore copy?" and permission dialogs),
 * then it installs and starts the watchapp itself. Back on stable releases [openStore] shows
 * the watchapp's appstore page in Core Devices, which offers to replace the sideloaded copy.
 */
object WatchappUpdater {
    private const val TAG = "WatchappUpdater"
    const val CORE_APP = "coredevices.coreapp"
    /** Our page in the Pebble appstore (apps.repebble.com), as a Core Devices deep link. */
    private const val STORE_LINK =
        "pebble://appstore/a085bb50ce2e4a239f1a1870?source=https%3A%2F%2Fappstore-api.repebble.com%2Fapi"

    private lateinit var prefs: SharedPreferences
    private lateinit var dir: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** What the watchapp said with its last request; null = never said (watchapp 1.6.3 and older). */
    val watchVersion = MutableStateFlow<String?>(null)
    /** The beta release's watchapp, when it is newer than the one on the watch. */
    val available = MutableStateFlow<WatchappRelease?>(null)
    /** The version this app handed to Core Devices; cleared once the watch runs another one. */
    val sideloaded = MutableStateFlow<String?>(null)
    val skipped = MutableStateFlow<String?>(null)
    private var release: WatchappRelease? = null

    fun init(context: Context) {
        prefs = context.getSharedPreferences("watchapp", Context.MODE_PRIVATE)
        dir = File(context.cacheDir, "watchapp")
        watchVersion.value = prefs.getString("watchVersion", null)
        sideloaded.value = prefs.getString("sideloaded", null)
        skipped.value = prefs.getString("skipped", null)
        release = prefs.getString("version", null)?.let { v ->
            File(dir, prefs.getString("file", "")!!).takeIf { it.isFile }?.let { WatchappRelease(v, it) }
        }
        update()
    }

    /** From [WatchListenerService]: every request carries the watchapp's version. */
    fun onWatchVersion(version: String) {
        if (version == watchVersion.value) return
        DebugLog.d("watchapp", "watch runs watchapp $version")
        watchVersion.value = version
        prefs.edit().putString("watchVersion", version).apply()
        if (sideloaded.value != null && sideloaded.value != version) setSideloaded(null)
        update()
    }

    /** From [Updater.check] with beta updates on; [pbwUrl] empty = the release has no watchapp. */
    fun onRelease(tag: String, pbwUrl: String, pbwSha: String) = scope.launch {
        if (pbwUrl.isEmpty()) return@launch setRelease(null)
        val r = runCatching { withContext(Dispatchers.IO) { fetch(tag, pbwUrl, pbwSha) } }
            .onFailure { Log.w(TAG, "pbw download failed", it) }
        r.getOrNull()?.let(::setRelease)
    }

    /** Beta updates turned off: no card any more. */
    fun onBetaOff() = setRelease(null)

    /** Beta turned off: should the watchapp go back to the appstore one? */
    fun needsStore(): Boolean = sideloaded.value != null

    fun skip(version: String) {
        prefs.edit().putString("skipped", version).apply()
        skipped.value = version
    }

    /** Opens the .pbw in Core Devices: it asks, installs and starts the watchapp. */
    fun install(context: Context) {
        val r = available.value ?: return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", r.file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/octet-stream")
            .setPackage(CORE_APP)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        if (start(context, intent)) {
            DebugLog.d("watchapp", "pbw ${r.version} opened in Core Devices")
            setSideloaded(r.version)
        }
    }

    /** The watchapp's appstore page in Core Devices ("Install" there replaces the beta copy). */
    fun openStore(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(STORE_LINK))
            .setPackage(CORE_APP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (start(context, intent)) setSideloaded(null)
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, AppSettings.strings().watchappNoCoreApp, Toast.LENGTH_LONG).show()
        false
    }

    private fun setSideloaded(version: String?) {
        sideloaded.value = version
        prefs.edit().apply { if (version == null) remove("sideloaded") else putString("sideloaded", version) }.apply()
    }

    private fun setRelease(r: WatchappRelease?) {
        release = r
        prefs.edit().apply {
            if (r == null) remove("version").remove("file").remove("sha")
            else putString("version", r.version).putString("file", r.file.name)
        }.apply()
        if (r == null) dir.deleteRecursively()
        update()
    }

    private fun update() {
        val r = release
        val watch = watchVersion.value
        available.value = r?.takeIf { watch == null || Updater.compareVersions(it.version, watch) > 0 }
    }

    /** The release's .pbw in cache/watchapp/ (kept while GitHub's SHA-256 matches) and its version. */
    private fun fetch(tag: String, url: String, sha: String): WatchappRelease {
        val file = File(dir, "pickitup-$tag.pbw")
        val known = release
        if (known != null && known.file == file && file.isFile && (sha.isEmpty() || prefs.getString("sha", "") == sha))
            return known
        dir.deleteRecursively()
        dir.mkdirs()
        val part = File(dir, file.name + ".part")
        download(url, part)
        if (sha.isNotEmpty() && sha256(part) != sha) {
            part.delete()
            error("checksum mismatch")
        }
        if (!part.renameTo(file)) error("rename failed")
        prefs.edit().putString("sha", sha).apply()
        return WatchappRelease(versionOf(file), file)
    }

    /** versionLabel from the pbw's appinfo.json. */
    fun versionOf(pbw: File): String = ZipFile(pbw).use { zip ->
        val entry = zip.getEntry("appinfo.json") ?: error("no appinfo.json")
        JSONObject(zip.getInputStream(entry).bufferedReader().readText()).getString("versionLabel")
    }

    private fun download(url: String, file: File) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        try {
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            c.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
        } finally {
            c.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
