package tarottwin.core

import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours

class DeleteSpreadsTest : AuthoredContent() {
    @Test
    fun `a deleted Spread is gone, and its document with it, and the others stay`() {
        val core = openCore(saveDelay = 1.hours)
        val (deleted, kept) = List(2) { core.createSpread().id }
        core.save()

        core.deleteSpread(deleted)

        assertEquals(listOf(kept), core.ownSpreads().map { it.id })
        assertFailsWith<IllegalArgumentException> { core.getSpread(deleted) }
        core.save()
        assertEquals(listOf("$kept.json"), data.resolve("spreads").listDirectoryEntries().map { it.name })
        assertEquals(listOf(kept), openCore().ownSpreads().map { it.id })
    }

    @Test
    fun `a Spread that is deleted before it was ever saved is not saved afterwards`() {
        val core = openCore(saveDelay = 1.hours)

        core.deleteSpread(core.createSpread().id)
        core.save()

        assertEquals(emptyList(), openCore().ownSpreads())
    }

    @Test
    fun `deleting a Spread is saved by itself shortly afterwards`() {
        val core = openCore()
        val spread = core.createSpread().id
        core.save()

        core.deleteSpread(spread)

        waitUntil("the Spread is gone") { openCore().ownSpreads().isEmpty() }
    }

    @Test
    fun `a Starter Spread cannot be deleted`() {
        val core = openCore()
        val before = core.listSpreads()

        for (spread in before) {
            val failure = assertFailsWith<IllegalArgumentException> { core.deleteSpread(spread.id) }
            assertEquals("\"${spread.title}\" is a Starter Spread, which cannot be changed or deleted", failure.message)
        }

        assertEquals(before, core.listSpreads())
    }

    @Test
    fun `deleting a Spread that does not exist says which one`() {
        val failure = assertFailsWith<IllegalArgumentException> { openCore().deleteSpread("lost") }

        assertEquals("There is no Spread \"lost\"", failure.message)
    }
}
