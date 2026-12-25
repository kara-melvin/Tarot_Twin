import java.awt.event.InputEvent
import java.awt.event.KeyEvent.*
import java.io.File
import kotlin.concurrent.thread

/** The Notes box used with the mouse: selecting, the buttons and the right-click menu. */
fun main() {
    val d = Driver(File(System.getProperty("tarot.shots") ?: "build/shots"))
    d.notes.delete()
    thread { notesApp() }
    d.window()
    d.click(200, 400)
    d.type("one two three")
    d.click(120, 170, times = 2); d.shot("mouse-double-click")
    d.click(236, 123)
    d.expect("double-click a word, press the bold button", d.saved(), "Body / Plain BlackBrown|one  / Bold BlackBrown|two / Plain BlackBrown| three")
    d.key(VK_END); d.click(412, 123); d.type(" red"); d.click(368, 123); d.type(" ink")
    d.expect("press an ink button, then type", d.saved(), "Body / Plain BlackBrown|one  / Bold BlackBrown|two / Plain BlackBrown| three / Plain Oxblood| red / Plain BlackBrown| ink")
    d.drag(72, 170, 300, 170); d.shot("mouse-drag")
    d.click(324, 123)
    d.expect("drag to select, press the bullets button", d.saved(), "Bullet / Plain BlackBrown|one  / Bold BlackBrown|two / Plain BlackBrown| three / Plain Oxblood| red / Plain BlackBrown| ink")
    d.click(120, 170, times = 2)
    d.click(120, 172, button = InputEvent.BUTTON3_DOWN_MASK); d.shot("mouse-menu")
    d.click(145, 190)
    d.expect("right-click, Cut", d.saved(), "Bullet / Plain BlackBrown|one  three / Plain Oxblood| red / Plain BlackBrown| ink")
    d.finish()
}
