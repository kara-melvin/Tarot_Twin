package tarottwin.core

import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

class CollapsedLensesTest : AuthoredContent() {
    @Test
    fun `no Lens is collapsed at first`() {
        assertEquals(emptySet(), openCore().collapsedLenses)
    }

    @Test
    fun `the Lenses left collapsed are still collapsed when the app is opened again`() {
        val core = openCore()
        core.setCollapsed(LensType.COLORS, true)
        core.setCollapsed(LensType.FOOLS_JOURNEY, true)
        core.setCollapsed(LensType.COLORS, false)

        assertEquals(setOf(LensType.FOOLS_JOURNEY), core.collapsedLenses)
        assertEquals(setOf(LensType.FOOLS_JOURNEY), openCore().collapsedLenses)
    }

    @Test
    fun `a file from a newer version of the app is not used and not changed`() {
        val file = data.createDirectories().resolve("collapsed-lenses.txt")
        file.writeText("format 2\nCOLORS\n")

        val core = openCore()
        assertEquals(emptySet(), core.collapsedLenses)
        core.setCollapsed(LensType.SYMBOLS, true)

        assertEquals(setOf(LensType.SYMBOLS), core.collapsedLenses)
        assertEquals("format 2\nCOLORS\n", file.readText())
    }

    @Test
    fun `a Lens can be collapsed even when that cannot be saved`() {
        val core = openCore()
        data.toFile().deleteRecursively()

        core.setCollapsed(LensType.COLORS, true)

        assertEquals(setOf(LensType.COLORS), core.collapsedLenses)
    }

    @Test
    fun `a damaged file does not stop the app from remembering again`() {
        data.createDirectories().resolve("collapsed-lenses.txt").writeText("")

        openCore().setCollapsed(LensType.COLORS, true)

        assertEquals(setOf(LensType.COLORS), openCore().collapsedLenses)
    }
}
