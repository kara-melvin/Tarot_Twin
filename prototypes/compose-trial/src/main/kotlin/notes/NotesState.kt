package notes

import androidx.compose.foundation.text.input.ExpandPolicy
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable

private const val UNDO_STEPS = 200
private const val TYPING_PAUSE = 2_000L

/**
 * Drives Compose's own text field as a formatted editor. The field shows and edits [writing];
 * formatting, undo and the clipboard are ours, because Compose's undo and clipboard keep only the
 * plain text.
 */
class NotesState(initial: Writing, private val styles: NotesStyles) {
    val field = TextFieldState()

    var writing by mutableStateOf(Writing.Empty)
        private set

    /** Formatting chosen with nothing selected, waiting for the next typed character. */
    private var waiting by mutableStateOf<Mark?>(null)

    private val past = ArrayDeque<Writing>()
    private val future = ArrayDeque<Writing>()
    private var lastTyped = 0L
    private var lastEdit = Edit.Other

    private enum class Edit { Insert, Delete, Other }

    val currentMark: Mark get() = waiting ?: writing.markForTyping()
    val isBold: Boolean
        get() = if (writing.selection.collapsed) currentMark.bold else writing.selectedMarks().let { m -> m.isNotEmpty() && m.all { it.bold } }
    val currentKind: Kind get() = writing.selectedLines().map(writing::kindAt).distinct().singleOrNull() ?: Kind.Body

    init {
        show(initial)
    }

    // Commands

    fun toggleBold() = isBold.let { was -> mark { it.copy(bold = !was) } }

    fun useInk(ink: Ink) = mark { it.copy(ink = ink) }

    private fun mark(change: (Mark) -> Mark) {
        if (writing.selection.collapsed) waiting = change(currentMark) else perform(writing.withSelectionMarked(change))
    }

    fun toggleLines(kind: Kind) = perform(writing.withLines(kind))

    fun undo() = step(past, future)

    fun redo() = step(future, past)

    private fun step(from: ArrayDeque<Writing>, to: ArrayDeque<Writing>) {
        val next = from.removeLastOrNull() ?: return
        to.addLast(writing)
        lastEdit = Edit.Other
        waiting = null
        show(next)
    }

    fun copy() {
        if (!writing.selection.collapsed) clipboard.setContents(CopiedWriting(writing.selected()), null)
    }

    fun cut() {
        if (writing.selection.collapsed) return
        copy()
        perform(writing.withoutSelection())
    }

    fun paste(formatted: Boolean = true) {
        val contents = clipboard.getContents(null) ?: return
        val pasted = when {
            formatted && contents.isDataFlavorSupported(writingFlavor) ->
                decodeWriting(contents.getTransferData(writingFlavor) as String)
            contents.isDataFlavorSupported(DataFlavor.stringFlavor) ->
                Writing.fromPlainText(contents.getTransferData(DataFlavor.stringFlavor) as String, currentMark)
            else -> return
        }
        perform(writing.withPasted(pasted))
    }

    fun selectAll() = show(writing.copy(selection = TextRange(0, writing.text.length)))

    private fun perform(next: Writing) {
        remember(Edit.Other)
        waiting = null
        show(next)
    }

    // The text field

    private fun show(next: Writing) {
        writing = next
        field.edit {
            if (asCharSequence().toString() != next.text) replace(0, length, next.text)
            style(next)
            selection = next.selection
        }
        // Compose's own undo loses formatting, so it must never have anything to undo.
        field.undoState.clearHistory()
    }

    /** Runs on everything the person does in the field, before it appears. */
    val onInput = InputTransformation {
        val before = writing
        if (changes.changeCount == 0) {
            waiting = null
            lastEdit = Edit.Other
            writing = before.copy(selection = selection).outsideMarkers(before.selection)
        } else {
            var next = Writing(asCharSequence().toString(), marksAfter(before), selection)
            val change = if (changes.changeCount == 1) changes.getRange(0) else null
            val replaced = if (changes.changeCount == 1) changes.getOriginalRange(0) else null
            val entered = change != null && change.length == 1 && next.text[change.min] == '\n'
            if (entered && next.selection.collapsed) next = next.afterEnter()
            val edit = when {
                entered || replaced == null || change == null -> Edit.Other
                replaced.collapsed && change.length <= 2 -> Edit.Insert
                change.collapsed && replaced.length <= 2 -> Edit.Delete
                else -> Edit.Other
            }
            remember(edit)
            writing = next.tidied()
            if (change?.collapsed != true) waiting = null
        }
        if (asCharSequence().toString() != writing.text) replace(0, length, writing.text)
        style(writing)
        if (selection != writing.selection) selection = writing.selection
    }

    /** Carries each character's formatting across the edit and gives new characters the current one. */
    private fun TextFieldBuffer.marksAfter(before: Writing): List<Mark> = buildList {
        var from = 0
        for (i in 0 until changes.changeCount) {
            val old = changes.getOriginalRange(i)
            addAll(before.marks.subList(from, old.min))
            repeat(changes.getRange(i).length) { add(currentMark) }
            from = old.max
        }
        addAll(before.marks.subList(from, before.marks.size))
    }

    /** Keeps [writing] as one undo step, joining quick typing into a single step. */
    private fun remember(edit: Edit) {
        val now = System.currentTimeMillis()
        val joins = edit != Edit.Other && edit == lastEdit && now - lastTyped < TYPING_PAUSE
        if (!joins) {
            past.addLast(writing)
            if (past.size > UNDO_STEPS) past.removeFirst()
        }
        future.clear()
        lastEdit = edit
        lastTyped = now
    }

    /** Leaves the field's styles alone when they are already right, which is most keystrokes. */
    private fun TextFieldBuffer.style(target: Writing) {
        val all = TextRange(0, length)
        val wanted = styles.of(target)
        val present = getSpanStyles(all)
        if (present.map { Styled(it.textRange, it.spanStyle) } == wanted) return
        present.forEach { removeStyle(it) }
        wanted.forEach { addStyle(it.style, it.range, ExpandPolicy.AtEnd) }
    }
}

data class Styled(val range: TextRange, val style: SpanStyle)

/** How formatting looks on the page. */
class NotesStyles(private val heading: SpanStyle, private val bold: SpanStyle, private val inks: Map<Ink, SpanStyle>) {
    fun of(writing: Writing): List<Styled> = buildList {
        var start = 0
        while (start < writing.text.length) {
            val end = writing.lineEnd(start)
            // A heading comes first so that bold inside it wins.
            if (writing.kindAt(start) == Kind.Heading) add(Styled(TextRange(start, end), heading))
            var at = start
            while (at < end) {
                val mark = writing.marks[at]
                var until = at
                while (until < end && writing.marks[until] == mark) until++
                if (mark.bold) add(Styled(TextRange(at, until), bold))
                inks[mark.ink]?.let { add(Styled(TextRange(at, until), it)) }
                at = until
            }
            start = end + 1
        }
    }
}

private val clipboard get() = Toolkit.getDefaultToolkit().systemClipboard

private val writingFlavor = DataFlavor("application/x-tarot-twin-notes;class=java.lang.String", "Tarot Twin Notes")

/** Our own document for pasting back into Notes, and plain text for every other program. */
private class CopiedWriting(writing: Writing) : Transferable {
    private val document = writing.encode()
    private val plain = StringSelection(writing.toPlainText())

    override fun getTransferDataFlavors() = arrayOf(writingFlavor) + plain.transferDataFlavors
    override fun isDataFlavorSupported(flavor: DataFlavor) = flavor in transferDataFlavors
    override fun getTransferData(flavor: DataFlavor): Any = if (flavor == writingFlavor) document else plain.getTransferData(flavor)
}
