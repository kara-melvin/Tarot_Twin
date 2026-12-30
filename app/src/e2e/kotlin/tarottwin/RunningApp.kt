package tarottwin

import tarottwin.core.Content
import tarottwin.core.Core
import tarottwin.shell.computerReducesMotion
import tarottwin.shell.runApp
import java.awt.Color
import java.awt.Dialog
import java.awt.EventQueue
import java.awt.Frame
import java.awt.Point
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Window
import java.awt.event.InputEvent.BUTTON1_DOWN_MASK
import java.awt.event.InputEvent.BUTTON3_DOWN_MASK
import java.awt.event.KeyEvent
import java.awt.event.WindowEvent
import java.nio.file.Path
import java.time.LocalDateTime
import javax.accessibility.Accessible
import javax.accessibility.AccessibleRole
import javax.accessibility.AccessibleState
import javax.accessibility.AccessibleStateSet
import javax.accessibility.AccessibleText
import kotlin.concurrent.thread
import kotlin.io.path.createTempDirectory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** What the card picker calls the place where part of a name is typed. */
const val FIND = "Find a Card by name"

/**
 * The real app, open on the screen. Unless it is given a [dataFolder], it has an empty one of its own,
 * which it deletes on closing. A test finds things in it the way a screen reader does, by what they are
 * and what they say, and uses them with the real mouse and keyboard. It has only [threeCards], unless it is
 * given other [content].
 */
class RunningApp(
    private val dataFolder: Path? = null,
    reducesMotion: () -> Boolean = ::computerReducesMotion,
    saveDelay: Duration = 500.milliseconds,
    now: () -> LocalDateTime = LocalDateTime::now,
    content: Content = threeCards,
) : AutoCloseable {
    private val folder = dataFolder ?: createTempDirectory("tarot-twin-e2e-")
    private val app = thread { runApp(Core(folder, content, saveDelay, now), reducesMotion) }
    private val robot = Robot().apply { autoDelay = 10 }
    private val window: Window = eventually("the window opens") { Window.getWindows().find { it.isShowing } }

    init {
        waitUntil("the app is shown") { things().any { it.role == AccessibleRole.PUSH_BUTTON } }
        settle()
        putInPlace(window)
    }

    /**
     * Without a window manager, Java is now and then wrong about where a window opened, and every click would miss.
     * Moving it to a place that is neither the right one nor the wrong one (0, 0) puts that straight.
     */
    private fun putInPlace(window: Window) {
        EventQueue.invokeAndWait { window.setLocation(20, 20) }
        settle()
    }

    fun button(name: String) = find(AccessibleRole.PUSH_BUTTON, name)

    /** The names of all the buttons. */
    fun buttons(): List<String> = things().filter { it.role == AccessibleRole.PUSH_BUTTON }.map { it.name }

    /** The names of everything there is: buttons, texts, fields and pictures. */
    fun names(): Set<String> = things().map { it.name }.filter { it.isNotBlank() }.toSet()

    /** Whether a button is the chosen one of several. */
    fun isSelected(button: String) = thing(AccessibleRole.PUSH_BUTTON, button)?.selected == true

    fun text(words: String) = find(AccessibleRole.LABEL, words)

    /** Whether some text on the screen contains [words]. */
    fun shows(words: String) = texts().any { words in it }

    /** Clicks a button once it stands still, or several [times] in the same place, as in a double click. */
    fun click(button: String, times: Int = 1) = clickOnceStill("button \"$button\"", times) { button(button) }

    /** Ticks what can be ticked, or takes the tick away. */
    fun tick(name: String) = clickOnceStill("box \"$name\"") { find(AccessibleRole.CHECK_BOX, name) }

    fun isTicked(name: String) = thing(AccessibleRole.CHECK_BOX, name)?.ticked == true

    /** Clicks a field, and types in it. */
    fun write(field: String, words: String) {
        startWritingIn(field)
        type(words)
    }

    fun startWritingIn(field: String) {
        clickOnceStill("field \"$field\"") { field(field) }
        waitUntil("the person can type in the field \"$field\"") { isTypingIn(field) }
    }

    private fun clickOnceStill(what: String, times: Int = 1, find: () -> Rectangle?) {
        // A sheet that has only just begun to grow can seem to stand still for a moment.
        val places = mutableListOf<Rectangle?>()
        val place = eventually("the $what appears and stands still") {
            places += find()
            places.takeLast(6).distinct().singleOrNull().takeIf { places.size >= 6 }
        }
        repeat(times) { clickOn(place) }
    }

    /** Makes a new Spread, which is then open. */
    fun openNewSpread(name: String) {
        click("Spreads")
        click("New Spread")
        waitUntil("the name can be typed at once") { isTypingIn("Name") }
        type(name)
    }

    /**
     * Makes a Spread with a Position of each of these names, one beside the other, and starts a Reading from it.
     * Each Position has the same [meaning].
     */
    fun startReading(vararg positions: String, meaning: String = "") {
        openNewSpread("Two Paths")
        for ((index, name) in positions.withIndex()) {
            click("Add Position")
            waitUntil("the Position's name can be typed at once") { isTypingIn("Name of Position ${index + 1}") }
            type(name)
            if (meaning.isNotEmpty()) {
                write("Meaning", meaning)
            }
        }
        click("Journal")
        click("New Reading")
        click("Two Paths")
        waitUntil("the Reading is open") { button("Position 1, ${positions.first()}") != null }
    }

    /** Makes a Spread with one Position without a name, this far [down] from where a new one is, and starts a Reading from it. */
    fun startReadingOfOneCard(down: Int) {
        openNewSpread("One Card")
        click("Add Position")
        click("Close")
        drag(button("Position 1")!!, right = 0, down)
        click("Journal")
        click("New Reading")
        click("One Card")
        waitUntil("the Reading is open") { button("Position 1") != null }
    }

    /** Places a Card in an empty Position of the open Reading. */
    fun placeCard(position: String, card: String, reversed: Boolean = false) {
        click(position)
        if (reversed) click("Reversed")
        waitUntil("a name can be typed") { isTypingIn(FIND) }
        type(card)
        click(card)
        waitUntil("$card is placed") { button("$position. $card, ${if (reversed) "reversed" else "upright"}") != null }
    }

    /** Opens the Card Library and waits for its Cards. */
    fun openCardLibrary() {
        click("Card Library")
        waitUntil("the Cards are shown") { button("The Star") != null }
    }

    /** Clicks a Card and waits for its sheet. */
    fun openCard(name: String): Rectangle {
        click(name)
        return eventually("the sheet of $name opens") { sheet(name) }
    }

    /** Opens a Card and scrolls past its artwork, until the name of its last Lens can be clicked. */
    fun openLenses(name: String) {
        openCard(name)
        settle()
        waitUntil("the last Lens of $name is in sight") {
            scrollDown(over = sheet(name)!!)
            button(lenses().last())!!.maxY < sheet(name)!!.maxY
        }
        settle()
    }

    fun clickOn(place: Rectangle) = click(place.centerX.toInt(), place.centerY.toInt())

    fun rightClickOn(place: Rectangle) = click(place.centerX.toInt(), place.centerY.toInt(), BUTTON3_DOWN_MASK)

    /** Drags a thing by its middle, the way a hand does: not in one jump. */
    fun drag(place: Rectangle, right: Int, down: Int) {
        val (x, y) = place.centerX.toInt() to place.centerY.toInt()
        robot.mouseMove(x, y)
        robot.mousePress(BUTTON1_DOWN_MASK)
        for (step in 1..20) robot.mouseMove(x + right * step / 20, y + down * step / 20)
        robot.mouseRelease(BUTTON1_DOWN_MASK)
        settle()
    }

    /** Does something while a key is held down. */
    fun holding(key: Int, action: () -> Unit) {
        robot.keyPress(key)
        try {
            action()
        } finally {
            robot.keyRelease(key)
        }
    }

    /** Gives the app time to do something it should not do. Longer than any animation. */
    fun settle() = Thread.sleep(600)

    /** Clicks a place measured from the window's corner. */
    fun clickAt(x: Int, y: Int) = click(window.locationOnScreen.x + x, window.locationOnScreen.y + y)

    fun press(key: Int) {
        robot.keyPress(key)
        robot.keyRelease(key)
    }

    /** Presses a key together with Ctrl. */
    fun control(key: Int) = holding(KeyEvent.VK_CONTROL) { press(key) }

    /** Types letters, digits, spaces, full stops and new lines on the real keyboard. */
    fun type(words: String) {
        for (letter in words) {
            if (letter.isUpperCase()) robot.keyPress(KeyEvent.VK_SHIFT)
            press(KeyEvent.getExtendedKeyCodeForChar(letter.code))
            if (letter.isUpperCase()) robot.keyRelease(KeyEvent.VK_SHIFT)
        }
        // Not Robot.waitForIdle: where drawing is slow, the drifting stars never let the app be idle, and it waits for ten seconds.
        Thread.sleep(100)
        EventQueue.invokeAndWait { }
    }

    /** Where the person can write what is called [name]. */
    fun field(name: String) = find(AccessibleRole.TEXT, name)

    fun isTypingIn(field: String) = thing(AccessibleRole.TEXT, field)?.focused == true

    /** What is written in a field, without the invisible characters that begin headings and bullets. */
    fun written(field: String): String? =
        thing(AccessibleRole.TEXT, field)?.written?.filter { it == '\n' || Character.getType(it) != Character.FORMAT.toInt() }

    /** Makes the window another size. Without a window manager, it then loses the keyboard, so what had it is given it back. */
    fun resize(width: Int, height: Int) {
        val hadKeyboard = window.mostRecentFocusOwner
        EventQueue.invokeAndWait {
            window.minimumSize = null
            window.setSize(width, height)
        }
        settle()
        EventQueue.invokeAndWait { hadKeyboard?.requestFocus() }
        waitUntil("the app has the keyboard") { hadKeyboard == null || hadKeyboard.isFocusOwner }
    }

    /** The window's place on the screen. */
    val place: Rectangle get() = Rectangle(window.locationOnScreen, window.size)

    /** The open sheet of a Card. */
    fun sheet(card: String) = find(AccessibleRole.GROUP_BOX, card)

    /** The artwork on the open sheet of a Card. Compose does not tell Java that something is a picture. */
    fun artwork(card: String) = find(AccessibleRole.UNKNOWN, "The artwork of $card")

    fun colorAt(place: Point): Color = robot.getPixelColor(place.x, place.y)

    /** The names of what can be collapsed on the open sheet, from top to bottom: its Lenses and, in a Reading, the other Orientation. */
    fun lenses(): List<String> = things().filter { it.canCollapse }.sortedBy { it.place.y }.map { it.name }

    fun collapsedLenses(): List<String> = things().filter { it.collapsed }.map { it.name }

    /** Turns the mouse wheel. */
    fun scrollDown(over: Rectangle) {
        robot.mouseMove(over.centerX.toInt(), over.centerY.toInt())
        robot.mouseWheel(3)
    }

    /** Turns the mouse wheel until a button is in sight, if it is not yet. */
    fun scrollUntilInSight(button: String, over: Rectangle) {
        waitUntil("the button \"$button\" is in sight") {
            over.contains(button(button)!!) || run {
                scrollDown(over)
                false
            }
        }
        settle()
    }

    /** The same upwards, with the mouse at the edge of the window, where nothing but the page scrolls. */
    fun scrollUpUntilInSight(button: String) {
        robot.mouseMove(place.x + 5, place.centerY.toInt())
        waitUntil("the button \"$button\" is in sight") {
            // The page scrolls away under the menu.
            button(button)!!.y > button("Card Library")!!.maxY || run {
                robot.mouseWheel(-3)
                false
            }
        }
        settle()
    }

    /** Every pixel of the window, or of a [part] of the screen. */
    fun picture(part: Rectangle = place): IntArray = part.let { robot.createScreenCapture(it).getRGB(0, 0, it.width, it.height, null, 0, it.width) }

    fun isMoving(): Boolean {
        val before = picture()
        settle()
        return !before.contentEquals(picture())
    }

    fun whileAnotherWindowIsUsed(action: () -> Unit) {
        val other = Frame("Another window").apply { setBounds(0, 0, 200, 200) }
        EventQueue.invokeAndWait { other.isVisible = true }
        waitUntil("the other window is in use") { other.isFocused }
        action()
        EventQueue.invokeAndWait { other.dispose() }
        EventQueue.invokeAndWait { window.toFront(); window.requestFocus() }
        waitUntil("the app is in use again") { window.isFocused }
    }

    private fun click(x: Int, y: Int, button: Int = BUTTON1_DOWN_MASK) {
        robot.mouseMove(x, y)
        robot.mousePress(button)
        robot.mouseRelease(button)
    }

    /** Closes the window, and waits for the app to ask about what it cannot save. */
    fun askToCloseUnsaved() {
        askToClose()
        putInPlace(eventually("the app asks a question") { Window.getWindows().find { it is Dialog && it.isShowing } })
    }

    /** What the × of the window does. */
    private fun askToClose() = EventQueue.invokeLater { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) }

    val isClosed get() = !app.isAlive

    override fun close() {
        if (!isClosed) askToClose()
        app.join(5_000)
        val closed = isClosed
        // So that a failed test does not leave its windows to the next.
        if (!closed) EventQueue.invokeAndWait { Window.getWindows().forEach { it.dispose() } }
        check(closed) { "The app did not close" }
        if (dataFolder == null) folder.toFile().deleteRecursively()
    }

    private fun texts() = things().filter { it.role == AccessibleRole.LABEL }.map { it.name }

    /** Where it is on the screen, or null if it is not there. */
    private fun find(role: AccessibleRole, name: String): Rectangle? = thing(role, name)?.place

    private fun thing(role: AccessibleRole, name: String) = things().find { it.role == role && it.name == name }

    private class Thing(val role: AccessibleRole, val name: String, val place: Rectangle, private val states: AccessibleStateSet, val written: String?) {
        val focused get() = states.contains(AccessibleState.FOCUSED)
        val selected get() = states.contains(AccessibleState.SELECTED)
        val ticked get() = states.contains(AccessibleState.CHECKED)
        val canCollapse get() = states.contains(AccessibleState.EXPANDABLE)
        val collapsed get() = states.contains(AccessibleState.COLLAPSED)
    }

    private fun things(): List<Thing> {
        val found = mutableListOf<Thing>()
        fun visit(accessible: Accessible) {
            val context = accessible.accessibleContext ?: return
            val name = context.accessibleName
            val component = context.accessibleComponent
            // Null while it is being taken off the screen.
            val corner: Point? = component?.locationOnScreen
            if (name != null && corner != null) {
                val place = Rectangle(corner, component.size)
                found += Thing(context.accessibleRole, name, place, context.accessibleStateSet, context.accessibleText?.written())
            }
            for (i in 0 until context.accessibleChildrenCount) context.getAccessibleChild(i)?.let(::visit)
        }
        // The window, and any question the app asks in a window of its own.
        EventQueue.invokeAndWait { Window.getWindows().filter { it.isShowing }.forEach { visit(it as Accessible) } }
        return found
    }

    private fun AccessibleText.written() = (0 until charCount).joinToString("") { getAtIndex(AccessibleText.CHARACTER, it) }
}

/** Opens the app, uses it, and closes it. */
fun withRunningApp(dataFolder: Path? = null, use: (RunningApp) -> Unit) = RunningApp(dataFolder).use(use)

/** Waits for something the app does in its own time. */
fun <T : Any> eventually(what: String, look: () -> T?): T {
    val end = System.nanoTime() + 15_000_000_000
    while (System.nanoTime() < end) {
        look()?.let { return it }
        Thread.sleep(50)
    }
    throw AssertionError("Waited 15 seconds, but not so: $what")
}

fun waitUntil(what: String, isSo: () -> Boolean) {
    eventually(what) { isSo().takeIf { it } }
}
