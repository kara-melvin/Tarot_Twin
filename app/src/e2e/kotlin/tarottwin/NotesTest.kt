package tarottwin

import java.awt.Color
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyEvent.VK_A
import java.awt.event.KeyEvent.VK_ALT
import java.awt.event.KeyEvent.VK_B
import java.awt.event.KeyEvent.VK_BACK_SPACE
import java.awt.event.KeyEvent.VK_C
import java.awt.event.KeyEvent.VK_DOWN
import java.awt.event.KeyEvent.VK_END
import java.awt.event.KeyEvent.VK_HOME
import java.awt.event.KeyEvent.VK_I
import java.awt.event.KeyEvent.VK_LEFT
import java.awt.event.KeyEvent.VK_RIGHT
import java.awt.event.KeyEvent.VK_U
import java.awt.event.KeyEvent.VK_V
import java.awt.event.KeyEvent.VK_X
import java.awt.event.KeyEvent.VK_Y
import java.awt.event.KeyEvent.VK_Z
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class NotesTest {
    @Test
    fun `Notes stay where they are, whole and in sight, while a Lens sheet is open, and can be written in`() = withRunningApp { app ->
        app.startReadingOfOneCard(down = 0)
        val notes = app.field("Notes")!!
        assertTrue(app.place.contains(notes), "the Notes are not in sight")
        app.placeCard("Position 1", "The Star")
        app.openNotes()
        app.type("Hope")
        app.settle()
        // The first lines, without the cursor, which comes and goes at the end of the writing.
        val writing = Rectangle(notes.x, notes.y, 30, notes.height)
        val before = app.picture(writing)

        app.click("Position 1. The Star, upright")

        val sheet = eventually("the sheet opens") { app.sheet("The Star") }
        app.settle()
        assertEquals(notes, app.field("Notes"))
        assertFalse(sheet.intersects(notes), "the sheet covers the Notes")
        assertContentEquals(before, app.picture(writing), "something covers the Notes")
        app.openNotes()
        app.type(" and water")
        waitUntil("the person can write on") { app.writtenNotes() == "Hope and water" }
        assertTrue(app.sheet("The Star") != null, "writing closed the sheet")
    }

    @Test
    fun `in a low and narrow window, the page scrolls to an open sheet and the Notes do not move`() = withRunningApp { app ->
        app.startReadingOfOneCard(down = 900)
        app.placeCard("Position 1", "The Star")
        app.resize(800, 600)
        val notes = app.field("Notes")!!
        assertTrue(app.place.contains(notes), "the Notes are not in sight")
        val card = "Position 1. The Star, upright"
        // All that is beside the Notes.
        app.scrollUntilInSight(card, over = Rectangle(notes.x + notes.width + 40, app.place.y + 50, 480, 550))

        app.click(card)

        waitUntil("the sheet opens in sight") { app.sheet("The Star")?.let { it.height > 300 && app.place.contains(it) } == true }
        app.settle()
        assertEquals(notes, app.field("Notes"))
        assertFalse(app.sheet("The Star")!!.intersects(notes), "the sheet covers the Notes")
    }

    @Test
    fun `formatted Notes are there when the app is opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.startReading("Stay")
                app.openNotes()
                app.click("Heading")
                app.type("The Star\nShe ")
                app.control(VK_B)
                waitUntil("the button shows that bold is on") { app.isSelected("Bold") }
                app.type("kneels")
                app.click("Bold")
                app.type(" there\n")
                app.click("Bullets")
                app.type("hope\nwater")
                waitUntil("it is written") { app.writtenNotes() == "The Star\nShe kneels there\nhope\nwater" }
            }

            RunningApp(data).use { app ->
                app.click("Journal")
                app.click(eventually("the Reading is listed") { app.buttons().find { it.startsWith("Two Paths, ") } })
                waitUntil("the Notes are there") { app.writtenNotes() == "The Star\nShe kneels there\nhope\nwater" }
                app.openNotes()
                app.control(VK_HOME)
                app.waitForFormat("Heading")
                app.press(VK_DOWN)
                app.press(VK_HOME)
                app.waitForFormat()
                repeat("She k".length) { app.press(VK_RIGHT) }
                app.waitForFormat("Bold")
                app.press(VK_END)
                app.waitForFormat()
                app.press(VK_DOWN)
                app.waitForFormat("Bullets")
                app.control(VK_END)
                app.waitForFormat("Bullets")
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `italic, underline, inks and sizes are there when the app is opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.startReading("Stay")
                app.openNotes()
                app.control(VK_I)
                app.waitForFormat("Italic")
                app.type("hope")
                app.control(VK_I)
                app.control(VK_U)
                app.waitForFormat("Underline")
                app.type("less")
                app.click("Underline")
                app.waitForFormat()
                assertFalse(app.showsBlueInNotes())
                app.click("Navy ink")
                app.click("Very large letters")
                app.waitForFormat("Navy ink", "Very large letters")
                app.type("sea")
                waitUntil("it is written") { app.writtenNotes() == "hopelesssea" }
                waitUntil("it is written in navy") { app.showsBlueInNotes() }
            }

            RunningApp(data).use { app ->
                app.click("Journal")
                app.click(eventually("the Reading is listed") { app.buttons().find { it.startsWith("Two Paths, ") } })
                waitUntil("the Notes are there") { app.writtenNotes() == "hopelesssea" }
                app.openNotes()
                app.control(VK_HOME)
                app.waitForFormat("Italic")
                repeat("hopel".length) { app.press(VK_RIGHT) }
                app.waitForFormat("Underline")
                app.control(VK_END)
                app.waitForFormat("Navy ink", "Very large letters")
                assertTrue(app.showsBlueInNotes())
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `undo, copy and paste keep inks and sizes, italic and underline`() = withRunningApp { app ->
        val format = arrayOf("Italic", "Underline", "Rust ink", "Small letters")
        app.startReading("Stay")
        app.openNotes()
        app.type("hope")
        app.control(VK_A)
        format.forEach(app::click)
        app.waitForFormat(*format)

        app.control(VK_X)
        waitUntil("it is cut") { app.writtenNotes() == "" }
        app.control(VK_Z)
        waitUntil("it is back") { app.writtenNotes() == "hope" }
        app.waitForFormat(*format)
        app.control(VK_X)
        waitUntil("it is cut again") { app.writtenNotes() == "" }
        app.control(VK_V)
        waitUntil("it is pasted") { app.writtenNotes() == "hope" }
        app.waitForFormat(*format)
    }

    @Test
    fun `undo, copy and paste keep the formatting, and other programs receive plain text`() = withRunningApp { app ->
        app.startReading("Stay")
        app.openNotes()
        app.click("Bullets")
        app.control(VK_B)
        app.type("hope")

        app.control(VK_A)
        app.control(VK_C)
        waitUntil("other programs can paste it") { clipboardText() == "• hope" }
        app.control(VK_X)
        waitUntil("it is cut") { app.writtenNotes() == "" }
        // An empty bullet is left.
        app.waitForFormat("Bullets")

        app.control(VK_Z)
        waitUntil("it is back") { app.writtenNotes() == "hope" }
        app.waitForFormat("Bold", "Bullets")
        app.control(VK_Y)
        waitUntil("it is cut again") { app.writtenNotes() == "" }
        // Undo as well, on Windows.
        app.holding(VK_ALT) { app.press(VK_BACK_SPACE) }
        waitUntil("it is back again") { app.writtenNotes() == "hope" }
        app.control(VK_Y)
        waitUntil("it is cut for the last time") { app.writtenNotes() == "" }

        app.control(VK_V)
        waitUntil("it is pasted") { app.writtenNotes() == "hope" }
        app.waitForFormat("Bold", "Bullets")

        app.copyInAnotherProgram(" and\nwater")
        app.control(VK_V)
        waitUntil("plain text is pasted") { app.writtenNotes() == "hope and\nwater" }
    }

    @Test
    fun `the right-click menu copies and pastes with the formatting too`() = withRunningApp { app ->
        app.startReading("Stay")
        app.openNotes()
        app.click("Bold")
        app.type("hope")
        app.control(VK_A)

        app.chooseInMenu("Cut")
        waitUntil("it is cut") { app.writtenNotes() == "" }
        app.waitForFormat()
        app.chooseInMenu("Paste")
        waitUntil("it is pasted") { app.writtenNotes() == "hope" }
        app.waitForFormat("Bold")
    }

    @Test
    fun `the arrow and Backspace keys work at the start of a bullet as they do anywhere`() = withRunningApp { app ->
        app.startReading("Stay")
        app.openNotes()
        app.type("one\n")
        app.click("Bullets")
        app.type("two")

        app.press(VK_HOME)
        app.press(VK_HOME)
        app.waitForFormat("Bullets")
        app.press(VK_LEFT)
        app.waitForFormat()
        app.type("s")
        waitUntil("one step left is the end of the line above") { app.writtenNotes() == "ones\ntwo" }

        app.press(VK_DOWN)
        app.press(VK_HOME)
        app.press(VK_BACK_SPACE)
        app.waitForFormat()
        app.press(VK_BACK_SPACE)
        waitUntil("the lines are one") { app.writtenNotes() == "onestwo" }
    }

    private fun RunningApp.openNotes() = startWritingIn("Notes")

    private fun RunningApp.writtenNotes() = written("Notes")

    /** Waits until these buttons, and no others, show what is chosen or typed next. The ordinary ink and size count only for being off. */
    private fun RunningApp.waitForFormat(vararg on: String) {
        val inks = listOf("Oxblood", "Forest green", "Navy", "Plum", "Rust", "Teal", "Pencil grey").map { "$it ink" }
        val sizes = listOf("Small", "Large", "Very large").map { "$it letters" }
        waitUntil("the format is ${on.toList()}") {
            (listOf("Bold", "Italic", "Underline", "Heading", "Bullets") + inks + sizes).filter(::isSelected).toSet() == on.toSet() &&
                isSelected("Black-brown ink") == on.none { it in inks } && isSelected("Normal letters") == on.none { it in sizes }
        }
    }

    /** All that is in the field is brown unless it is written in another ink. */
    private fun RunningApp.showsBlueInNotes() = picture(field("Notes")!!).any { pixel -> Color(pixel).run { blue > red + 40 } }

    private fun RunningApp.chooseInMenu(item: String) {
        rightClickOn(field("Notes")!!)
        clickOn(eventually("the menu has \"$item\"") { text(item) })
    }

    private fun RunningApp.copyInAnotherProgram(words: String) {
        settle()
        clipboard.setContents(StringSelection(words), null)
    }

    private val clipboard get() = Toolkit.getDefaultToolkit().systemClipboard

    private fun clipboardText() = clipboard.getData(DataFlavor.stringFlavor)
}
