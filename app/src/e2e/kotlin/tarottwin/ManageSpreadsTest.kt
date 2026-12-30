package tarottwin

import java.awt.Color
import java.awt.Rectangle
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManageSpreadsTest {
    private val oneCard = "One Card, Starter Spread"
    private val threeCard = "Three Card, Starter Spread"
    private val celticCross = "Celtic Cross, Starter Spread"

    @Test
    fun `a Starter Spread can be looked at but not changed, and its copy can be changed and is kept`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            RunningApp(data).use { app ->
                app.click("Spreads")
                app.click(threeCard)
                waitUntil("the Positions are on the page") { app.shows("Past") && app.shows("What led here, and what you still carry from it.") }
                assertEquals(null, app.field("Name"))
                assertEquals(null, app.button("Add Position"))
                assertEquals(null, app.button("Position 1, Past"), "a Position can be clicked")

                app.click("Make a copy")
                waitUntil("the copy is open") { app.written("Name") == "Three Card copy" }
                app.click("Position 1, Past")
                app.click("Remove")
                waitUntil("the Position is removed") { app.button("Position 1, Present") != null }
            }

            withRunningApp(data) { app ->
                app.click("Spreads")
                app.click("Three Card copy")
                waitUntil("the copy is as it was left") { app.button("Position 2, Future") != null && app.button("Position 3, Future") == null }
                app.click("Spreads")
                app.click(threeCard)
                waitUntil("the Starter Spread is whole") { app.shows("Past") && app.shows("Present") && app.shows("Future") }
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a Reading can be started before any Spread is made`() = withRunningApp { app ->
        app.click("Journal")
        app.click("New Reading")
        app.click(oneCard)

        waitUntil("the Reading is open") { app.button("Position 1, Focus") != null }
    }

    @Test
    fun `a Spread is copied from the list, and deleted only after the person confirms it`() = withRunningApp { app ->
        app.openNewSpread("Two Paths")
        app.click("Spreads")
        waitUntil("the Starter Spreads are first") { app.spreads() == listOf(oneCard, threeCard, celticCross, "Two Paths") }
        assertEquals(listOf("Delete Two Paths"), app.buttons().filter { it.startsWith("Delete") }, "a Starter Spread can be deleted")

        app.click("Copy Two Paths")
        waitUntil("the copy is open") { app.written("Name") == "Two Paths copy" }
        app.click("Spreads")
        app.click("Delete Two Paths")
        waitUntil("the app asks first") { app.shows("Delete “Two Paths”?") }
        app.click("Keep it")
        val delete = eventually("the Spread is still there") { app.button("Delete Two Paths") }
        repeat(2) { app.clickOn(delete) }
        app.settle()
        assertTrue("Two Paths" in app.spreads(), "a double click deleted the Spread")

        app.click("Delete Two Paths")
        app.click("Delete it")
        waitUntil("only the copy is left") { app.spreads() == listOf(oneCard, threeCard, celticCross, "Two Paths copy") }
    }

    @Test
    fun `a double click on the button that deletes a Spread does nothing to the next one`() = withRunningApp { app ->
        for (name in listOf("Two Paths", "Two Paths again")) app.openNewSpread(name)
        app.click("Spreads")
        app.click("Delete Two Paths")
        app.click("Delete it", times = 2)
        app.settle()

        assertEquals(listOf(oneCard, threeCard, celticCross, "Two Paths again"), app.spreads())
        app.click("Copy Two Paths again")
        waitUntil("the next one can be copied after all") { app.written("Name") == "Two Paths again copy" }
    }

    @Test
    fun `the list shows a small picture of each layout`() = withRunningApp { app ->
        app.openNewSpread("Turned")
        app.click("Add Position")
        app.click("Quarter turn")
        app.openNewSpread("Year Ahead")
        app.click("Spreads")
        app.settle()

        fun picture(line: String) = app.drawnAtLeftOf(app.button(line)!!)
        assertEquals(null, picture("Year Ahead"), "a Spread without Positions has a picture")
        val (one, turned, three, cross) = listOf(oneCard, "Turned", threeCard, celticCross).map { picture(it)!! }
        assertTrue(one.height > one.width, "One Card is drawn as $one")
        assertEquals(one.height to one.width, turned.width to turned.height, "a turned Position is not drawn turned")
        assertTrue(three.width > one.width * 3 && three.height < three.width, "Three Card is drawn as $three")
        assertTrue(cross.height > cross.width && cross.width > one.width * 2, "the Celtic Cross is drawn as $cross")
    }

    /** The lines of the list, from top to bottom. */
    private fun RunningApp.spreads() = buttons().filter { it in listOf(oneCard, threeCard, celticCross) || it.startsWith("Two Paths") }

    /** What the picture on a line covers, measured from the line's corner, or null if nothing is drawn there. The picture and the space before it are 80 wide. */
    private fun RunningApp.drawnAtLeftOf(line: Rectangle): Rectangle? {
        val width = 82
        // The outlines are much darker than the paper, whose red, green and blue are together about 600.
        val dark = picture(Rectangle(line.x, line.y, width, line.height)).withIndex().filter { (_, color) -> Color(color).run { red + green + blue } < 450 }
        val (across, down) = dark.map { it.index % width } to dark.map { it.index / width }
        return if (dark.isEmpty()) null else Rectangle(across.min(), down.min(), across.max() - across.min() + 1, down.max() - down.min() + 1)
    }
}
