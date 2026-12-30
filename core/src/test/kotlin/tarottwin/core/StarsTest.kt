package tarottwin.core

import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StarsTest : AuthoredContent() {
    @Test
    fun `the stars drift at first`() {
        assertFalse(openCore().starsStopped)
    }

    @Test
    fun `stars that were stopped are still stopped when the app is opened again, until they are let go`() {
        val core = openCore()
        core.setStarsStopped(true)
        assertTrue(core.starsStopped)

        val reopened = openCore()
        assertTrue(reopened.starsStopped)
        reopened.setStarsStopped(false)

        assertFalse(reopened.starsStopped)
        assertFalse(openCore().starsStopped)
    }

    @Test
    fun `settings from a newer version of the app are not used and not changed`() {
        val file = data.createDirectories().resolve("settings.txt")
        file.writeText("format 2\nSTARS_STOPPED\n")

        val core = openCore()
        assertFalse(core.starsStopped)
        core.setStarsStopped(true)

        assertTrue(core.starsStopped)
        assertEquals("format 2\nSTARS_STOPPED\n", file.readText())
    }

    @Test
    fun `the stars can be stopped even when that cannot be saved`() {
        val core = openCore()
        data.toFile().deleteRecursively()

        core.setStarsStopped(true)

        assertTrue(core.starsStopped)
    }
}
