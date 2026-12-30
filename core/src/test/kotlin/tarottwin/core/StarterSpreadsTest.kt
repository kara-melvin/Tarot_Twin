package tarottwin.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class StarterSpreadsTest : AuthoredContent() {
    @Test
    fun `One Card, Three Card and Celtic Cross are there at first, with a name and a meaning for every Position`() {
        val spreads = openCore().listSpreads()

        assertEquals(listOf("One Card" to 1, "Three Card" to 3, "Celtic Cross" to 10), spreads.map { it.title to it.positions.size })
        assertTrue(spreads.all { it.isStarter && it.description.isNotBlank() })
        for (position in spreads.flatMap { it.positions }) assertTrue(position.name.isNotBlank() && position.meaning.isNotBlank(), "$position")
    }

    @Test
    fun `no Card of a Starter Spread lies over another, but for the one that crosses the first of the Celtic Cross`() {
        for (spread in openCore().listSpreads()) {
            val overlapping = spread.positions.flatMap { a -> spread.positions.filter { b -> a.number < b.number && a.overlaps(b) }.map { b -> a.number to b.number } }

            assertEquals(if (spread.title == "Celtic Cross") listOf(1 to 2) else emptyList(), overlapping, spread.title)
        }
        val (crossed, crossing) = starter("Celtic Cross").positions
        assertEquals(listOf(crossed.middleX, crossed.middleY, 90), listOf(crossing.middleX, crossing.middleY, crossing.rotation - crossed.rotation))
    }

    @Test
    fun `a Starter Spread cannot be changed`() {
        val core = openCore()
        val before = core.listSpreads()
        val id = before.single { it.title == "Celtic Cross" }.id
        val changes = listOf<Core.() -> Unit>(
            { renameSpread(id, "Mine") }, { describeSpread(id, "Mine") }, { addPosition(id) }, { renamePosition(id, 1, "Mine") },
            { setPositionMeaning(id, 1, "Mine") }, { movePosition(id, 1, 300, 300) }, { rotatePosition(id, 1, 90) },
            { renumberPosition(id, 1, to = 2) }, { removePosition(id, 1) },
        )

        for (change in changes) {
            val failure = assertFailsWith<IllegalArgumentException> { core.change() }
            assertEquals("\"Celtic Cross\" is a Starter Spread, which cannot be changed or deleted", failure.message)
        }

        assertEquals(before, core.listSpreads())
        core.save()
        assertEquals(before, openCore().listSpreads())
    }

    @Test
    fun `a Reading can be started from a Starter Spread`() {
        val core = openCore()
        val spread = core.listSpreads().single { it.title == "Three Card" }

        val reading = core.startReading(spread.id)

        assertEquals("Three Card" to spread.positions, reading.spreadTitle to reading.positions)
    }

    private fun starter(title: String) = openCore().listSpreads().single { it.title == title }

    private fun Position.overlaps(other: Position) =
        abs(middleX - other.middleX) < reachAcross + other.reachAcross && abs(middleY - other.middleY) < reachDown + other.reachDown
}
