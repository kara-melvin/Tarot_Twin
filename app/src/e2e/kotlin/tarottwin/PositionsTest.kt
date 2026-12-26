package tarottwin

import java.awt.Rectangle
import java.awt.event.KeyEvent
import kotlin.io.path.createTempDirectory
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class PositionsTest {
    @Test
    fun `Positions are exactly as they were left after the app is closed and opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            lateinit var left: List<Rectangle>
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.openNewSpread("Two Paths")
                app.click("Add Position")
                waitUntil("the Position's name can be typed at once") { app.isTypingIn("Name of Position 1") }
                app.type("Stay")
                app.clickOn(app.field("Meaning")!!)
                waitUntil("its meaning can be typed") { app.isTypingIn("Meaning") }
                app.type("What no asks.\nOf me")
                app.click("Close")
                app.click("Add Position")
                waitUntil("the second Position is open") { app.isTypingIn("Name of Position 2") }
                app.click("Close")

                val first = app.button("Position 1, Stay")!!
                app.drag(first, right = 260, down = 330)
                val moved = app.button("Position 1, Stay")!!
                // The canvas measures in units of its own, so a place can be a pixel off.
                assertTrue(abs(moved.x - first.x - 260) <= 1 && abs(moved.y - first.y - 330) <= 1, "$first was dragged to $moved")
                assertEquals(null, app.field("Meaning"), "dragging a Position opened it")
                left = listOf(moved, app.button("Position 2")!!)
            }

            withRunningApp(data) { app ->
                app.click("Spreads")
                app.click("Two Paths")
                app.click("Position 1, Stay")
                waitUntil("the Position is open") { app.field("Meaning") != null }
                assertEquals(left, listOf(app.button("Position 1, Stay"), app.button("Position 2")))
                assertEquals("Stay", app.written("Name of Position 1"))
                assertEquals("What no asks.\nOf me", app.written("Meaning"))
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `only the × closes a Position, and clicking another opens that one instead`() = withRunningApp { app ->
        app.openNewSpread("Two Paths")
        app.click("Add Position")
        app.click("Close")
        app.click("Add Position")
        waitUntil("the second Position is open") { app.isTypingIn("Name of Position 2") }

        app.press(KeyEvent.VK_ESCAPE)
        app.settle()
        assertNotNull(app.field("Name of Position 2"), "Escape closed it")

        // Its left edge, which the open Position beside it does not cover.
        app.clickOn(app.button("Position 1")!!.apply { width = 16 })
        waitUntil("the first is open instead") { app.field("Name of Position 1") != null && app.field("Name of Position 2") == null }

        app.click("Close")
        waitUntil("none is open") { app.field("Meaning") == null }
    }

    @Test
    fun `a Position can be dragged to every edge of the canvas, and no further`() = withRunningApp { app ->
        app.openNewSpread("One Card")
        app.click("Add Position")
        app.click("Close")
        val window = app.place

        app.drag(app.button("Position 1")!!, right = 1200, down = 0)
        app.drag(app.button("Position 1")!!, right = 0, down = 800)

        val corner = app.button("Position 1")!!
        assertTrue(window.contains(corner), "$corner is not inside the window $window")
        assertTrue(window.maxX - corner.maxX < 120 && window.maxY - corner.maxY < 120, "$corner is not in the corner of $window")
    }

    @Test
    fun `a click with an unsteady hand opens a Position and does not move it`() = withRunningApp { app ->
        app.openNewSpread("One Card")
        app.click("Add Position")
        app.click("Close")
        val place = app.button("Position 1")!!

        app.drag(place, right = 2, down = 1)

        waitUntil("the Position is open") { app.field("Meaning") != null }
        assertEquals(place, app.button("Position 1"))
    }

    @Test
    fun `typing goes on in the same place when the window becomes too narrow for the canvas beside the paper`() = withRunningApp { app ->
        app.openNewSpread("")
        app.click("Add Position")
        waitUntil("the Position's name can be typed at once") { app.isTypingIn("Name of Position 1") }
        app.type("Stay")

        app.resize(900, 800)
        app.type(" here")

        assertEquals("Stay here", app.written("Name of Position 1"))
        assertEquals("", app.written("Name"))
    }
}
