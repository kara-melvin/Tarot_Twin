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
        core.movePosition(id, 3, 705, 340)
        core.rotatePosition(id, 3, 90)
        core.renumberPosition(id, 1, to = 3)
        val left = core.getSpread(id)
        core.save()

        assertEquals(left, openCore().getSpread(id))
    }

    @Test
    fun `a renumbered Position takes its new number, and the rest close up in the order they had`() {
        val core = openCore()
        val id = spreadOf(core, "A", "B", "C", "D")

        assertEquals("A C D B", core.renumberPosition(id, 2, to = 4).names())
        assertEquals("B A C D", core.renumberPosition(id, 4, to = 1).names())
        assertEquals("B A C D", core.renumberPosition(id, 3, to = 3).names())
        assertEquals(listOf(1, 2, 3, 4), core.getSpread(id).positions.map { it.number })
    }

    @Test
    fun `a Position keeps everything but its number when it is renumbered`() {
        val core = openCore()
        val id = spreadOf(core, "A", "B", "C")
        core.setPositionMeaning(id, 1, "What I bring")
        val before = core.movePosition(id, 1, 701, 333).positions.first()

        assertEquals(before.copy(number = 3), core.renumberPosition(id, 1, to = 3).positions.last())
    }

    @Test
    fun `a Position cannot be given a number that would leave a gap`() {
        val core = openCore()
        val id = spreadOf(core, "A", "B")

        for (to in listOf(0, 3)) {
            val failure = assertFailsWith<IllegalArgumentException> { core.renumberPosition(id, 1, to) }
            assertEquals("There is no Position $to", failure.message)
        }
        assertEquals("A B", core.getSpread(id).names())
    }

    @Test
    fun `when a Position is removed, the rest are renumbered without a gap`() {
        val core = openCore()
        val id = spreadOf(core, "A", "B", "C", "D")

        assertEquals("A C D", core.removePosition(id, 2).names())
        assertEquals(listOf(1, 2, 3), core.getSpread(id).positions.map { it.number })
        assertEquals("A C", core.removePosition(id, 3).names())
        assertEquals("C", core.removePosition(id, 1).names())
        assertEquals("", core.removePosition(id, 1).names())
        assertFailsWith<IllegalArgumentException> { core.removePosition(id, 1) }
    }

    @Test
    fun `a Position is upright at first, and is rotated about its middle by as much as is asked`() {
        val core = openCore()
        val id = spreadOf(core, "Crossing")
        val upright = core.movePosition(id, 1, 701, 633).positions.single()
        assertEquals(0, upright.rotation)

        assertEquals(upright.copy(rotation = 90), core.rotatePosition(id, 1, 90).positions.single())
        assertEquals(105, core.rotatePosition(id, 1, 15).positions.single().rotation)
        assertEquals(330, core.rotatePosition(id, 1, -135).positions.single().rotation)
        assertEquals(upright.copy(rotation = 60), core.rotatePosition(id, 1, 90).positions.single())
    }

    @Test
    fun `a rotated Position stops at the edge of the canvas where all of it can be seen`() {
        val core = openCore()
        val id = spreadOf(core, "Crossing")
        core.movePosition(id, 1, 0, 0)

        // It is now 304 wide and 168 high, on a canvas of 1400 by 1300.
        assertEquals(152 to 152, core.rotatePosition(id, 1, 90).place(1))
        assertEquals(152 to 84, core.movePosition(id, 1, 0, 0).place(1))
        assertEquals(1248 to 1216, core.movePosition(id, 1, 5000, 5000).place(1))
        // Its corners reach 167 from its middle: (168 + 304) / 2 times the sine of 45 degrees.
        core.rotatePosition(id, 1, 45)
        assertEquals(167 to 167, core.movePosition(id, 1, 0, 0).place(1))
    }

    @Test
    fun `a new Position covers no rotated one either, while there is room`() {
        val core = openCore()
        val id = spreadOf(core, "Crossing")
        core.rotatePosition(id, 1, 90)
        val (x, y) = core.movePosition(id, 1, 300, 196).place(1)

        repeat(6) { core.addPosition(id) }

        for (new in core.getSpread(id).positions.drop(1)) {
            assertTrue(abs(new.x - x) >= 152 + 84 || abs(new.y - y) >= 84 + 152, "$new covers the crossing Position")
        }
    }

    @Test
    fun `a Position moved with snapping lines its middle up with the nearest other one, across and down apart`() {
        val core = openCore()
        val id = spreadOf(core, "A", "B", "Moved")
        core.movePosition(id, 1, 300, 400)
        core.movePosition(id, 2, 312, 800)

        fun movedTo(x: Int, y: Int) = core.movePosition(id, 3, x, y, snap = true).place(3)
        assertEquals(300 to 600, movedTo(305, 600), "in line with A, which is nearer than B")
        assertEquals(312 to 600, movedTo(307, 600), "in line with B, which is nearer than A")
        assertEquals(900 to 400, movedTo(900, 392))
        assertEquals(312 to 800, movedTo(320, 809), "over B")
    }

    @Test
    fun `snapping leaves a Position alone that is not nearly in line, and does not move the others`() {
        val core = openCore()
        val id = spreadOf(core, "A", "Moved")
        core.movePosition(id, 1, 300, 400)

        assertEquals(311 to 389, core.movePosition(id, 2, 311, 389, snap = true).place(2))
        assertEquals(700 to 900, core.movePosition(id, 2, 700, 900, snap = true).place(2))
        assertEquals(300 to 400, core.getSpread(id).place(1))
    }

    @Test
    fun `without snapping, a Position can lie just out of line with another`() {
        val core = openCore()
        val id = spreadOf(core, "A", "Moved")
        core.movePosition(id, 1, 300, 400)

        assertEquals(303 to 398, core.movePosition(id, 2, 303, 398).place(2))
    }

    @Test
    fun `snapping does not pull a rotated Position over the edge of the canvas`() {
        val core = openCore()
        val id = spreadOf(core, "At the edge", "Crossing")
        core.movePosition(id, 1, 145, 400)
        core.rotatePosition(id, 2, 90)

        assertEquals(152 to 700, core.movePosition(id, 2, 152, 700, snap = true).place(2))
    }

    @Test
    fun `turning a Position at the edge and back again leaves it where it was, also after the app is opened again`() {
        val core = openCore()
        val id = spreadOf(core, "At the edge")
        val before = core.movePosition(id, 1, 84, 152)
        core.rotatePosition(id, 1, 90)
        assertEquals(152 to 152, core.getSpread(id).place(1))
        core.save()

        val reopened = openCore()
        assertEquals(core.getSpread(id), reopened.getSpread(id))
        assertEquals(before, reopened.rotatePosition(id, 1, -90))
        repeat(24) { reopened.rotatePosition(id, 1, 15) }
        assertEquals(before, reopened.getSpread(id))
    }

    /** A new Spread with a Position for each of [names]. */
    private fun spreadOf(core: Core, vararg names: String): String {
        val id = core.createSpread().id
        for (name in names) core.renamePosition(id, core.addPosition(id).positions.size, name)
        return id
    }

    /** The names of the Positions, in the order of their numbers. */
    private fun Spread.names() = positions.joinToString(" ") { it.name }

    /** Where the middle of a Position lies. */
    private fun Spread.place(number: Int) = positions[number - 1].run { middleX to middleY }
}
