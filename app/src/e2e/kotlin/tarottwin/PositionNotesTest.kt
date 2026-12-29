package tarottwin

import java.awt.event.KeyEvent.VK_B
import java.awt.event.KeyEvent.VK_END
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

private const val NOTE = "Position note"
private const val QUESTION = "Reading Question"

class PositionNotesTest {
    @Test
    fun `a formatted note on each Position and the Reading Question are there when the app is opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.startReading("Stay", "Go")
                app.write(QUESTION, "What now")
                app.placeCard("Position 1, Stay", "The Star")
                app.placeCard("Position 2, Go", "Eight of Cups")

                app.click("Position 1, Stay. The Star, upright")
                app.write(NOTE, "First ")
                app.control(VK_B)
                waitUntil("the button shows that bold is on") { app.isSelected("Bold, $NOTE") }
                assertTrue(!app.isSelected("Bold"), "the Notes became bold")
                app.type("light\n")
                app.click("Bullets, $NOTE")
                app.type("calm")
                waitUntil("the note is written") { app.written(NOTE) == "First light\ncalm" }

                app.click("Close")
                waitUntil("the sheet is gone") { app.sheet("The Star") == null }
                app.click("Position 2, Go. Eight of Cups, upright")
                waitUntil("the other Position has no note yet") { app.written(NOTE) == "" }
                app.write(NOTE, "Later")
                assertEquals("", app.written("Notes"))
            }

            RunningApp(data).use { app ->
                app.click("Journal")
                app.click(eventually("the Reading is listed") { app.buttons().find { it.startsWith("Two Paths, ") } })
                waitUntil("the Reading Question is there") { app.written(QUESTION) == "What now" }
                app.click("Position 2, Go. Eight of Cups, upright")
                waitUntil("the second note is there") { app.written(NOTE) == "Later" }
                app.click("Close")
                waitUntil("the sheet is gone") { app.sheet("Eight of Cups") == null }
                app.click("Position 1, Stay. The Star, upright")
                waitUntil("the first note is there") { app.written(NOTE) == "First light\ncalm" }
                app.startWritingIn(NOTE)
                app.control(VK_END)
                waitUntil("the bullet is still one") { app.isSelected("Bullets, $NOTE") }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `an empty Position can have a note, which stays when a Card is placed`() = withRunningApp { app ->
        app.startReading("Stay")
        app.click("Position 1, Stay")
        waitUntil("the picker opens for a Card's name to be typed") { app.isTypingIn(FIND) }
        assertNull(app.field(NOTE), "the note is in the way of the Cards")

        app.click("Write a note")
        waitUntil("the note can be typed at once") { app.isTypingIn(NOTE) }
        app.type("Empty for now")
        app.click("Close")
        waitUntil("the picker is closed") { app.field(FIND) == null }

        app.click("Position 1, Stay")
        waitUntil("a Card's name can be typed at once") { app.isTypingIn(FIND) }
        assertNull(app.field(NOTE), "the note is in the way of the Cards")
        app.click("Open the note")
        waitUntil("the note is shown") { app.written(NOTE) == "Empty for now" }
        app.click("The Star")
        app.click("Position 1, Stay. The Star, upright")
        waitUntil("the note is on the Card's sheet") { app.sheet("The Star") != null && app.written(NOTE) == "Empty for now" }

        app.click("Change Card")
        waitUntil("the picker opens") { app.isTypingIn(FIND) }
        app.click("Clear Position")
        app.click("Position 1, Stay")
        app.click("Open the note")
        waitUntil("the note outlives the Card") { app.written(NOTE) == "Empty for now" }
    }

    @Test
    fun `a long note scrolls with the sheet, and what is typed stays in sight`() = withRunningApp { app ->
        app.startReading("Stay")
        app.placeCard("Position 1, Stay", "The Star")
        app.resize(1360, 600)
        app.click("Position 1, Stay. The Star, upright")
        app.write(NOTE, (1..14).joinToString("\n") { "line $it" })

        val sheet = assertNotNull(app.sheet("The Star"))
        waitUntil("the note has grown, and its last line is in sight") {
            app.field(NOTE)?.let { it.height >= 14 * 30 && it.maxY <= sheet.maxY } == true
        }
    }
}
