package tarottwin.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tarottwin.core.Core
import tarottwin.core.bundledContent
import tarottwin.screens.App
import tarottwin.screens.Colors
import java.awt.Dimension
import java.io.IOException
import javax.swing.JOptionPane
import kotlin.system.exitProcess

/** Opens the app's window, and returns once the person has closed it. */
fun runApp(core: Core, reducesMotion: () -> Boolean = ::computerReducesMotion) = application(exitProcessOnExit = false) {
    Window({ if (saved(core) || wantsToCloseAnyway()) exitApplication() }, rememberWindowState(size = DpSize(1360.dp, 900.dp)), title = "Tarot Twin") {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(800, 600)
            // So that no white shows while the window opens or is made larger.
            window.background = java.awt.Color(Colors.sky.toArgb())
        }
        App(core, followed(reducesMotion), installedVersion())
    }
}

/** The version of the installed app, which its installer wrote down. Null if the app was not installed, as under Gradle. */
private fun installedVersion(): String? = System.getProperty("jpackage.app-version")

/** Saves what the person changed last. False if that is impossible, for example because the disk is full. */
private fun saved(core: Core): Boolean = try {
    core.save()
    true
} catch (_: IOException) {
    false
}

private fun wantsToCloseAnyway(): Boolean {
    val answers = arrayOf("Keep the app open", "Close without saving")
    val answer = JOptionPane.showOptionDialog(
        null,
        "Your latest changes could not be saved. The disk may be full.\nWhile the app is open, it keeps trying.",
        "Tarot Twin", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, answers, answers.first(),
    )
    return answer == 1
}

/**
 * The computer's reduce-motion setting. It is asked for again whenever the person leaves the window or
 * comes back to it, because in between they may have changed it. Nothing moves until the first answer.
 */
@Composable
private fun followed(reducesMotion: () -> Boolean): Boolean {
    val inUse = LocalWindowInfo.current.isWindowFocused
    val reduceMotion by produceState(initialValue = true, inUse) {
        value = withContext(Dispatchers.IO) { reducesMotion() }
    }
    return reduceMotion
}

fun main() {
    runApp(Core(dataFolder(), bundledContent()))
    // Threads that Compose or Java left behind must not keep the closed app running.
    exitProcess(0)
}
