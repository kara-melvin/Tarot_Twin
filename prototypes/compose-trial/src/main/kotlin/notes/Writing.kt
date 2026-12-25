package notes

import androidx.compose.ui.text.TextRange

/** The formatting of one character. Italic, underline and a size would be three more fields here. */
data class Mark(val bold: Boolean = false, val ink: Ink = Ink.BlackBrown)

/** Two of the eight inks in issue #18, enough to prove the mechanism. */
enum class Ink { BlackBrown, Oxblood }

enum class Kind { Body, Bullet, Heading }

/**
 * A heading or bullet line starts with an invisible, zero-width character. It keeps the line's kind
 * inside the text itself, so an empty bullet can exist and typing, Enter and Backspace cannot
 * separate a line from its kind.
 *
 * Compose's ParagraphStyle is not used: in a text field it adds a blank line at each of its edges,
 * which would break the ruled lines.
 */
const val BULLET = '\u2060'
const val HEADING = '\u2063'

private fun Char.isMarker() = this == BULLET || this == HEADING

private fun Kind.marker() = when (this) {
    Kind.Body -> ""
    Kind.Bullet -> "$BULLET"
    Kind.Heading -> "$HEADING"
}

/** Everything the Notes box holds at one moment. Commands turn one Writing into the next. */
data class Writing(val text: String, val marks: List<Mark>, val selection: TextRange) {
    init {
        require(text.length == marks.size) { "${text.length} characters but ${marks.size} marks" }
    }

    fun lineStart(at: Int): Int = text.lastIndexOf('\n', at - 1) + 1

    fun lineEnd(at: Int): Int = text.indexOf('\n', at).let { if (it < 0) text.length else it }

    fun kindAt(lineStart: Int): Kind = when (text.getOrNull(lineStart)) {
        BULLET -> Kind.Bullet
        HEADING -> Kind.Heading
        else -> Kind.Body
    }

    /** The start of every line touched by the selection. */
    fun selectedLines(): List<Int> = buildList {
        var start = lineStart(selection.min)
        while (true) {
            add(start)
            start = lineEnd(start) + 1
            if (start > selection.max || start > text.length) break
        }
    }

    /** The formatting that the next typed character would take. */
    fun markForTyping(): Mark {
        val at = selection.min
        if (!selection.collapsed) return selectedMarks().firstOrNull() ?: Mark()
        val before = at - 1
        if (before >= lineStart(at) && !text[before].isMarker()) return marks[before]
        if (at < text.length && text[at] != '\n') return marks[at]
        return Mark()
    }

    fun selectedMarks(): List<Mark> =
        (selection.min until selection.max).filter { !text[it].isMarker() && text[it] != '\n' }.map { marks[it] }

    fun withSelectionMarked(change: (Mark) -> Mark): Writing =
        copy(marks = marks.mapIndexed { i, mark -> if (i in selection.min until selection.max) change(mark) else mark })

    fun withLines(kind: Kind): Writing {
        val old = selectedLines()
        val target = if (old.all { kindAt(it) == kind }) Kind.Body else kind
        return old.asReversed().fold(this) { writing, start ->
            val marker = if (writing.kindAt(start) == Kind.Body) 0 else 1
            writing.replaced(start, start + marker, target.marker(), List(target.marker().length) { Mark() })
        }
    }

    /** Replaces a range, keeping the selection on the characters it was on. */
    fun replaced(from: Int, to: Int, by: String, byMarks: List<Mark>): Writing {
        fun moved(at: Int) = when {
            at < from || (at == from && from != to) -> at
            at >= to -> at + by.length - (to - from)
            else -> from + by.length
        }
        return Writing(
            text.replaceRange(from, to, by),
            marks.subList(0, from) + byMarks + marks.subList(to, marks.size),
            TextRange(moved(selection.start), moved(selection.end)),
        ).let { if (from == to) it else it.outsideMarkers(selection) }
    }

    /** Replaces the selection with [other] and puts the cursor after it. */
    fun withPasted(other: Writing): Writing {
        val from = selection.min
        val lineIsEmpty = lineStart(from).let { lineEnd(selection.max) - it - (selection.max - from) } <=
            (if (kindAt(lineStart(from)) == Kind.Body) 0 else 1)
        // Into the middle of a line, the first pasted line joins it and takes its kind.
        val joins = other.kindAt(0) != Kind.Body && !(lineIsEmpty && kindAt(lineStart(from)) == Kind.Body)
        val text = if (joins) other.text.drop(1) else other.text
        val marks = if (joins) other.marks.drop(1) else other.marks
        return Writing(
            this.text.replaceRange(from, selection.max, text),
            this.marks.subList(0, from) + marks + this.marks.subList(selection.max, this.marks.size),
            TextRange(from + text.length),
        ).tidied()
    }

    /** The selected part as a Writing of its own, with its first line's kind if it is selected from its start. */
    fun selected(): Writing {
        val start = lineStart(selection.min)
        val from = if (kindAt(start) != Kind.Body && selection.min == start + 1 && '\n' in text.substring(selection.min, selection.max)) start else selection.min
        return Writing(text.substring(from, selection.max), marks.subList(from, selection.max).toList(), TextRange.Zero)
    }

    fun withoutSelection(): Writing =
        Writing(
            text.removeRange(selection.min, selection.max),
            marks.subList(0, selection.min) + marks.subList(selection.max, marks.size),
            TextRange(selection.min),
        ).tidied()

    /** Removes markers that an edit left in the middle of a line. */
    fun tidied(): Writing {
        val stray = text.indices.filter { text[it].isMarker() && it > 0 && text[it - 1] != '\n' }
        if (stray.isEmpty()) return outsideMarkers(selection)
        fun moved(at: Int) = at - stray.count { it < at }
        val gone = stray.toSet()
        return Writing(
            text.filterIndexed { i, _ -> i !in gone },
            marks.filterIndexed { i, _ -> i !in gone },
            TextRange(moved(selection.start), moved(selection.end)),
        ).outsideMarkers(selection)
    }

    /** Keeps the cursor from resting in front of a line's invisible marker. */
    fun outsideMarkers(previous: TextRange): Writing {
        val end = selection.end
        if (text.getOrNull(end)?.isMarker() != true || (end > 0 && text[end - 1] != '\n')) return this
        // One step left from the start of the line goes to the end of the line above.
        val stepLeft = previous.end == end + 1 && end > 0
        val moved = if (stepLeft) end - 1 else end + 1
        return copy(selection = TextRange(if (selection.collapsed) moved else selection.start, moved))
    }

    /** What other programs get: visible bullets, no markers. */
    fun toPlainText(): String = text.replace("$BULLET", "• ").replace("$HEADING", "")

    companion object {
        val Empty = Writing("", emptyList(), TextRange.Zero)

        fun fromPlainText(plain: String, mark: Mark): Writing {
            val text = plain.replace("\r\n", "\n").replace('\r', '\n').filterNot { it.isMarker() }
                .split('\n').joinToString("\n") { it.replace(Regex("^\\s*[•▪◦]\\s*"), "$BULLET") }
            return Writing(text, List(text.length) { mark }, TextRange.Zero)
        }
    }
}

/**
 * What an edit by the person means for the lines around it: Enter in a bullet starts another, and
 * Enter in an empty bullet ends the list.
 */
fun Writing.afterEnter(): Writing {
    val newline = selection.end - 1
    val start = lineStart(newline)
    if (kindAt(start) != Kind.Bullet) return this
    return if (newline == start + 1) {
        Writing(text.removeRange(start, newline + 1), marks.subList(0, start) + marks.subList(newline + 1, marks.size), TextRange(start))
    } else {
        Writing(
            text.replaceRange(newline + 1, newline + 1, "$BULLET"),
            marks.subList(0, newline + 1) + Mark() + marks.subList(newline + 1, marks.size),
            TextRange(newline + 2),
        )
    }
}
