package tarottwin.shell

import java.awt.Toolkit
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_INT

/**
 * Whether the computer is set to reduce motion. Compose does not say, so this asks the system itself.
 * A system that gives no answer counts as not set.
 */
fun computerReducesMotion(): Boolean = runCatching {
    if (System.getProperty("os.name").startsWith("Windows")) windowsReducesMotion() else linuxReducesMotion()
}.getOrDefault(false)

/** Windows 11: Settings > Accessibility > Visual effects > Animation effects. */
private fun windowsReducesMotion(): Boolean = Arena.ofConfined().use { memory ->
    val systemParametersInfo = Linker.nativeLinker().downcallHandle(
        SymbolLookup.libraryLookup("user32", memory).findOrThrow("SystemParametersInfoW"),
        FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, JAVA_INT),
    )
    val getClientAreaAnimation = 0x1042
    val animates = memory.allocate(JAVA_INT)
    val answered = systemParametersInfo.invokeWithArguments(getClientAreaAnimation, 0, animates, 0) as Int
    answered != 0 && animates.get(JAVA_INT, 0) == 0
}

/** GNOME: Settings > Accessibility > Seeing > Reduced Motion. KDE: System Settings > Animations, at "Instant". */
private fun linuxReducesMotion() = portalReducesMotion() || !gtkAnimates()

/**
 * Asks the desktop portal, where GNOME and KDE both publish the setting. Its answer is "v u 1" for
 * yes. The question goes over D-Bus, which stays inside the computer; busctl is part of systemd.
 */
private fun portalReducesMotion(): Boolean {
    val question = listOf(
        "busctl", "--user", "--timeout=2", "call",
        "org.freedesktop.portal.Desktop", "/org/freedesktop/portal/desktop", "org.freedesktop.portal.Settings",
        "ReadOne", "ss", "org.freedesktop.appearance", "reduced-motion",
    )
    val asking = runCatching { ProcessBuilder(question).redirectError(ProcessBuilder.Redirect.DISCARD).start() }
    return asking.getOrNull()?.inputReader()?.use { it.readText().trim() } == "v u 1"
}

/** Desktops from before the portal had the setting tell their apps to stop animating instead. */
private fun gtkAnimates() = Toolkit.getDefaultToolkit().getDesktopProperty("gnome.Gtk/EnableAnimations") != 0
