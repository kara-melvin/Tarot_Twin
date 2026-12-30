package tarottwin

import java.time.LocalDateTime
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JournalTest {
    private val name = "Name of the Reading"
    private val find = "Find a Reading"

    @Test
    fun `a Reading is named and dated, found again after the app is reopened, and edited further`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            RunningApp(data, now = { LocalDateTime.of(2026, 12, 25, 12, 0) }).use { app ->
                app.startReading("Stay", "Go")
                assertTrue(app.shows("Two Paths, 25 December 2026"), "the Reading has no default name")
                app.click("Date, 25 December 2026")
                app.click("Previous month")
                app.click("30 November 2026")
                waitUntil("the default name follows the date") { app.shows("Two Paths, 30 November 2026") }
                app.write(name, "Leaving")
                app.write("Notes", "Go north")

                app.click("Journal")
                app.click("New Reading")
                app.click("Two Paths")
                waitUntil("the second Reading is open") { app.shows("Two Paths, 25 December 2026") }
            }

            withRunningApp(data) { app ->
                app.click("Journal")
                waitUntil("the newest is first") { app.readings() == listOf(newer, older) }
                app.write(find, "NORTH")
                waitUntil("only what was searched for is there") { app.readings() == listOf(older) }

                app.click(older)
                waitUntil("the Reading is as it was left") { app.written(name) == "Leaving" && app.written("Notes") == "Go north" }
                app.write("Reading Question", "Which way")
                app.click("Journal")
                app.write(find, "which")
                waitUntil("what was added is found") { app.readings() == listOf(older) }
                app.type(" mountain")
                waitUntil("the page says that nothing was found") { app.shows("No Reading has this") }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a Reading is deleted only after the person confirms it`() = RunningApp(now = { LocalDateTime.of(2026, 12, 25, 12, 0) }).use { app ->
        app.startReading("Stay", "Go")
        app.click("Journal")

        app.click("Delete $newer")
        waitUntil("the app asks first") { app.shows("Delete “$newer”?") }
        app.click("Keep it")
        waitUntil("the Reading is still there") { app.readings() == listOf(newer) }

        val delete = app.button("Delete $newer")!!
        repeat(2) { app.clickOn(delete) }
        app.settle()
        assertEquals(listOf(newer), app.readings(), "a double click deleted the Reading")

        app.click("Delete $newer")
        app.click("Delete it")
        waitUntil("the Reading is gone") { app.shows("You have no Readings yet") }
        assertEquals(emptyList(), app.readings())
    }

    private val newer = "Two Paths, 25 December 2026"
    private val older = "Leaving, 30 November 2026, Two Paths"

    /** The lines of the Journal, from top to bottom. */
    private fun RunningApp.readings() = buttons().filter { it == newer || it == older }
}
