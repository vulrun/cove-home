package app.cove.home.data

import android.util.Log
import app.cove.home.BuildConfig
import app.cove.home.CoveApp
import app.cove.home.data.settings.LauncherSettings
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * U1: asks GitHub, at most once a day, for Cove Home's latest release, and remembers it so that
 * settings and the ⋮ on the Apps screen can point to a newer version. The request is a plain GET
 * with a generic User-Agent: nothing about the phone or its user is sent.
 */
object Updates {
    private const val TAG = "CoveUpdates"
    private const val LATEST_API = "https://api.github.com/repos/vulrun/cove-home/releases/latest"

    /** The release page to open when GitHub didn't give one. */
    const val RELEASES_PAGE = "https://github.com/vulrun/cove-home/releases/latest"

    private const val DAY = 24 * 60 * 60 * 1000L
    private const val RETRY_AFTER_FAILURE = 60 * 60 * 1000L

    private val running = AtomicBoolean(false)

    /** The newer version to offer, or null when there is none or update checks are off. */
    fun newerVersion(s: LauncherSettings): String? =
        s.latestVersion?.takeIf { s.checkUpdates && isNewer(it, BuildConfig.VERSION_NAME) }

    /** Checks when the last check is a day old, or an hour old if it failed. Safe to call often. */
    fun checkIfDue(app: CoveApp) {
        app.appScope.launch {
            val s = app.settings.state.filterNotNull().first()
            if (!s.checkUpdates) return@launch
            val now = System.currentTimeMillis()
            // A clock set back makes the age negative; check then too.
            if (now - s.updateCheckedAt in 0L until DAY) return@launch
            if (!running.compareAndSet(false, true)) return@launch
            try {
                val release = withContext(Dispatchers.IO) { fetchLatest() }
                if (release != null) {
                    app.settings.setLatestRelease(release.version, release.url, now)
                } else {
                    app.settings.setUpdateCheckedAt(now - DAY + RETRY_AFTER_FAILURE)
                }
            } finally {
                running.set(false)
            }
        }
    }

    private class Release(val version: String, val url: String)

    private fun fetchLatest(): Release? = runCatching {
        val c = URL(LATEST_API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "Cove-Home")
            if (c.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
            val json = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val version = json.getString("tag_name").removePrefix("v")
            // Only ever open a page on GitHub itself.
            val url = json.optString("html_url").takeIf { it.startsWith("https://github.com/") } ?: RELEASES_PAGE
            Release(version, url)
        } finally {
            c.disconnect()
        }
    }.onFailure { Log.w(TAG, "update check failed", it) }.getOrNull()

    /** True when [a] is a later version than [b], part by part: "0.10.0" is after "0.9.1". */
    fun isNewer(a: String, b: String): Boolean {
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    private fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").substringBefore('-').split('.').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
}
