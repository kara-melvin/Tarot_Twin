package tarottwin.shell

import kotlin.io.path.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each person's data is kept where their system keeps such things, apart from the installed app. */
class DataFolderTest {
    private val home = Path("/home/kara")

    @Test
    fun `on Linux`() {
        assertEquals(Path("/home/kara/.local/share/tarot-twin"), dataFolder("Linux", home, emptyMap()))
    }

    @Test
    fun `on Linux, when the person has moved such data elsewhere`() {
        val moved = mapOf("XDG_DATA_HOME" to "/data/kara")

        assertEquals(Path("/data/kara/tarot-twin"), dataFolder("Linux", home, moved))
    }

    @Test
    fun `on Windows`() {
        val windows = mapOf("APPDATA" to "/Users/kara/AppData/Roaming")

        assertEquals(Path("/Users/kara/AppData/Roaming/Tarot Twin"), dataFolder("Windows 11", home, windows))
    }
}
