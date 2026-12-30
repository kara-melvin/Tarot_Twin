package tarottwin

import tarottwin.core.bundledContent
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenACardTest {
    @Test
    fun `the app opens and shows a Card`() = withRunningApp { app ->
        app.openCardLibrary()
        for (name in listOf("Eight of Cups", "Queen of Wands", "The Star")) {
            waitUntil("$name is listed") { app.button(name) != null }
        }

        app.click("The Star")

        waitUntil("its name is shown") { app.text("The Star") != null }
        waitUntil("both Orientations are shown") { app.text("Upright") != null && app.text("Reversed") != null }
        waitUntil("its upright keywords are shown") { app.shows("openness · generosity · hope") }
        waitUntil("its upright paragraph is shown") { app.shows("notice where you feel safe enough to be seen as you are") }
        waitUntil("its reversed keywords are shown") { app.shows("guardedness · weariness · faint hope") }
        waitUntil("its reversed paragraph is shown") { app.shows("notice what you have been keeping covered") }
    }

    @Test
    fun `with every written Card there, one further down can be scrolled to and opened`() = RunningApp(content = bundledContent()).use { app ->
        app.openCardLibrary()
        assertTrue(app.button("The Moon")!!.y > app.place.maxY, "The Moon is in sight without scrolling")

        waitUntil("the whole Card is in sight") {
            app.scrollDown(over = app.place)
            app.button("The Moon")!!.maxY < app.place.maxY
        }
        app.settle()
        app.openCard("The Moon")
        app.settle()

        val sheet = app.sheet("The Moon")!!
        assertTrue(sheet.y >= app.place.y && sheet.y < app.place.maxY - 200, "the top of the sheet is in sight")
    }

    @Test
    fun `only the × closes a Card, and another Card takes its place`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("Eight of Cups")

        app.press(KeyEvent.VK_ESCAPE)
        app.clickAt(5, 700)
        app.settle()
        assertNotNull(app.sheet("Eight of Cups"), "Escape or the sky closed the sheet")

        app.openCard("The Star")
        assertNull(app.sheet("Eight of Cups"))

        app.click("Close")
        waitUntil("the sheet is gone") { app.sheet("The Star") == null }
    }

    @Test
    fun `clicking on a sheet does not reach the Card underneath`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("Queen of Wands")
        app.settle()

        // The sheet covers the left side of the Eight of Cups.
        val covered = app.button("Eight of Cups")!!.intersection(app.sheet("Queen of Wands")!!)
        app.clickOn(covered)
        app.settle()

        assertNull(app.sheet("Eight of Cups"))
        assertNotNull(app.sheet("Queen of Wands"))
    }

    @Test
    fun `an open Card stays within the sides of the window when the window is made smaller`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("The Star")

        // Narrow enough that the Cards no longer fit beside each other.
        app.resize(600, 700)

        waitUntil("the sheet fits in the window") {
            val sheet = app.sheet("The Star")!!
            app.place.width == 600 && sheet.x >= app.place.x && sheet.maxX <= app.place.maxX
        }
    }
}
