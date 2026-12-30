package tarottwin

import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsTest {
    @Test
    fun `settings show the version of the installed app, and who made the artwork`() {
        // What the installed app is started with.
        System.setProperty("jpackage.app-version", "1.2.3")
        try {
            withRunningApp { app ->
                app.click("Settings")

                waitUntil("the version is shown") { app.shows("Version 1.2.3") }
                for (name in listOf("Pamela Colman Smith", "Arthur Edward Waite", "Holly Voley", "Internet Sacred Text Archive")) {
                    assertTrue(app.shows(name), "$name is not credited")
                }
            }
        } finally {
            System.clearProperty("jpackage.app-version")
        }
    }

    @Test
    fun `the stars can be stopped, at once and until they are let go`() {
        val data = createTempDirectory("tarot-twin-e2e-")
        try {
            RunningApp(data, reducesMotion = { false }).use { app ->
                assertTrue(app.isMoving())
                app.click("Settings")
                app.tick("Stop the stars")
                waitUntil("it is ticked") { app.isTicked("Stop the stars") }
                assertFalse(app.isMoving())
            }

            RunningApp(data, reducesMotion = { false }).use { app ->
                assertFalse(app.isMoving(), "the stars drift again after the app was closed")
                app.click("Settings")
                waitUntil("it is still ticked") { app.isTicked("Stop the stars") }
                app.tick("Stop the stars")
                waitUntil("it is no longer ticked") { !app.isTicked("Stop the stars") }
                assertTrue(app.isMoving())
            }
        } finally {
            data.toFile().deleteRecursively()
        }
    }

    @Test
    fun `when the computer is set to reduce motion, the stars stand still whatever the setting says`() {
        RunningApp(reducesMotion = { true }).use { app ->
            app.click("Settings")
            waitUntil("settings say why the stars stand still") { app.shows("Your computer is set to reduce motion") }
            assertFalse(app.isTicked("Stop the stars"))
            assertFalse(app.isMoving())

            app.tick("Stop the stars")
            waitUntil("it is ticked") { app.isTicked("Stop the stars") }
            assertFalse(app.isMoving())
        }
    }
}
