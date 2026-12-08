package io.github.foxskat.ui

import io.github.foxskat.BuildConfig
import io.github.foxskat.core.Updates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Looks at GitHub at most once a day for a newer release and remembers what it found.
 * Without network nothing happens; the next start simply tries again.
 */
object UpdateCheck {
    /** Version this APK was built as, from tool/lighttool.toml. */
    val currentVersion: String = BuildConfig.VERSION_NAME

    private val _newerVersion = MutableStateFlow<String?>(null)

    /** A newer version on GitHub, or null if there is none (or the check is switched off). */
    val newerVersion: StateFlow<String?> = _newerVersion.asStateFlow()

    private val lock = Mutex()

    suspend fun run(prefs: Prefs) = lock.withLock {
        if (!prefs.loadUpdateCheck()) {
            _newerVersion.value = null
            return@withLock
        }
        val (lastCheck, known) = prefs.loadUpdateState()
        show(known)
        val now = System.currentTimeMillis()
        if (!Updates.isDue(lastCheck, now)) return@withLock
        val found = fetchLatestVersion() ?: return@withLock
        prefs.saveUpdateState(now, found)
        show(found)
    }

    /** Hides the hint at once when the check is switched off. */
    fun clear() {
        _newerVersion.value = null
    }

    private fun show(version: String?) {
        _newerVersion.value = version?.takeIf { Updates.isNewer(it, currentVersion) }
    }

    private suspend fun fetchLatestVersion(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(Updates.LATEST_RELEASE_URL).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "FOX-Skat-Light/$currentVersion")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                Updates.versionFromRelease(body)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
