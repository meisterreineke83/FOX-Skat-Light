package io.github.foxskat.core

/**
 * Daily look at GitHub for a newer release. Only the decisions live here (when to ask,
 * what the answer means); the request itself is in ui/UpdateCheck.kt.
 */
object Updates {
    /** Newest release that is not a pre-release (test-pr-… versions are left out by GitHub). */
    const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/meisterreineke83/FOX-Skat-Light/releases/latest"

    const val CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000

    /** True if the last successful check is a day old, or the clock went backwards since. */
    fun isDue(lastCheckMillis: Long?, nowMillis: Long): Boolean =
        lastCheckMillis == null ||
            nowMillis < lastCheckMillis ||
            nowMillis - lastCheckMillis >= CHECK_INTERVAL_MILLIS

    /** "v0.5.0" or "0.5.0" → [0, 5, 0]; anything else → null. */
    fun parseVersion(text: String): List<Int>? {
        val parts = text.trim().removePrefix("v").removePrefix("V").split('.')
        if (parts.size != 3) return null
        return parts.map { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }
    }

    /** True if [candidate] is a higher version than [current]. Unreadable versions never are. */
    fun isNewer(candidate: String?, current: String): Boolean {
        val a = candidate?.let(::parseVersion) ?: return false
        val b = parseVersion(current) ?: return false
        for (i in 0 until 3) {
            if (a[i] != b[i]) return a[i] > b[i]
        }
        return false
    }

    /** Reads `tag_name` from GitHub's release answer and returns it as plain version, e.g. "0.5.0". */
    fun versionFromRelease(json: String): String? {
        val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1) ?: return null
        val version = parseVersion(tag) ?: return null
        return version.joinToString(".")
    }
}
