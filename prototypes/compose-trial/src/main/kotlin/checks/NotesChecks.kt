import java.awt.event.KeyEvent.*
import java.io.File
import kotlin.concurrent.thread
import notes.encode

/** Where things are in the 1360 × 900 window, in pixels. */
private const val TOOLS_Y = 125
private const val PAGE_X = 80

fun main() {
    val d = Driver(File(System.getProperty("tarot.shots") ?: "build/shots"))
    d.notes.delete()
    thread { notesApp() }
    d.window()
    d.shot("0-start")
    d.click(200, 400)

    d.type("Autumn felt right")
    d.expect("plain typing", d.saved(), "Body / Plain BlackBrown|Autumn felt right")

    d.key(VK_CONTROL, VK_SHIFT, VK_LEFT)
    d.ctrl(VK_B)
    d.expect("bold on a selection", d.saved(), "Body / Plain BlackBrown|Autumn felt  / Bold BlackBrown|right")

    d.ctrl(VK_Z)
    d.expect("undo takes the bold off", d.saved(), "Body / Plain BlackBrown|Autumn felt right")
    d.ctrl(VK_Y)
    d.expect("redo puts it back", d.saved(), "Body / Plain BlackBrown|Autumn felt  / Bold BlackBrown|right")

    d.key(VK_RIGHT); d.type("ly"); d.ctrl(VK_B); d.type(" so")
    d.expect("bold continues, then switches off while typing", d.saved(), "Body / Plain BlackBrown|Autumn felt  / Bold BlackBrown|rightly / Plain BlackBrown| so")

    d.wait(2100); d.type("x"); d.ctrl(VK_Z)
    d.expect("undo of typing keeps the formatting", d.saved(), "Body / Plain BlackBrown|Autumn felt  / Bold BlackBrown|rightly / Plain BlackBrown| so")

    d.clear()
    d.expect("cleared", d.saved(), "Body")
    d.key(VK_CONTROL, VK_SHIFT, VK_1); d.type("Past\n")
    d.expect("Enter after a heading starts a plain line", d.saved(), "Heading / Plain BlackBrown|Past ¶ Body")
    d.key(VK_CONTROL, VK_SHIFT, VK_8); d.type("one\ntwo\n")
    d.expect("Enter in a bullet starts another", d.saved(), "Heading / Plain BlackBrown|Past ¶ Bullet / Plain BlackBrown|one ¶ Bullet / Plain BlackBrown|two ¶ Bullet")
    d.key(VK_ENTER); d.type("end")
    d.expect("Enter in an empty bullet ends the list", d.saved(), "Heading / Plain BlackBrown|Past ¶ Bullet / Plain BlackBrown|one ¶ Bullet / Plain BlackBrown|two ¶ Body / Plain BlackBrown|end")

    d.key(VK_HOME); d.key(VK_LEFT); d.key(VK_HOME); d.key(VK_BACK_SPACE)
    d.expect("Backspace at the start of a bullet makes it plain", d.saved(), "Heading / Plain BlackBrown|Past ¶ Bullet / Plain BlackBrown|one ¶ Body / Plain BlackBrown|two ¶ Body / Plain BlackBrown|end")
    d.key(VK_BACK_SPACE)
    d.expect("and again joins the line above", d.saved(), "Heading / Plain BlackBrown|Past ¶ Bullet / Plain BlackBrown|onetwo ¶ Body / Plain BlackBrown|end")

    d.key(VK_CONTROL, VK_HOME); d.key(VK_END); d.key(VK_DELETE)
    d.expect("Delete joins a bullet on to the heading, leaving no stray marker", d.saved(), "Heading / Plain BlackBrown|Pastonetwo ¶ Body / Plain BlackBrown|end")

    d.ctrl(VK_A); d.ctrl(VK_C); d.ctrl(VK_END); d.key(VK_ENTER); d.ctrl(VK_V)
    d.expect("copy and paste keeps the formatting", d.saved(), "Heading / Plain BlackBrown|Pastonetwo ¶ Body / Plain BlackBrown|end ¶ Heading / Plain BlackBrown|Pastonetwo ¶ Body / Plain BlackBrown|end")
    d.expect("other programs get plain text", Driver.plainClipboard(), "Pastonetwo\nend")

    d.clear()
    Driver.setClipboard("from outside\r\n• a point\r\n<b>not html</b>")
    d.ctrl(VK_V)
    d.expect("paste from another program", d.saved(), "Body / Plain BlackBrown|from outside ¶ Bullet / Plain BlackBrown|a point ¶ Body / Plain BlackBrown|<b>not html</b>")

    d.ctrl(VK_A); d.ctrl(VK_X)
    d.expect("cut", d.saved(), "Body")
    d.ctrl(VK_Z)
    d.expect("undo a cut", d.saved(), "Body / Plain BlackBrown|from outside ¶ Bullet / Plain BlackBrown|a point ¶ Body / Plain BlackBrown|<b>not html</b>")

    val before = d.notes.readText()
    d.expect("saved, opened and saved again is identical", notes.decodeWriting(before).encode(), before)
    d.finish()
}
