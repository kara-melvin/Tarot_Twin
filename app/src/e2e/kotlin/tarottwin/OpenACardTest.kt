package tarottwin

import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OpenACardTest {
    @Test
    fun `the app opens and shows a Card`() = withRunningApp { app ->
        for (name in listOf("Eight of Cups", "Queen of Wands", "The Star")) {
            waitUntil("$name is listed") { app.button(name) != null }
        }

        app.click("The Star")

        waitUntil("its name is shown") { app.text("The Star") != null }
        waitUntil("both Orientations are shown") { app.text("Upright") != null && app.text("Reversed") != null }
        waitUntil("its upright keywords are shown") { app.shows("hope · renewal · quiet trust") }
        waitUntil("its upright paragraph is shown") { app.shows("This card invites you to notice where calm has returned") }
        waitUntil("its reversed keywords are shown") { app.shows("doubt · weariness · guarded hope") }
        waitUntil("its reversed paragraph is shown") { app.shows("look gently at where hope has worn thin") }
    }

    @Test
    fun `only the × closes a Card, and another Card takes its place`() = withRunningApp { app ->
        app.click("Eight of Cups")
        waitUntil("the sheet opens") { app.sheet("Eight of Cups") != null }

        app.press(KeyEvent.VK_ESCAPE)
        app.clickAt(5, 700)
        app.settle()
        assertNotNull(app.sheet("Eight of Cups"), "Escape or the sky closed the sheet")

        app.click("The Star")
        waitUntil("The Star takes its place") { app.sheet("The Star") != null }
        assertNull(app.sheet("Eight of Cups"))

        app.click("Close")
        waitUntil("the sheet is gone") { app.sheet("The Star") == null }
    }

    @Test
    fun `clicking on a sheet does not reach the Card underneath`() = withRunningApp { app ->
        app.click("Queen of Wands")
        waitUntil("the sheet opens") { app.sheet("Queen of Wands") != null }
        app.settle()

        // The sheet covers the right side of the Eight of Cups.
        val covered = app.button("Eight of Cups")!!.intersection(app.sheet("Queen of Wands")!!)
        app.clickOn(covered)
        app.settle()

        assertNull(app.sheet("Eight of Cups"))
        assertNotNull(app.sheet("Queen of Wands"))
    }

    @Test
    fun `an open Card stays in view when the window is made smaller`() = withRunningApp { app ->
        app.click("The Star")
        waitUntil("the sheet opens") { app.sheet("The Star") != null }

        // Narrow enough that The Star moves down to a second row.
        app.resize(600, 700)

        waitUntil("the sheet fits in the window") {
            val sheet = app.sheet("The Star")!!
            app.place.width == 600 && sheet.x >= app.place.x && sheet.maxX <= app.place.maxX
        }
    }
}
