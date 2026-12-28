package tarottwin.core

import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

class CollapsedLensesTest : AuthoredContent() {
    private val allButCoreMeaning = setOf(
        LensType.SUIT_AND_ELEMENT,
        LensType.NUMEROLOGY,
        LensType.COLORS,
        LensType.SYMBOLS,
        LensType.ASTROLOGY,
        LensType.FOOLS_JOURNEY,
    )

    @Test
    fun `only Core Meaning is expanded at first`() {
        assertEquals(allButCoreMeaning, openCore().collapsedLenses)
    }

    @Test
    fun `the Lenses left collapsed are still collapsed when the app is opened again`() {
        val core = openCore()
        core.setCollapsed(LensType.COLORS, false)
        core.setCollapsed(LensType.CORE_MEANING, true)

        val left = allButCoreMeaning - LensType.COLORS + LensType.CORE_MEANING
        assertEquals(left, core.collapsedLenses)
        assertEquals(left, openCore().collapsedLenses)
    }

    @Test
    fun `when every Lens was left expanded, they all are when the app is opened again`() {
        val core = openCore()
        for (lens in allButCoreMeaning) core.setCollapsed(lens, false)

        assertEquals(emptySet(), openCore().collapsedLenses)
    }

    @Test
    fun `a file that names a Lens the app no longer has leaves the others as they were`() {
        data.createDirectories().resolve("collapsed-lenses.txt").writeText("format 1\nCOLORS\nREFLECTION_QUESTIONS\nCORE_MEANING\n")

        assertEquals(setOf(LensType.COLORS, LensType.CORE_MEANING), openCore().collapsedLenses)
    }

    @Test
    fun `a file from a newer version of the app is not used and not changed`() {
        val file = data.createDirectories().resolve("collapsed-lenses.txt")
        file.writeText("format 2\nCOLORS\n")

        val core = openCore()
        assertEquals(allButCoreMeaning, core.collapsedLenses)
        core.setCollapsed(LensType.SYMBOLS, false)

        assertEquals(allButCoreMeaning - LensType.SYMBOLS, core.collapsedLenses)
        assertEquals("format 2\nCOLORS\n", file.readText())
    }

    @Test
    fun `a Lens can be expanded even when that cannot be saved`() {
        val core = openCore()
        data.toFile().deleteRecursively()

        core.setCollapsed(LensType.COLORS, false)

        assertEquals(allButCoreMeaning - LensType.COLORS, core.collapsedLenses)
    }

    @Test
    fun `a damaged file does not stop the app from remembering again`() {
        data.createDirectories().resolve("collapsed-lenses.txt").writeText("")

        openCore().setCollapsed(LensType.COLORS, false)

        assertEquals(allButCoreMeaning - LensType.COLORS, openCore().collapsedLenses)
    }
}
