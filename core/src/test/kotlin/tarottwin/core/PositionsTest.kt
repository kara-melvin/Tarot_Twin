package tarottwin.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PositionsTest : AuthoredContent() {
    @Test
    fun `Positions are numbered from 1 in the order they are added`() {
        val core = openCore()
        val id = core.createSpread().id
        assertEquals(emptyList(), core.getSpread(id).positions)

        repeat(3) { core.addPosition(id) }

        assertEquals(listOf(1, 2, 3), core.getSpread(id).positions.map { it.number })
    }

    @Test
    fun `each Position has a name and a meaning of its own`() {
        val core = openCore()
        val id = core.createSpread().id
        repeat(2) { core.addPosition(id) }

        core.renamePosition(id, 2, "What's blocking me")
        core.setPositionMeaning(id, 2, "Not who.\nWhat.")
        core.renamePosition(id, 1, "Where I\nstand")

        val (first, second) = core.getSpread(id).positions
        assertEquals("Where I stand", first.name, "a name is kept on one line")
        assertEquals("", first.meaning)
        assertEquals("What's blocking me", second.name)
        assertEquals("Not who.\nWhat.", second.meaning)
    }

    @Test
    fun `asking for a Position that does not exist says which one`() {
        val core = openCore()
        val id = core.createSpread().id
        core.addPosition(id)

        for (number in listOf(0, 2)) {
            val failure = assertFailsWith<IllegalArgumentException> { core.renamePosition(id, number, "Past") }
            assertEquals("There is no Position $number", failure.message)
        }
    }

    @Test
    fun `a Position can be moved anywhere on the canvas, also over another`() {
        val core = openCore()
        val id = core.createSpread().id
        repeat(2) { core.addPosition(id) }

        core.movePosition(id, 1, 701, 333)
        core.movePosition(id, 2, 703, 340)

        assertEquals(listOf(701 to 333, 703 to 340), core.getSpread(id).positions.map { it.x to it.y })
    }

    @Test
    fun `a Position moved past the edge of the canvas stops at the edge, where all of it can be seen`() {
        val core = openCore()
        val id = core.createSpread().id
        core.addPosition(id)

        // The canvas is 1400 by 1300 and a Position 168 by 304. Its place is that of its middle.
        val topLeft = core.movePosition(id, 1, -5000, 0).positions.single()
        assertEquals(84 to 152, topLeft.x to topLeft.y)
        val bottomRight = core.movePosition(id, 1, 1400, 5000).positions.single()
        assertEquals(1316 to 1148, bottomRight.x to bottomRight.y)
    }

    @Test
    fun `a new Position is put where it covers no other, while there is room`() {
        val core = openCore()
        val id = core.createSpread().id
        core.addPosition(id)
        core.movePosition(id, 1, 400, 250)

        repeat(8) { core.addPosition(id) }

        val positions = core.getSpread(id).positions
        for (one in positions) for (other in positions) {
            if (one != other) assertTrue(abs(one.x - other.x) >= 168 || abs(one.y - other.y) >= 304, "$one covers $other")
        }
    }

    @Test
    fun `there is always a place on the canvas for one more Position`() {
        val core = openCore()
        val id = core.createSpread().id

        repeat(78) { core.addPosition(id) }

        val positions = core.getSpread(id).positions
        assertEquals(78, positions.size)
        assertEquals(78, positions.distinctBy { it.x to it.y }.size, "one Position hides another completely")
        assertTrue(positions.all { it.x in 84..1316 && it.y in 152..1148 })
    }

    @Test
    fun `Positions are exactly as they were left when the app is opened again`() {
        val core = openCore()
        val id = core.createSpread().id
        repeat(3) { core.addPosition(id) }
        core.renamePosition(id, 1, "Été: \"What now?\" 🌙")
        core.setPositionMeaning(id, 1, "What I bring.\n\n  And \\ leave. ")
        core.movePosition(id, 2, 701, 333)
        val left = core.getSpread(id)
        core.save()

        assertEquals(left, openCore().getSpread(id))
    }
}
