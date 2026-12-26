package tarottwin

import java.awt.event.KeyEvent
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.hours

class KeepASpreadTest {
    @Test
    fun `a new Spread is there, exactly as it was left, after the app is closed and opened again`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            // This app never saves by itself in time, so what it keeps was saved on closing.
            RunningApp(data, saveDelay = 1.hours).use { app ->
                app.click("Spreads")
                app.click("New Spread")
                waitUntil("the name can be typed at once") { app.isTypingIn("Name") }
                app.type("Year Ahead")
                app.clickOn(app.field("Description")!!)
                waitUntil("the description can be typed") { app.isTypingIn("Description") }
                app.type("Twelve cards.\nOne a month")
            }

            withRunningApp(data) { app ->
                app.click("Spreads")
                app.click("Year Ahead")
                waitUntil("the Spread is open") { app.field("Name") != null }
                assertEquals("Year Ahead", app.written("Name"))
                assertEquals("Twelve cards.\nOne a month", app.written("Description"))
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a renamed Spread is listed under its new name`() = withRunningApp { app ->
        app.click("Spreads")
        app.click("New Spread")
        waitUntil("the name can be typed at once") { app.isTypingIn("Name") }
        app.type("One Card")

        app.click("Spreads")
        app.click("One Card")
        waitUntil("the Spread is open") { app.field("Name") != null }
        app.clickOn(app.field("Name")!!)
        app.press(KeyEvent.VK_END)
        app.type(" a day")
        app.click("Spreads")

        waitUntil("the new name is listed") { app.button("One Card a day") != null }
        assertEquals(null, app.button("One Card"))
    }

    @Test
    fun `the app does not close on changes it cannot save, unless the person says so`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        RunningApp(data).use { app ->
            app.click("Spreads")
            data.toFile().deleteRecursively()
            app.click("New Spread")
            waitUntil("the Spread is open") { app.field("Name") != null }

            app.askToCloseUnsaved()
            app.click("Keep the app open")
            app.settle()
            assertNotNull(app.field("Name"), "the app closed")

            app.askToCloseUnsaved()
            app.click("Close without saving")
            waitUntil("the app is closed") { app.isClosed }
        }
    }

    @Test
    fun `the menu goes back to the Cards`() = withRunningApp { app ->
        app.click("Spreads")
        waitUntil("the Cards are gone") { app.button("The Star") == null }

        app.click("Card Library")

        waitUntil("the Cards are back") { app.button("The Star") != null }
    }
}
