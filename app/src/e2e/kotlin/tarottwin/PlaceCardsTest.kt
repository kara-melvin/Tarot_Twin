package tarottwin

import java.awt.Rectangle
import java.awt.event.KeyEvent
import kotlin.io.path.createTempDirectory
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

private const val FIND = "Find a Card by name"

class PlaceCardsTest {
    @Test
    fun `Cards are chosen in the card picker, and are there when the app is opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.startReading("Stay", "Go")

                app.click("Position 1, Stay")
                waitUntil("a name can be typed at once") { app.isTypingIn(FIND) }
                for (part in listOf("Major Arcana", "Wands", "Cups")) assertNotNull(app.text(part), part)
                assertTrue(app.isSelected("Upright"))
                app.type("sta")
                waitUntil("only The Star is left") { app.button("Queen of Wands") == null && app.button("Eight of Cups") == null }
                assertNull(app.text("Cups"))
                app.click("The Star")
                waitUntil("the picker is closed") { app.field(FIND) == null }
                assertNotNull(app.button("Position 1, Stay. The Star, upright"))

                app.click("Position 2, Go")
                app.click("The Star. It is already placed.")
                app.settle()
                assertNotNull(app.button("Position 2, Go"), "The Star was placed twice")
                // A Card further down in the picker may be scrolled out of sight.
                app.click("Reversed")
                waitUntil("a name can still be typed") { app.isTypingIn(FIND) }
                app.type("eight")
                app.click("Eight of Cups")
                waitUntil("the Card is placed") { app.button("Position 2, Go. Eight of Cups, reversed") != null }
            }

            withRunningApp(data) { app ->
                app.click("Journal")
                app.click(eventually("the Reading is listed") { app.buttons().find { it.startsWith("Two Paths, ") } })
                waitUntil("the Cards are as they were left") {
                    app.button("Position 1, Stay. The Star, upright") != null && app.button("Position 2, Go. Eight of Cups, reversed") != null
                }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `the Card in a Position can be reversed, changed and cleared`() = withRunningApp { app ->
        app.startReading("Stay", "Go")
        app.click("Position 1, Stay")
        app.click("The Star")
        val upright = app.pictureOf("Position 1, Stay. The Star, upright")

        app.click("Position 1, Stay. The Star, upright")
        waitUntil("the picker shows which Card it is") { app.isSelected("The Star") && app.isSelected("Upright") }
        app.click("Reversed")
        waitUntil("the picker stays open") { app.isSelected("The Star") && app.isSelected("Reversed") }
        app.click("Close")
        val reversed = app.pictureOf("Position 1, Stay. The Star, reversed")
        assertTrue(difference(upright, reversed.reversedArray()) < 12, "it is not drawn upside down")
        assertTrue(difference(upright, reversed) > 30, "it looks the same upside down")

        app.click("Position 1, Stay. The Star, reversed")
        app.click("Queen of Wands")
        waitUntil("the Card is changed") { app.button("Position 1, Stay. Queen of Wands, reversed") != null }

        app.click("Position 1, Stay. Queen of Wands, reversed")
        app.click("Clear Position")
        waitUntil("the Position is empty") { app.button("Position 1, Stay") != null }
        assertNull(app.field(FIND), "the picker is still open")
        app.click("Position 2, Go")
        waitUntil("the Card can be placed again") { app.button("Queen of Wands") != null }
        assertNull(app.button("Clear Position"))
    }

    @Test
    fun `only the × closes the card picker, and another Position takes its place`() = withRunningApp { app ->
        app.startReading("Stay", "Go")
        // The picker lies to the right of its Position's middle, so Position 1 stays in sight.
        app.click("Position 2, Go")
        waitUntil("the picker is open") { app.text("Position 2, Go") != null }
        app.type("comet")
        waitUntil("the picker says that nothing is found") { app.shows("No Card has this in its name") }

        app.press(KeyEvent.VK_ESCAPE)
        app.clickAt(5, 700)
        app.settle()
        assertNotNull(app.text("Position 2, Go"), "Escape or the sky closed the picker")

        app.click("Position 1, Stay")
        waitUntil("the picker is about the other Position") { app.text("Position 1, Stay") != null && app.text("Position 2, Go") == null }
        assertEquals("", app.written(FIND))

        app.click("Close")
        waitUntil("the picker is closed") { app.field(FIND) == null }
    }

    @Test
    fun `in a low window, the page scrolls until the card picker shows its Cards`() = withRunningApp { app ->
        app.openNewSpread("One Card")
        app.click("Add Position")
        app.click("Close")
        app.drag(app.button("Position 1")!!, right = 0, down = 220)
        app.click("Journal")
        app.click("New Reading")
        app.click("One Card")
        waitUntil("the Reading is open") { app.button("Position 1") != null }
        app.resize(800, 600)

        app.click("Position 1")

        waitUntil("a whole Card is in sight") { app.button("The Star")?.let { it.maxY <= app.place.maxY } == true }
    }

    /** Makes a Spread with a Position of each of these names, one beside the other, and starts a Reading from it. */
    private fun RunningApp.startReading(vararg positions: String) {
        openNewSpread("Two Paths")
        for ((index, name) in positions.withIndex()) {
            click("Add Position")
            waitUntil("the Position's name can be typed at once") { isTypingIn("Name of Position ${index + 1}") }
            type(name)
        }
        click("Journal")
        click("New Reading")
        click("Two Paths")
        waitUntil("the Reading is open") { button("Position 1, ${positions.first()}") != null }
    }

    /** A Card on the canvas without its edge, once the light around it is gone and it has faded in. */
    private fun RunningApp.pictureOf(position: String): IntArray {
        val place = eventually("$position is there") { button(position) }
        clickAt(5, 700)
        settle()
        return picture(Rectangle(place).apply { grow(-width / 8, -height / 8) })
    }

    /** How much the pixels differ, on average, from 0 to 255. */
    private fun difference(one: IntArray, other: IntArray): Int {
        assertEquals(one.size, other.size)
        fun Int.channel(shift: Int) = this shr shift and 0xFF
        return one.indices.sumOf { i -> listOf(0, 8, 16).sumOf { abs(one[i].channel(it) - other[i].channel(it)) } / 3 } / one.size
    }
}
