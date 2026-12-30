package tarottwin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** All motion stops when the computer is set to reduce it (#18). */
class ReduceMotionTest {
    private var computerReducesMotion = false

    private fun withApp(use: (RunningApp) -> Unit) = RunningApp(reducesMotion = { computerReducesMotion }).use(use)

    @Test
    fun `the stars drift`() = withApp { app ->
        assertTrue(app.isMoving())
    }

    @Test
    fun `nothing moves when the computer is set to reduce motion`() {
        computerReducesMotion = true
        withApp { app ->
            assertFalse(app.isMoving())
            app.openCardLibrary()
            val opened = app.openCard("The Star")
            app.settle()
            // The page may have jumped to it in between.
            assertEquals(app.sheet("The Star")!!.size, opened.size, "the sheet was still growing")
            assertFalse(app.isMoving())
        }
    }

    @Test
    fun `the page jumps to an open sheet, and does not glide, when the computer is set to reduce motion`() {
        computerReducesMotion = true
        withApp { app ->
            app.startReadingOfOneCard(down = 0)
            app.placeCard("Position 1", "The Star")
            val card = "Position 1. The Star, upright"
            // So low that the page has to scroll before the whole sheet is in sight.
            app.resize(1360, 600)
            app.click(card)

            val places = mutableListOf<Int>()
            waitUntil("the sheet has been there for a while") {
                app.sheet("The Star")?.let { places += it.y }
                places.size > 20
            }
            assertTrue(places.distinct().size <= 2, "the page glided: $places")
        }
    }

    @Test
    fun `a change to the setting is followed when the person comes back to the app`() = withApp { app ->
        assertTrue(app.isMoving())

        app.whileAnotherWindowIsUsed { computerReducesMotion = true }

        waitUntil("the stars stand still") { !app.isMoving() }
    }
}
