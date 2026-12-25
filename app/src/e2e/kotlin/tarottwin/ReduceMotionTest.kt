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
            val opened = app.openCard("The Star")
            app.settle()
            assertEquals(app.sheet("The Star"), opened, "the sheet was still growing")
            assertFalse(app.isMoving())
        }
    }

    @Test
    fun `a change to the setting is followed when the person comes back to the app`() = withApp { app ->
        assertTrue(app.isMoving())

        app.whileAnotherWindowIsUsed { computerReducesMotion = true }

        waitUntil("the stars stand still") { !app.isMoving() }
    }
}
