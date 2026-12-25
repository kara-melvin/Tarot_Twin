import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import notes.*
import java.io.File
import kotlin.random.Random

fun main() {
    java.awt.Toolkit.getDefaultToolkit()
    fuzz(); long(); sizes(); scaled()
    Runtime.getRuntime().halt(0)
}

fun fuzz() {
    var ops = 0
    repeat(300) { seed ->
        val r = Random(seed)
        val s = NotesState(Writing.Empty, notesStyles)
        val seen = ArrayDeque<String>()
        repeat(80) {
            val n = s.writing.text.length
            val before = s.writing.encode()
            var undoable = true
            when (r.nextInt(8)) {
                0 -> { java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(listOf("a b", "x\ny", "• p\n• q", "\n", "🌙é").random(r)), null); s.paste() }
                1 -> s.toggleBold().also { undoable = !s.writing.selection.collapsed }
                2 -> s.useInk(Ink.entries.random(r)).also { undoable = !s.writing.selection.collapsed }
                3 -> s.toggleLines(Kind.Bullet)
                4 -> s.toggleLines(Kind.Heading)
                5 -> { undoable = !s.writing.selection.collapsed; s.cut() }
                6 -> { undoable = true; s.copy(); s.paste() }
                else -> { undoable = false; if (r.nextBoolean()) s.selectAll() }
            }
            if (undoable) { val after = s.writing.encode(); s.undo(); check(s.writing.encode() == before) { "undo seed $seed" }; s.redo(); check(s.writing.encode() == after) { "redo seed $seed" } }
            val w = s.writing
            check(decodeWriting(w.encode()).encode() == w.encode()) { "round trip seed $seed" }
            check(decodeWriting(w.encode()).text == w.text) { "text seed $seed" }
            check(w.text == s.field.text.toString() && w.selection == s.field.selection) { "field seed $seed" }
            check(w.text.indices.none { (w.text[it] == BULLET || w.text[it] == HEADING) && it > 0 && w.text[it - 1] != '\n' }) { "stray seed $seed" }
            ops++
        }
    }
    println("fuzz: $ops commands, nothing lost")
}

fun long() {
    for (words in listOf(500, 2000, 5000)) {
        val text = (1..words).joinToString(" ") { if (it % 60 == 0) "end.\n" else "autumn" }
        val s = NotesState(Writing.fromPlainText(text, Mark()), notesStyles)
        val scene = ImageComposeScene(460, 800) { NotesBox(s, Modifier.fillMaxSize()) }
        scene.render(); var t = 1L
        fun one(): Double { val a = System.nanoTime(); s.toggleLines(Kind.Bullet); t += 16_000_000; scene.render(t); return (System.nanoTime() - a) / 1e6 }
        repeat(15) { one() }
        val times = List(20) { one() }.sorted()
        println("long: $words words, ${text.length} chars: median ${"%.1f".format(times[10])} ms, worst ${"%.1f".format(times.last())} ms per edit and redraw (software drawing)")
        scene.close()
    }
}

fun sizes() {
    val text = "small words here\nitalic and underline\nlarge 22 words\nlarger 28 words gjpq\nplain"
    val st = TextFieldState(text)
    fun r(s: String) = text.indexOf(s).let { TextRange(it, it + s.length) }
    st.edit {
        addStyle(SpanStyle(fontSize = 14.sp, fontFamily = literata(14f)), r("small words"), ExpandPolicy.AtEnd)
        addStyle(SpanStyle(fontStyle = FontStyle.Italic), r("italic and"), ExpandPolicy.AtEnd)
        addStyle(SpanStyle(textDecoration = TextDecoration.Underline), r("underline"), ExpandPolicy.AtEnd)
        addStyle(SpanStyle(fontSize = 22.sp, fontFamily = literata(22f)), r("large 22"), ExpandPolicy.AtEnd)
        addStyle(SpanStyle(fontSize = 28.sp, fontFamily = literata(28f)), r("larger 28"), ExpandPolicy.AtEnd)
    }
    var l: TextLayoutResult? = null
    val scene = ImageComposeScene(400, 170) {
        Box(Modifier.fillMaxSize().background(Colors.paper).padding(10.dp)) {
            BasicTextField(st, Modifier.width(380.dp), textStyle = TextStyle(color = Colors.ink, fontFamily = literata(18f), fontSize = 18.sp, lineHeight = 30.sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None)), onTextLayout = { l = it() })
        }
    }
    val img = scene.render()
    println("sizes: baselines on the 30px grid: " + (0 until l!!.lineCount).joinToString { "%.2f".format(l!!.getLineBaseline(it) - 30 * it) })
    File(System.getProperty("tarot.shots") + "/probe-sizes.png").writeBytes(img.encodeToData()!!.bytes)
}

fun scaled() {
    val s = NotesState(decodeWriting("tarot-twin-notes 1\nHeading\n  Plain BlackBrown|Past\nBody\n  Plain BlackBrown|The Star behind me feels right: autumn was \n  Bold Oblxood|x\n".replace("  Bold Oblxood|x\n", "  Bold Oxblood|the first time\n") + (1..18).joinToString("") { "Bullet\n  Plain BlackBrown|line $it going on\n" }), notesStyles)
    for (d in listOf(1.25f, 1.5f, 2f)) {
        val scene = ImageComposeScene((460 * d).toInt(), (800 * d).toInt(), Density(d)) { Box(Modifier.fillMaxSize().background(Colors.sky).padding(16.dp)) { NotesBox(s, Modifier.fillMaxSize()) } }
        scene.render(); File(System.getProperty("tarot.shots") + "/probe-scale-$d.png").writeBytes(scene.render(1).encodeToData()!!.bytes); scene.close()
    }
}
