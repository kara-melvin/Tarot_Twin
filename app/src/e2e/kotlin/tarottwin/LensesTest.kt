package tarottwin

import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Lenses on a Card's sheet. */
class LensesTest {
    @Test
    fun `a Card shows every Lens that applies to it, in order, and no other`() = withRunningApp { app ->
        app.openCard("The Star")
        assertEquals(
            listOf("Core Meaning", "Numerology", "Colors", "Symbols", "Astrology", "Fool's Journey", "Reflection Questions"),
            app.lenses(),
        )
        assertTrue(app.shows("hope returns without needing proof"), "its place in the Fool's Journey")
        assertTrue(app.shows("What would you pour yourself into if you trusted there was enough?"), "a Reflection Question")

        app.openCard("Eight of Cups")
        assertEquals("Suit & Element", app.lenses()[1])
        assertFalse("Fool's Journey" in app.lenses())
    }

    @Test
    fun `a Correspondence in a Lens shows its shared Interpretation and the Card's own line`() = withRunningApp { app ->
        app.openCard("The Star")

        waitUntil("its name is shown") { app.text("Blue") != null }
        assertTrue(app.shows("It asks what lies beneath the surface."), "the Interpretation")
        assertTrue(app.shows("what is above and what is within mirror each other"), "the Card's own line")
    }

    @Test
    fun `the Lenses scroll under the Card's name`() = withRunningApp { app ->
        val sheet = app.openCard("The Star")
        app.settle()
        val name = app.text("The Star")!!
        val lens = app.button("Numerology")!!

        app.scrollDown(over = sheet)

        waitUntil("the Lenses move up") { app.button("Numerology")!!.y < lens.y }
        assertEquals(name, app.text("The Star"))
    }

    @Test
    fun `a Lens can be collapsed and expanded, and stays as it was left`() {
        val folder = createTempDirectory("tarot-twin-e2e-")
        try {
            withRunningApp(folder) { app ->
                app.openCard("The Star")
                waitUntil("it is expanded at first") { app.shows("hope · renewal · quiet trust") }

                app.click("Core Meaning")
                waitUntil("it is collapsed") { !app.shows("hope · renewal · quiet trust") }
                assertTrue("Core Meaning" in app.lenses(), "its name is still there")

                app.click("Core Meaning")
                waitUntil("it is expanded again") { app.shows("hope · renewal · quiet trust") }

                app.click("Core Meaning")
                app.openCard("Eight of Cups")
                app.settle()
                assertEquals(listOf("Core Meaning"), app.collapsedLenses(), "on another Card")
            }
            withRunningApp(folder) { app ->
                app.openCard("The Star")
                app.settle()
                assertEquals(listOf("Core Meaning"), app.collapsedLenses(), "after opening the app again")
            }
        } finally {
            folder.toFile().deleteRecursively()
        }
    }
}
