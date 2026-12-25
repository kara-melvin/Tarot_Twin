import androidx.compose.ui.text.TextRange
import notes.*
import kotlin.random.Random

fun main() {
    var ops = 0
    fun plain(w: Writing) = w.text.filter { it != BULLET && it != HEADING }
    fun ok(w: Writing, at: String) {
        check(decodeWriting(w.encode()).let { it.text == w.text && it.encode() == w.encode() }) { at }
        check(w.text.indices.none { (w.text[it] == BULLET || w.text[it] == HEADING) && it > 0 && w.text[it - 1] != '\n' }) { "stray $at" }
        check(w.selection.max <= w.text.length) { "selection $at" }
    }
    repeat(20000) { seed ->
        val r = Random(seed)
        var w = Writing.fromPlainText(listOf("one\n• two\nthree", "", "• a\n• b", "x\n\ny").random(r), Mark())
        repeat(12) {
            val a = r.nextInt(w.text.length + 1); val b = r.nextInt(w.text.length + 1)
            w = w.copy(selection = TextRange(a, b)).outsideMarkers(TextRange(a, b))
            val sel = plain(w.selected())
            val at = "seed $seed step $it"
            when (r.nextInt(5)) {
                0 -> { val p = plain(w); w = w.withLines(Kind.entries.random(r)); check(plain(w) == p) { "lines changed text $at" } }
                1 -> { val p = plain(w); w = w.withSelectionMarked { m -> m.copy(bold = !m.bold) }; check(plain(w) == p) }
                2 -> { val p = plain(w).length; w = w.withoutSelection(); check(plain(w).length == p - sel.length) { "cut $at" } }
                3 -> { val c = w.selected(); val gone = w.withoutSelection(); val back = gone.withPasted(c); check(plain(back) == plain(w)) { "cut+paste $at" }; w = back }
                else -> { val p = plain(w).length; val o = Writing.fromPlainText("p\n• q", Mark(true)); w = w.withPasted(o); check(plain(w).length == p - sel.length + 3) { "paste $at" } }
            }
            ok(w, at); ops++
        }
    }
    println("model fuzz: $ops edits with arbitrary selections, nothing lost")
}
