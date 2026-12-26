package tarottwin

import java.awt.Rectangle
import java.awt.event.KeyEvent
import kotlin.io.path.createTempDirectory
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class CelticCrossTest {
    /**
     * Where the middle of each Card of a Celtic Cross lies, on a canvas of 1400 by 1300. None is almost in line
     * with a place where the app puts a new Position, or it would snap to one that is still waiting there.
     */
    private val celticCross = listOf(
        500 to 650, 500 to 650, 500 to 320, 500 to 980, 210 to 650, 790 to 650,
        1150 to 1130, 1150 to 810, 1150 to 490, 1150 to 170,
    )

    @Test
    fun `a Celtic Cross can be built by hand and looks the same after the app is closed and opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            lateinit var left: List<Rectangle>
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.openNewSpread("Celtic Cross")
                for (number in celticCross.indices.map { it + 1 }) {
                    app.click("Add Position")
                    waitUntil("Position $number is open") { app.isTypingIn("Name of Position $number") }
                    if (number == 2) app.click("Quarter turn")
                    app.click("Close")
                }

                // The first Position is still where the app put it: its middle at 128, 196.
                val first = app.positions(1).single()
                val unit = first.width / 168.0
                val (startX, startY) = first.centerX - 128 * unit to first.centerY - 196 * unit
                celticCross.forEachIndexed { index, (x, y) ->
                    val place = app.positions(10)[index]
                    // The crossing Card is let go a little beside the middle of the one it crosses, and snaps to it.
                    val beside = if (index == 1) 3 else 0
                    app.drag(place, (startX + x * unit - place.centerX).roundToInt() + beside, (startY + y * unit - place.centerY).roundToInt() - beside)
                }

                left = app.positions(10)
                val (crossed, crossing) = left
                assertTrue(crossing.width > crossing.height && crossed.height > crossed.width, "$crossing does not cross $crossed")
                left.zip(celticCross).forEachIndexed { index, (place, target) ->
                    val (x, y) = startX + target.first * unit to startY + target.second * unit
                    assertTrue(abs(place.centerX - x) <= 2 && abs(place.centerY - y) <= 2, "Position ${index + 1} is at $place, not at $x, $y")
                }
            }

            withRunningApp(data) { app ->
                app.click("Spreads")
                app.click("Celtic Cross")
                waitUntil("the Spread is open") { app.button("Position 10") != null }
                app.settle()
                assertEquals(left, app.positions(10))

                // The crossing Card still lies over the one it crosses, so it is what a click in the middle of both reaches.
                app.clickOn(left[0])
                waitUntil("the crossing Position is open") { app.field("Name of Position 2") != null }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a Position is renumbered on its slip, which stays open, and removed there`() = withRunningApp { app ->
        app.openNewSpread("Three Card")
        for ((index, name) in listOf("Past", "Present", "Future").withIndex()) {
            app.click("Add Position")
            waitUntil("the Position's name can be typed at once") { app.isTypingIn("Name of Position ${index + 1}") }
            app.type(name)
        }

        app.click("Lay earlier")
        waitUntil("it has the number before") { app.written("Name of Position 2") == "Future" }
        assertNotNull(app.button("Position 3, Present"))
        app.click("Lay earlier")
        waitUntil("it is the first") { app.written("Name of Position 1") == "Future" }
        app.click("Lay earlier")
        app.settle()
        assertEquals("Future", app.written("Name of Position 1"))
        app.click("Lay later")
        waitUntil("it is the second") { app.written("Name of Position 2") == "Future" }

        app.click("Remove")
        waitUntil("the rest have closed up") { app.button("Position 2, Present") != null }
        assertNotNull(app.button("Position 1, Past"))
        assertEquals(null, app.button("Position 3, Present"))
        assertEquals(null, app.field("Meaning"), "a slip is open after its Position was removed")
    }

    @Test
    fun `Positions snap into line while they are dragged, unless Ctrl is held down`() = withRunningApp { app ->
        app.openNewSpread("Two Paths")
        repeat(2) {
            app.click("Add Position")
            app.click("Close")
        }
        val (first, second) = app.positions(2)
        assertEquals(first.y, second.y)

        app.drag(second, right = 100, down = 4)
        assertEquals(first.y, app.positions(2)[1].y, "it did not snap into line")

        app.holding(KeyEvent.VK_CONTROL) { app.drag(app.positions(2)[1], right = 50, down = 4) }
        assertTrue(abs(app.positions(2)[1].y - first.y - 4) <= 1, "it could not be placed out of line")
    }

    private fun RunningApp.positions(count: Int) = (1..count).map { button("Position $it")!! }
}
