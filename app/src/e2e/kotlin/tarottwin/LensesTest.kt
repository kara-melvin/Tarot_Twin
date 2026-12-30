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
        app.openCardLibrary()
        app.openLenses("The Star")
        assertEquals(
            listOf("Core Meaning", "Numerology", "Colors", "Symbols", "Astrology", "Fool's Journey"),
            app.lenses(),
        )
        app.click("Fool's Journey")
        waitUntil("its place in the Fool's Journey is shown") { app.shows("the whole night can come in") }

        app.openCard("Eight of Cups")
        assertEquals("Suit & Element", app.lenses()[1])
        assertFalse("Fool's Journey" in app.lenses())
    }

    @Test
    fun `a Correspondence in a Lens shows its shared Interpretation and the Card's own line`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openLenses("The Star")

        app.click("Colors")
        waitUntil("its name is shown") { app.button("Blue, color") != null }
        assertTrue(app.shows("It asks what you are being true to."), "the Interpretation")
        assertTrue(app.shows("Whichever way you look in this scene, it stays the same"), "the Card's own line")
    }

    @Test
    fun `the Lenses scroll under the Card's name`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openLenses("The Star")
        app.expandLenses()
        app.settle()
        val sheet = app.sheet("The Star")!!
        val name = app.text("The Star")!!
        val lens = app.button("Numerology")!!

        app.scrollDown(over = sheet)

        waitUntil("the Lenses move up") { app.button("Numerology")!!.y < lens.y }
        assertEquals(name, app.text("The Star"))
    }

    @Test
    fun `a long sheet grows and shrinks with the window, and fits in it`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openLenses("The Star")
        app.expandLenses()

        val heights = listOf(600, 900, 1050).map { height ->
            app.resize(1360, height)
            app.settle()
            val sheet = app.sheet("The Star")!!
            assertTrue(sheet.maxY < app.place.maxY, "the sheet ends below a window $height high")
            sheet.height
        }

        assertTrue(heights[0] < heights[1] && heights[1] < heights[2], "the sheet's heights were $heights")
    }

    @Test
    fun `a Lens can be collapsed and expanded, and stays as it was left`() {
        val folder = createTempDirectory("tarot-twin-e2e-")
        try {
            withRunningApp(folder) { app ->
                app.openCardLibrary()
                // Not scrolled to the last Lens: that can move Core Meaning under the Card's name, out of a click's reach.
                app.openCard("The Star")
                app.settle()
                waitUntil("only Core Meaning is expanded at first") { app.lenses() - app.collapsedLenses() == listOf("Core Meaning") }
                assertTrue(app.shows("openness · generosity · hope"))

                app.click("Core Meaning")
                waitUntil("it is collapsed") { !app.shows("openness · generosity · hope") }
                assertTrue("Core Meaning" in app.lenses(), "its name is still there")

                app.click("Core Meaning")
                waitUntil("it is expanded again") { app.shows("openness · generosity · hope") }

                app.click("Core Meaning")
                app.click("Numerology")
                app.openCard("Eight of Cups")
                app.settle()
                assertEquals(listOf("Numerology"), app.lenses() - app.collapsedLenses(), "on another Card")
            }
            withRunningApp(folder) { app ->
                app.openCardLibrary()
                app.openCard("The Star")
                app.settle()
                assertEquals(listOf("Numerology"), app.lenses() - app.collapsedLenses(), "after opening the app again")
            }
        } finally {
            folder.toFile().deleteRecursively()
        }
    }

    /** Expands enough Lenses of The Star that its sheet has to scroll. */
    private fun RunningApp.expandLenses() {
        for (lens in listOf("Symbols", "Colors", "Numerology")) click(lens)
        waitUntil("the Lenses are expanded") { collapsedLenses().size == 2 }
    }
}
