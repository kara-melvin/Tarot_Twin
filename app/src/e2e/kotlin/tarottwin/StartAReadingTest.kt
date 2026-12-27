package tarottwin

import java.awt.Rectangle
import java.time.LocalDateTime
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class StartAReadingTest {
    @Test
    fun `a Reading keeps the layout it was started with, after its Spread is changed and the app is opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            lateinit var left: List<Rectangle>
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours, now = { LocalDateTime.of(2026, 12, 25, 23, 59) }).use { app ->
                app.openNewSpread("Two Paths")
                for (name in listOf("Stay", "Go")) {
                    app.click("Add Position")
                    waitUntil("the Position's name can be typed at once") { app.isTypingIn("Name of Position ${if (name == "Stay") 1 else 2}") }
                    app.type(name)
                }
                app.click("Quarter turn")

                app.click("Journal")
                app.click("New Reading")
                app.click("Two Paths")
                left = app.bothPositions()
                assertTrue(left[1].width > left[1].height, "the second Position is not turned")

                app.click("Spreads")
                app.click("Two Paths")
                app.click("Position 2, Go")
                app.click("Remove")
                waitUntil("the Position is removed") { app.button("Position 2, Go") == null }
            }

            withRunningApp(data) { app ->
                app.click("Journal")
                app.click("Two Paths, 25 December 2026")
                assertEquals(left, app.bothPositions())
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `the Positions of a Reading cannot be dragged or changed`() = withRunningApp { app ->
        app.openNewSpread("One Card")
        app.click("Add Position")
        app.click("Close")
        app.click("Journal")
        app.click("New Reading")
        app.click("One Card")
        val place = eventually("the Reading is open") { app.emptyPosition("Position 1") }
        app.settle()

        app.drag(place, right = 200, down = 100)
        app.clickOn(place)
        app.settle()

        assertEquals(place, app.emptyPosition("Position 1"))
        assertEquals(null, app.field("Name of Position 1"))
        assertEquals(null, app.button("Add Position"))
    }

    @Test
    fun `a Spread without Positions cannot be chosen, and the page says why`() = withRunningApp { app ->
        app.click("Journal")
        waitUntil("the Journal is empty") { app.shows("You have no Readings yet") }
        app.click("New Reading")
        waitUntil("there is nothing to choose") { app.shows("You have no Spreads yet") }

        app.openNewSpread("Year Ahead")
        app.click("Journal")
        app.click("New Reading")
        app.click("Year Ahead. It has no Positions yet.")
        app.settle()

        assertTrue(app.shows("Choose a Spread"), "a Reading was started")
    }

    @Test
    fun `a Spread that cannot be opened is named where a Spread is chosen`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            data.resolve("spreads").createDirectories().resolve("damaged.json").writeText("")
            withRunningApp(data) { app ->
                app.click("Journal")
                app.click("New Reading")

                waitUntil("the damaged Spread is named") { app.shows("A saved Spread is damaged or cannot be read. (damaged.json)") }
                assertFalse(app.shows("You have no Spreads yet"))
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    private fun RunningApp.bothPositions(): List<Rectangle> {
        waitUntil("the Reading is open") { emptyPosition("Position 2, Go") != null }
        settle()
        return listOf("Position 1, Stay", "Position 2, Go").map { emptyPosition(it)!! }
    }
}
