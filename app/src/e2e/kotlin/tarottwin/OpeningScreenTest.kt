package tarottwin

import java.time.LocalDateTime
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpeningScreenTest {
    /** All there is on the opening screen: the menu, the app's name and one button. */
    private val nothingPersonal = setOf("Tarot Twin", "Journal", "Spreads", "Card Library", "Settings", "New Reading")

    @Test
    fun `the app opens on its name and New Reading, and shows nothing of the Readings that are there`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            RunningApp(data, now = { LocalDateTime.of(2026, 12, 25, 12, 0) }).use { app ->
                app.startReading("Stay", "Go")
                app.write("Reading Question", "Which way")
                app.write("Notes", "Go north")
            }

            withRunningApp(data) { app ->
                assertEquals(nothingPersonal, app.names())
                // Not the one in the menu, which is a button.
                assertTrue(app.text("Tarot Twin") != null, "the app's name is not on the sky")

                app.click("Journal")
                waitUntil("the Reading is in the Journal") { app.button("Two Paths, 25 December 2026") != null }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `New Reading leads to choosing a Spread, and the app's name leads back`() = withRunningApp { app ->
        app.click("New Reading")
        waitUntil("a Spread can be chosen") { app.shows("Choose a Spread") }

        app.click("Tarot Twin")
        waitUntil("the opening screen is back") { app.names() == nothingPersonal }
    }

    @Test
    fun `the app's name leads back from an open Reading`() = withRunningApp { app ->
        app.startReading("Stay", "Go")

        app.click("Tarot Twin")

        waitUntil("the opening screen is back") { app.names() == nothingPersonal }
    }
}
