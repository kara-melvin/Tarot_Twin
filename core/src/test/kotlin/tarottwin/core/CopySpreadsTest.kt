package tarottwin.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class CopySpreadsTest : AuthoredContent() {
    @Test
    fun `a copy of a Starter Spread is a Spread of the person's own, and the Starter Spread stays as it is`() {
        val core = openCore()
        val starter = core.listSpreads().single { it.title == "Celtic Cross" }

        val copy = core.copySpread(starter.id)

        assertFalse(copy.isStarter)
        assertEquals("Celtic Cross copy", copy.name)
        assertEquals(starter.description to starter.positions, copy.description to copy.positions)
        core.renameSpread(copy.id, "My cross")
        core.removePosition(copy.id, 10)
        assertEquals(starter, core.getSpread(starter.id))
        core.save()
        assertEquals("My cross" to 9, openCore().getSpread(copy.id).run { name to positions.size })
    }

    @Test
    fun `the person's own Spread can be copied, and changing one of the two does not change the other`() {
        val core = openCore()
        val original = core.spread("Two Paths")
        val before = core.getSpread(original)

        val copy = core.copySpread(original)
        core.renamePosition(copy.id, 1, "Stay")

        assertNotEquals(original, copy.id)
        assertEquals(before, core.getSpread(original))
        core.renamePosition(original, 1, "Go")
        assertEquals("Stay", core.getSpread(copy.id).positions.single().name)
    }

    @Test
    fun `every copy has a name that no other Spread has`() {
        val core = openCore()
        val original = core.spread("Two Paths")

        val names = List(2) { core.copySpread(original).name } + core.copySpread(core.copySpread(original).id).name

        assertEquals(listOf("Two Paths copy", "Two Paths copy 2", "Two Paths copy 4"), names)
        assertEquals("Two Paths copy 3", core.listSpreads().map { it.name }.single { it.endsWith("3") })
    }

    @Test
    fun `a copy of a Spread without a name has none either`() {
        val core = openCore()

        assertEquals("", core.copySpread(core.spread(" ")).name)
    }

    @Test
    fun `copying a Spread that does not exist says which one`() {
        val failure = assertFailsWith<IllegalArgumentException> { openCore().copySpread("lost") }

        assertEquals("There is no Spread \"lost\"", failure.message)
    }

    /** Makes a Spread with this name and one Position, and returns its id. */
    private fun Core.spread(name: String): String {
        val id = createSpread().id
        renameSpread(id, name)
        return addPosition(id).id
    }
}
