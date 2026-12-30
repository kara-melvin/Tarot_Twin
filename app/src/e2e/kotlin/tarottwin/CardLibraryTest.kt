package tarottwin

import tarottwin.core.bundledContent
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardLibraryTest {
    private val find = "Find a Card by name or keyword"

    @Test
    fun `the Cards are grouped in deck order, and searched by name and by keyword`() = withRunningApp { app ->
        app.openCardLibrary()
        assertEquals(listOf("The Star", "Queen of Wands", "Eight of Cups"), app.cards())
        for (part in listOf("Major Arcana", "Wands", "Cups")) assertNotNull(app.text(part), "$part has no heading")

        app.write(find, "eight")
        waitUntil("only the Card with this name is there") { app.cards() == listOf("Eight of Cups") }
        assertNull(app.text("Wands"), "an empty part of the deck has a heading")

        app.control(KeyEvent.VK_A)
        app.type("openness")
        waitUntil("only the Card with this keyword is there") { app.cards() == listOf("The Star") }

        app.type(" mountain")
        waitUntil("the page says that nothing was found") { app.shows("No Card has this") }
    }

    @Test
    fun `the person steps through the deck without moving the mouse`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("The Star")
        app.settle()

        val next = app.button("Next Card")!!
        app.clickOn(next)
        waitUntil("the second Card is open") { app.sheet("Queen of Wands") != null && app.sheet("The Star") == null }
        app.clickOn(next)
        waitUntil("the third Card is open") { app.sheet("Eight of Cups") != null }
        app.clickOn(next)
        app.settle()
        assertNotNull(app.sheet("Eight of Cups"), "there is a Card after the last")

        app.click("Previous Card")
        waitUntil("the second Card is open again") { app.sheet("Queen of Wands") != null }
        app.click("Close")
        waitUntil("the sheet is gone") { app.sheet("Queen of Wands") == null }
    }

    @Test
    fun `closing the sheet leads to the Card the person stepped to`() = RunningApp(content = bundledContent()).use { app ->
        app.openCardLibrary()
        app.openCard("The Fool")
        app.settle()
        val next = app.button("Next Card")!!
        // The Star is the eighteenth Card.
        repeat(17) {
            fun shown() = app.names().find { it.startsWith("The artwork of ") }
            val before = shown()
            app.clickOn(next)
            waitUntil("the Card after $before is open") { shown().let { it != null && it != before } }
        }
        assertNotNull(app.sheet("The Star"))

        app.click("Close")

        waitUntil("the Card is in sight") { app.sheet("The Star") == null && app.place.contains(app.button("The Star")!!) }
    }

    @Test
    fun `an open sheet stays where it is while its Card is among those searched for`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("The Star")
        app.settle()
        app.click("Next Card")
        waitUntil("the second Card is open") { app.sheet("Queen of Wands") != null }
        app.scrollUpUntilInSight("Correspondences")
        val sheet = app.sheet("Queen of Wands")!!

        // It is in the names of both.
        app.write(find, "a")
        app.settle()
        assertEquals(sheet, app.sheet("Queen of Wands"))

        app.type("mountain")
        waitUntil("the sheet is gone with its Card") { app.sheet("Queen of Wands") == null }
    }

    @Test
    fun `a Correspondence in a Lens leads to its page, and from there back to the Card or on to another`() = withRunningApp { app ->
        app.openCardLibrary()
        app.openCard("The Star")
        app.settle()
        app.follow("Eight, number", "Numerology", from = "The Star")

        waitUntil("its page is shown") { app.text("Number") != null && app.sheet("The Star") == null }
        assertTrue(app.shows(EIGHT), "its Interpretation")
        assertEquals(listOf("The Star", "Eight of Cups"), app.cards())

        // This Card has the Correspondence whose page this is.
        app.openCard("The Star")
        app.settle()
        app.scrollUntilInSight("Eight, number", over = app.sheet("The Star")!!)
        app.click("Eight, number")
        waitUntil("the sheet is gone from the page") { app.sheet("The Star") == null && app.text("Number") != null }
        app.settle()

        app.openCard("Eight of Cups")
        app.settle()
        app.follow("Cups, suit", "Suit & Element", from = "Eight of Cups")
        waitUntil("the page of the other one is shown") { app.text("Suit") != null }
        assertEquals(listOf("Eight of Cups"), app.cards())

        app.click("Back")
        waitUntil("the Card is open on the first page") { app.text("Number") != null && app.sheet("Eight of Cups") != null }
        // The page scrolls to the sheet, and Back is above it.
        app.settle()
        app.scrollUpUntilInSight("Back")
        app.click("Back")
        waitUntil("the first Card is open in the Card Library") { app.field(find) != null && app.sheet("The Star") != null }
    }

    @Test
    fun `the Correspondences are browsed by kind`() = withRunningApp { app ->
        app.openCardLibrary()
        app.click("Correspondences")
        waitUntil("every kind is there") {
            listOf("Numbers", "Colors", "Symbols", "Suits", "Elements", "Planets", "Signs").all { app.text(it) != null }
        }

        app.click("Eight, number")
        waitUntil("its page is shown") { app.shows(EIGHT) }

        app.click("Back")
        app.click("Cards")
        waitUntil("the Cards are back") { app.cards().size == 3 }
    }

    @Test
    fun `a Correspondence of a placed Card leads to its page and back to the Reading`() = withRunningApp { app ->
        app.startReading("Stay", "Go")
        app.placeCard("Position 1, Stay", "The Star")
        app.click("Position 1, Stay. The Star, upright")
        app.settle()
        app.follow("Eight, number", "Numerology", from = "The Star")
        waitUntil("its page is shown") { app.text("Number") != null && app.field("Notes") == null }

        app.click("Back")

        waitUntil("the Reading is as it was left") { app.field("Notes") != null && app.sheet("The Star") != null }
    }

    /** The Cards on the sky, in the order in which they are read. */
    private fun RunningApp.cards() = buttons().filter { it in listOf("Eight of Cups", "Queen of Wands", "The Star") }

    /** Expands a [lens] on the open sheet of a Card, and clicks a Correspondence in it. */
    private fun RunningApp.follow(correspondence: String, lens: String, from: String) {
        scrollUntilInSight(lens, over = sheet(from)!!)
        click(lens)
        waitUntil("$correspondence is there") { button(correspondence) != null }
        scrollUntilInSight(correspondence, over = sheet(from)!!)
        click(correspondence)
    }

    private companion object {
        const val EIGHT = "Eight is a stage where one thing is complete in itself"
    }
}
