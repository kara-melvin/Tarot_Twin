import java.awt.Rectangle
import java.awt.Robot
import java.awt.Toolkit
import java.awt.Window
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.InputEvent
import java.awt.event.KeyEvent.*
import java.io.File
import javax.imageio.ImageIO
import kotlin.system.exitProcess

/**
 * Uses the real app through the operating system's mouse and keyboard, checks what the Notes box
 * saved, and takes the screenshots. Run it on a virtual display: see README.md.
 */
class Driver(private val shots: File) {
    private val robot = Robot().apply { autoDelay = 8 }
    val notes = File(System.getProperty("tarot.notes"))
    private var failures = 0

    fun wait(ms: Int = 250) = robot.delay(ms)

    fun window(): Window {
        repeat(100) {
            Window.getWindows().firstOrNull { it.isShowing }?.let { wait(2500); return it }
            wait(200)
        }
        error("The window never opened")
    }

    fun shot(name: String) {
        wait(400)
        val window = Window.getWindows().first { it.isShowing }
        val area = Rectangle(window.locationOnScreen, window.size)
        ImageIO.write(robot.createScreenCapture(area), "png", shots.resolve("$name.png").apply { parentFile.mkdirs() })
    }

    /** Every position is measured from the window's corner, wherever the screen put it. */
    private fun point(x: Int, y: Int) {
        val corner = Window.getWindows().first { it.isShowing }.locationOnScreen
        robot.mouseMove(corner.x + x, corner.y + y)
    }

    fun press(x: Int, y: Int) {
        move(x, y)
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK)
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
    }

    /** Catches an animation part-way through. */
    fun burst(name: String) {
        val window = Window.getWindows().first { it.isShowing }
        val area = Rectangle(window.locationOnScreen, java.awt.Dimension(700, 640))
        val from = System.nanoTime()
        val frames = List(6) { (System.nanoTime() - from) / 1_000_000 to robot.createScreenCapture(area).also { robot.delay(25) } }
        for ((ms, frame) in frames) ImageIO.write(frame, "png", shots.resolve("$name-${"%03d".format(ms)}ms.png"))
    }

    fun move(x: Int, y: Int) { point(x, y); wait(60) }

    fun click(x: Int, y: Int, times: Int = 1, button: Int = InputEvent.BUTTON1_DOWN_MASK) {
        move(x, y)
        repeat(times) { robot.mousePress(button); robot.mouseRelease(button) }
        wait(150)
    }

    fun drag(x1: Int, y1: Int, x2: Int, y2: Int) {
        move(x1, y1)
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK)
        for (i in 1..10) { point(x1 + (x2 - x1) * i / 10, y1 + (y2 - y1) * i / 10); robot.delay(15) }
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
        wait(150)
    }

    fun resize(width: Int, height: Int) {
        java.awt.EventQueue.invokeAndWait { Window.getWindows().first { it.isShowing }.setSize(width, height) }
        wait(800)
    }

    fun key(vararg codes: Int) {
        codes.forEach(robot::keyPress)
        codes.reversed().forEach(robot::keyRelease)
        wait(40)
    }

    fun type(text: String) {
        for (c in text) when {
            c == '\n' -> key(VK_ENTER)
            c.isUpperCase() -> key(VK_SHIFT, getExtendedKeyCodeForChar(c.code))
            c == '?' -> key(VK_SHIFT, VK_SLASH)
            c == ':' -> key(VK_SHIFT, VK_SEMICOLON)
            else -> key(getExtendedKeyCodeForChar(c.code))
        }
    }

    fun ctrl(code: Int) = key(VK_CONTROL, code)

    fun clear() { ctrl(VK_A); key(VK_DELETE); key(VK_BACK_SPACE); key(VK_BACK_SPACE) }

    /** The saved file without its version line, once the app has had time to write it. */
    fun saved(): String { wait(800); return notes.readText().substringAfter("\n").trimEnd().replace("\n  ", " / ").replace("\n", " ¶ ") }

    fun expect(what: String, actual: String, wanted: String) {
        if (actual == wanted) println("PASS  $what")
        else { failures++; println("FAIL  $what\n        wanted $wanted\n        got    $actual") }
    }

    fun finish(): Nothing { println("$failures failed"); System.out.flush(); Runtime.getRuntime().halt(if (failures == 0) 0 else 1); exitProcess(1) }

    companion object {
        fun plainClipboard(): String = Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as String
        fun setClipboard(text: String) = Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}
