package tarottwin

import tarottwin.core.bundledContent
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val UPRIGHT_KEYWORDS = "openness · generosity · hope"
private const val REVERSED_KEYWORDS = "guardedness · weariness · faint hope"

class ReadAPlacedCardTest {
    @Test
    fun `a placed Card opens its Lenses, read in its Position and its Orientation`() = withRunningApp { app ->
        app.startReading("Stay", meaning = "What holds me here")
        app.placeCard("Position 1, Stay", "The Star", reversed = true)

        app.click("Position 1, Stay. The Star, reversed")

        waitUntil("the sheet opens") { app.sheet("The Star") != null }
        assertNull(app.field(FIND), "the card picker opened")
        assertNotNull(app.text("Position 1, Stay"))
        assertNotNull(app.text("What holds me here"))
        assertNotNull(app.text("The Star reversed"))
        app.settle()
        assertTrue(app.artwork("The Star")!!.width >= 300, "the artwork is not large")
        // The other Orientation is collapsed under the Core Meaning.
        assertEquals(listOf("Core Meaning", "Upright", "Numerology", "Colors", "Symbols", "Astrology", "Fool's Journey"), app.lenses())
        assertTrue(app.shows(REVERSED_KEYWORDS))
        assertTrue(!app.shows(UPRIGHT_KEYWORDS), "the meaning of the other Orientation is shown too")

        app.scrollUntilInSight("Upright", over = app.sheet("The Star")!!)
        app.click("Upright")
        waitUntil("the other Orientation can be glanced at") { app.shows(UPRIGHT_KEYWORDS) }
        assertTrue(app.shows(REVERSED_KEYWORDS))
    }

    @Test
    fun `only the × closes a placed Card's sheet, and another placed Card takes its place`() = withRunningApp { app ->
        app.startReading("Stay", "Go", "Return", "Rest", "Begin")
        app.placeCard("Position 1, Stay", "The Star")
        app.placeCard("Position 5, Begin", "Eight of Cups")
        app.click("Position 1, Stay. The Star, upright")
        waitUntil("the sheet opens") { app.sheet("The Star") != null }

        app.press(KeyEvent.VK_ESCAPE)
        app.clickAt(5, 700)
        app.settle()
        assertNotNull(app.sheet("The Star"), "Escape or the sky closed the sheet")

        app.click("Position 5, Begin. Eight of Cups, upright")
        waitUntil("the sheet is about the other Card") { app.sheet("Eight of Cups") != null && app.sheet("The Star") == null }
        assertNotNull(app.text("Position 5, Begin"))

        app.click("Close")
        waitUntil("the sheet is gone") { app.sheet("Eight of Cups") == null }
        assertNotNull(app.button("Position 5, Begin. Eight of Cups, upright"), "the Card is gone too")
    }

    @Test
    fun `a Card at the bottom of the canvas opens a sheet that is whole and in sight, with the full deck and in a low window`() =
        RunningApp(content = bundledContent()).use { app ->
            app.startReadingOfOneCard(down = 900)
            app.placeCard("Position 1", "Knight of Pentacles")
            val card = "Position 1. Knight of Pentacles, upright"
            app.scrollUntilInSight(card, over = app.place)
            app.click(card)
            app.waitForWholeSheet("Knight of Pentacles")
            assertTrue(app.sheet("Knight of Pentacles")!!.intersects(app.button(card)!!), "the sheet does not lie over its Card")

            app.resize(1360, 600)

            app.click("Close")
            waitUntil("the sheet is gone") { app.sheet("Knight of Pentacles") == null }
            app.scrollUntilInSight(card, over = app.place)
            app.click(card)
            app.waitForWholeSheet("Knight of Pentacles")
        }

    @Test
    fun `an open sheet stays whole and in sight when the window is made lower`() = withRunningApp { app ->
        app.startReadingOfOneCard(down = 0)
        app.placeCard("Position 1", "The Star")
        app.click("Position 1. The Star, upright")
        app.waitForWholeSheet("The Star")

        app.resize(1360, 600)

        app.waitForWholeSheet("The Star")
    }

    @Test
    fun `the sheet of a Card at the left edge stays within the page`() = withRunningApp { app ->
        app.startReading("Stay", "Go")
        app.placeCard("Position 1, Stay", "The Star")
        // As wide as the canvas has when the Notes are beside it in a window of the usual size.
        app.resize(936, 900)
        app.click("Position 1, Stay. The Star, upright")
        val sheet = eventually("the sheet opens") { app.sheet("The Star") }
        assertTrue(sheet.x >= app.place.x + 40 && sheet.maxX <= app.place.maxX - 40, "the sheet reaches into the margin of the page")
    }

    @Test
    fun `Change Card leads to the card picker, and a click on the Card leads back`() = withRunningApp { app ->
        app.startReading("Stay", "Go")
        app.placeCard("Position 1, Stay", "The Star")
        app.click("Position 1, Stay. The Star, upright")

        app.click("Change Card")
        waitUntil("the picker takes the place of the sheet") { app.isTypingIn(FIND) && app.sheet("The Star") == null }
        assertTrue(app.isSelected("The Star"))

        app.click("Position 1, Stay. The Star, upright")
        waitUntil("the Card can be read again") { app.sheet("The Star") != null && app.field(FIND) == null }
    }

    /** The sheet must be large enough to read, too. */
    private fun RunningApp.waitForWholeSheet(card: String) {
        waitUntil("the whole sheet is in sight") { sheet(card)?.let { it.height > 300 && place.contains(it) } == true }
        settle()
        assertTrue(place.contains(sheet(card)!!), "the sheet did not stay in sight")
    }
}
