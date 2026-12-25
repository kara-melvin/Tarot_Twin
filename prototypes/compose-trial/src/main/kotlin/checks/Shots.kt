import java.awt.event.InputEvent
import java.awt.event.KeyEvent.*
import java.io.File
import kotlin.concurrent.thread

/** Takes the pictures: with -Pcards-only the ones that match the Electron version, otherwise the Notes page. */
fun main() {
    val d = Driver(File(System.getProperty("tarot.shots") ?: "build/shots"))
    d.notes.delete()
    thread { notesApp() }
    d.window()
    if (System.getProperty("tarot.cards-only") != null) {
        d.move(1200, 800); d.shot("1-cards")
        d.move(330, 250); d.shot("hover")
        d.press(330, 250); d.burst("growing")
        d.shot("2-sheet")
        d.press(546, 132); d.burst("shrinking")
        d.click(330, 250)
        d.key(VK_ESCAPE); d.click(1200, 800); d.shot("sheet-after-escape-and-sky-click")
        d.click(790, 250); d.shot("sheet-swapped")
        d.resize(800, 600); d.shot("3-small")
        d.finish()
    }
    d.click(200, 400)
    d.key(VK_CONTROL, VK_SHIFT, VK_1); d.type("Past\n")
    d.type("The Star behind me feels right: autumn was the first time in a long while I trusted things would settle.\n\n")
    d.key(VK_CONTROL, VK_SHIFT, VK_1); d.type("Present\n")
    d.type("The Eight of Cups came out ")
    d.click(412, 123); d.type("reversed"); d.click(368, 123); d.type(". Am I circling back to something I already decided to leave?\n")
    d.key(VK_CONTROL, VK_SHIFT, VK_8)
    d.type("ask what a ")
    d.ctrl(VK_B); d.type("clean goodbye"); d.ctrl(VK_B); d.type(" would need, and who else it would touch\nsleep on it\n")
    d.shot("4-notes")
    d.click(800, 250); d.shot("5-notes-and-sheet")
    d.drag(80, 200, 300, 380); d.shot("6-selection")
    d.click(150, 290, button = InputEvent.BUTTON3_DOWN_MASK); d.shot("7-menu")
    d.key(VK_ESCAPE); d.click(200, 700); d.ctrl(VK_END)
    d.type("one\ntwo\nthree\nfour\nfive\nsix\nseven\neight\nnine\n"); d.shot("8-scrolled")
    d.finish()
}
