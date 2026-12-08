package io.github.foxskat.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdatesTest {

    @Test
    fun `checks once a day`() {
        val day = Updates.CHECK_INTERVAL_MILLIS
        assertTrue(Updates.isDue(null, 1_000))
        assertFalse(Updates.isDue(10 * day, 10 * day + day - 1))
        assertTrue(Updates.isDue(10 * day, 11 * day))
        // Clock set back: ask again rather than wait for days.
        assertTrue(Updates.isDue(10 * day, 9 * day))
    }

    @Test
    fun `compares versions by number`() {
        assertTrue(Updates.isNewer("0.4.6", "0.4.5"))
        assertTrue(Updates.isNewer("v0.10.0", "0.9.9"))
        assertTrue(Updates.isNewer("1.0.0", "0.99.99"))
        assertFalse(Updates.isNewer("0.4.5", "0.4.5"))
        assertFalse(Updates.isNewer("0.4.4", "0.4.5"))
        assertFalse(Updates.isNewer(null, "0.4.5"))
        assertFalse(Updates.isNewer("test-pr-15", "0.4.5"))
        assertFalse(Updates.isNewer("0.5", "0.4.5"))
    }

    @Test
    fun `reads the version from the release answer`() {
        val json = """{"url":"x","tag_name": "v0.5.1","name":"FOX Skat Light 0.5.1","prerelease":false}"""
        assertEquals("0.5.1", Updates.versionFromRelease(json))
        assertNull(Updates.versionFromRelease("""{"tag_name":"test-pr-3"}"""))
        assertNull(Updates.versionFromRelease("""{"message":"Not Found"}"""))
    }
}
