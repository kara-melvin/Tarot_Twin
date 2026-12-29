package tarottwin.core

/**
 * In a Draft, a heading and a bullet begin with an invisible character of no width. Because what a line is lies in the text
 * itself, an empty bullet can exist, and no way of typing or deleting separates a line from what it is.
 * A marker never leaves the Draft: [FormattedText] has none.
 */
private const val BULLET_MARKER = '\u2060'
private const val HEADING_MARKER = '\u2063'

internal fun Char.isMarker() = this == BULLET_MARKER || this == HEADING_MARKER

private val ParagraphKind.marker
    get() = when (this) {
        ParagraphKind.BODY -> ""
        ParagraphKind.HEADING -> "$HEADING_MARKER"
        ParagraphKind.BULLET -> "$BULLET_MARKER"
    }

/** What is chosen in a text, from where the person began to where the cursor is, which may be before it. */
data class Selection(val start: Int, val end: Int) {
    val min get() = minOf(start, end)
    val max get() = maxOf(start, end)
    val isEmpty get() = start == end
}

/** Where a paragraph is in the text of a [Draft]. */
data class DraftLine(val start: Int, val end: Int, val kind: ParagraphKind) {
    /** Where its letters begin. */
    internal val lettersStart get() = start + kind.marker.length
}

/** A part of the text of a [Draft] that has the same [format] throughout, in a line of this [kind]. */
data class DraftRun(val start: Int, val end: Int, val format: Format, val kind: ParagraphKind)

/** The text in a field at one moment, with the [formats] of its characters. */
private data class Snapshot(val text: String, val formats: List<Format>, val selection: Selection) {
    val lines: List<DraftLine> by lazy {
        val breaks = text.indices.filter { text[it] == '\n' }
        (listOf(-1) + breaks).zip(breaks + text.length) { before, end ->
            val start = before + 1
            DraftLine(start, end, ParagraphKind.entries.find { start < end && it.marker == "${text[start]}" } ?: ParagraphKind.BODY)
        }
    }

    val document: FormattedText
        get() {
            if (text.isEmpty()) return FormattedText()
            return FormattedText(lines.map { line -> Paragraph(line.kind, runs(line).map { Run(text.substring(it.start, it.end), it.format) }) })
        }

    val chosenLetters get() = (selection.min until selection.max).filter { text[it] != '\n' && !text[it].isMarker() }

    /** The lines that are touched by what is chosen. One of which nothing but its beginning is chosen is not among them. */
    val chosenLines
        get() = lines.filter { it.start <= selection.max && it.end >= selection.min && (it.start <= selection.min || it.lettersStart < selection.max) }

    fun runs(line: DraftLine): List<DraftRun> {
        val starts = (line.lettersStart until line.end).filter { it == line.lettersStart || formats[it] != formats[it - 1] }
        return starts.zip(starts.drop(1) + line.end) { start, end -> DraftRun(start, end, formats[start], line.kind) }
    }

    fun lineAt(at: Int) = lines.last { it.start <= at }

    fun replaced(from: Int, to: Int, by: String, format: Format) = replaced(from, to, by, List(by.length) { format })

    /** Puts [by] in place of a part of the text, and the cursor after it. */
    fun replaced(from: Int, to: Int, by: String, byFormats: List<Format>) = Snapshot(
        text.replaceRange(from, to, by),
        formats.subList(0, from) + byFormats + formats.subList(to, formats.size),
        Selection(from + by.length, from + by.length),
    ).withoutStrayMarkers().withCursorInLine()

    /** Two lines that became one leave the marker of the second in the middle of it. */
    private fun withoutStrayMarkers(): Snapshot {
        val strays = text.indices.filter { it > 0 && text[it].isMarker() && text[it - 1] != '\n' }.toSet()
        if (strays.isEmpty()) return this
        fun moved(at: Int) = at - strays.count { it < at }
        return Snapshot(
            text.filterIndexed { index, _ -> index !in strays },
            formats.filterIndexed { index, _ -> index !in strays },
            Selection(moved(selection.start), moved(selection.end)),
        )
    }

    /**
     * Moves a cursor that is in front of a marker behind it, or with [stepLeft] to the end of the line above, if there is one.
     * What is chosen does not begin in front of a marker either, as it does after a triple click.
     */
    fun withCursorInLine(stepLeft: Boolean = false): Snapshot {
        fun isInFront(at: Int) = text.getOrNull(at)?.isMarker() == true
        val end = if (!isInFront(selection.end)) selection.end else if (stepLeft && selection.end > 0) selection.end - 1 else selection.end + 1
        val start = if (selection.isEmpty) end else if (isInFront(selection.start)) selection.start + 1 else selection.start
        return copy(selection = Selection(start, end))
    }

    /**
     * Deletes a part of the text. A line that is deleted with its line break leaves the next one what it is. Of any other lines,
     * the first one stays what it is, unless it is only its marker that is deleted.
     */
    fun without(from: Int, to: Int): Snapshot {
        val first = lineAt(from)
        val last = lineAt(to)
        return when {
            from == to -> copy(selection = Selection(from, from)).withCursorInLine()
            first != last && from <= first.lettersStart && to <= last.lettersStart -> replaced(first.start, last.start, "", Format())
            to > first.lettersStart -> replaced(maxOf(from, first.lettersStart), to, "", Format())
            else -> replaced(from, to, "", Format())
        }
    }

    /** Puts [letters] in place of a part of the text. */
    fun withTyped(from: Int, to: Int, letters: String, format: Format): Snapshot {
        val open = without(from, to)
        return if (letters.isEmpty()) open else open.replaced(open.selection.end, open.selection.end, letters, format)
    }

    fun withEnter(from: Int, to: Int, format: Format): Snapshot {
        val open = without(from, to)
        val at = open.selection.end
        val line = open.lineAt(at)
        if (from == to && line.kind == ParagraphKind.BULLET && line.lettersStart == line.end) return replaced(line.start, line.end, "", format)
        val next = if (line.kind == ParagraphKind.HEADING && at == line.end) ParagraphKind.BODY else line.kind
        return open.replaced(at, at, "\n" + next.marker, format)
    }

    /** The same words stay chosen. */
    fun withKind(changed: List<DraftLine>, kind: ParagraphKind): Snapshot = changed.asReversed().fold(this) { snapshot, line ->
        val more = kind.marker.length - line.kind.marker.length
        fun moved(at: Int) = if (at < line.start) at else maxOf(at + more, line.start + kind.marker.length)
        snapshot.replaced(line.start, line.lettersStart, kind.marker, Format())
            .copy(selection = Selection(moved(snapshot.selection.start), moved(snapshot.selection.end)))
    }

    /**
     * Puts [document] in place of what is chosen. Its first paragraph becomes a part of the line it comes in, unless that is an empty,
     * ordinary one. If it ends with a line break, what follows it stays what it is, and in front of a line it comes in whole.
     */
    fun withPasted(document: FormattedText): Snapshot {
        val open = without(selection.min, selection.max)
        val at = open.selection.end
        val line = open.lineAt(at)
        val pasted = snapshotOf(document)
        val endsWithBreak = pasted.text.endsWith('\n')
        if (endsWithBreak && at == line.lettersStart) return open.replaced(line.start, line.start, pasted.text, pasted.formats)
        val staysItself = line.kind == ParagraphKind.BODY && line.start == line.end
        val from = if (staysItself) 0 else pasted.lines.first().lettersStart
        val after = if (endsWithBreak) line.kind.marker else ""
        return open.replaced(at, at, pasted.text.drop(from) + after, pasted.formats.drop(from) + List(after.length) { Format() })
    }

    /**
     * What is chosen, as a text of its own. Its first line is a heading or a bullet only if all of that line is chosen,
     * and it ends with a line break if nothing but the beginning of its last line is.
     */
    val chosen: FormattedText
        get() {
            if (selection.isEmpty) return FormattedText()
            val first = lineAt(selection.min)
            val last = lineAt(selection.max)
            val isWhole = selection.min <= first.lettersStart && selection.max >= first.end
            val from = if (isWhole) first.start else selection.min
            val to = if (last != first && selection.max <= last.lettersStart) last.start else selection.max
            return Snapshot(text.substring(from, to), formats.subList(from, to), Selection(0, 0)).document
        }

    fun formatted(change: (Format) -> Format) =
        copy(formats = formats.mapIndexed { index, format -> if (index in selection.min until selection.max) change(format) else format })

    /** The format in which the person goes on writing. On an empty line it is the one in which they pressed Enter. */
    fun formatForTyping(): Format {
        chosenLetters.firstOrNull()?.let { return formats[it] }
        val line = lineAt(selection.min)
        return when {
            selection.min > line.lettersStart -> formats[selection.min - 1]
            line.lettersStart < line.end -> formats[line.lettersStart]
            line.start > 0 -> formats[line.start - 1]
            else -> Format()
        }
    }
}

private fun snapshotOf(document: FormattedText): Snapshot {
    val text = StringBuilder()
    val formats = mutableListOf<Format>()
    fun add(part: String, format: Format = Format()) {
        text.append(part)
        repeat(part.length) { formats += format }
    }
    document.paragraphs.forEachIndexed { index, paragraph ->
        if (index > 0) add("\n")
        add(paragraph.kind.marker)
        for (run in paragraph.runs) add(run.text, run.format)
    }
    return Snapshot(text.toString(), formats, Selection(0, 0)).withCursorInLine()
}

private val lineBreak = Regex("\\R")

private const val UNDO_STEPS = 200

/** What the person does letter by letter. Several of the same are undone together. */
private enum class ByLetter { TYPING, DELETING }

/**
 * What the person is writing in a text field. Nothing changes a Draft: each thing they do makes the next one.
 * Places in it, as in a [Selection], are counted in its [text], which has characters that cannot be seen.
 */
class Draft private constructor(
    private val now: Snapshot,
    /** What was asked for with nothing chosen, for the letters that are typed next. */
    private val nextFormat: Format? = null,
    private val past: List<Snapshot> = emptyList(),
    private val future: List<Snapshot> = emptyList(),
    private val lastStep: ByLetter? = null,
) {
    constructor(document: FormattedText) : this(snapshotOf(document))

    val document: FormattedText get() = now.document
    val text: String get() = now.text
    val selection: Selection get() = now.selection
    val lines: List<DraftLine> get() = now.lines
    val runs: List<DraftRun> get() = lines.flatMap(now::runs)

    /** What is chosen, to be copied. */
    val chosen: FormattedText get() = now.chosen

    private val formatForTyping get() = nextFormat ?: now.formatForTyping()

    /** How all that is chosen is written or, if nothing is, what is typed next. */
    private val chosenFormats: Set<Format> by lazy {
        now.chosenLetters.let { chosen -> if (chosen.isEmpty()) setOf(formatForTyping) else chosen.mapTo(mutableSetOf()) { now.formats[it] } }
    }

    /** Whether all that is chosen is bold or, if nothing is, what is typed next. The same goes for the rest of the format. */
    val isBold: Boolean get() = chosenFormats.all { it.bold }
    val isItalic: Boolean get() = chosenFormats.all { it.italic }
    val isUnderlined: Boolean get() = chosenFormats.all { it.underline }

    /** Null if what is chosen is not all in one ink. */
    val ink: Ink? get() = chosenFormats.map { it.ink }.distinct().singleOrNull()

    /** Null if what is chosen is not all of one size. */
    val letterSize: LetterSize? get() = chosenFormats.map { it.size }.distinct().singleOrNull()

    /** What the chosen lines are, or [ParagraphKind.BODY] if they are not all the same. */
    val kind: ParagraphKind get() = now.chosenLines.map { it.kind }.distinct().singleOrNull() ?: ParagraphKind.BODY

    /**
     * Moves the cursor, or chooses a part of the text. If the cursor is then in front of the beginning of a heading or a bullet,
     * it is put at its beginning or, if it came there by one [stepLeft], at the end of the line above.
     */
    fun select(selection: Selection, stepLeft: Boolean = false): Draft {
        val moved = now.copy(selection = selection).withCursorInLine(stepLeft)
        return if (moved.selection == this.selection) this else Draft(moved, null, past, future)
    }

    /** Puts [letters] in place of a part of the text, as a key press does. */
    fun type(from: Int, to: Int, letters: String): Draft {
        if (letters == "\n") return next(now.withEnter(from, to, formatForTyping))
        if (letters.contains(lineBreak)) return select(Selection(from, to)).paste(letters)
        val written = letters.filterNot { it.isMarker() }
        val step = when {
            from == to && written.codePointCount(0, written.length) == 1 -> ByLetter.TYPING
            written.isEmpty() && text.codePointCount(from, to) == 1 -> ByLetter.DELETING
            else -> null
        }
        val beginsWord = step == ByLetter.TYPING && from > 0 && text[from - 1].isWhitespace() && !written.first().isWhitespace()
        val typed = now.withTyped(from, to, written, formatForTyping)
        // A slip of the first letter does not take away the format that was asked for.
        val keepsFormat = step == ByLetter.DELETING && typed.lineAt(typed.selection.end).let { it.lettersStart == it.end }
        return next(typed, step, joins = step != null && step == lastStep && !beginsWord, nextFormat = formatForTyping.takeIf { keepsFormat })
    }

    fun selectAll(): Draft = select(Selection(0, text.length))

    fun deleteChosen(): Draft = if (selection.isEmpty) this else type(selection.min, selection.max, "")

    /** Puts [document] in place of what is chosen. */
    fun paste(document: FormattedText): Draft = if (document.paragraphs.isEmpty()) this else next(now.withPasted(document))

    /** Puts text from another program in place of what is chosen. */
    fun paste(plain: String): Draft {
        val format = formatForTyping
        val lines = plain.split(lineBreak).map { line -> line.filterNot { it.isMarker() } }
        return paste(
            FormattedText(
                lines.map { line ->
                    val letters = line.removePrefix(PLAIN_BULLET)
                    val kind = if (letters == line) ParagraphKind.BODY else ParagraphKind.BULLET
                    Paragraph(kind, if (letters.isEmpty()) emptyList() else listOf(Run(letters, format)))
                },
            ),
        )
    }

    fun toggleBold(): Draft = isBold.let { was -> format { it.copy(bold = !was) } }

    fun toggleItalic(): Draft = isItalic.let { was -> format { it.copy(italic = !was) } }

    fun toggleUnderline(): Draft = isUnderlined.let { was -> format { it.copy(underline = !was) } }

    fun withInk(ink: Ink): Draft = if (ink == this.ink) this else format { it.copy(ink = ink) }

    fun withLetterSize(size: LetterSize): Draft = if (size == letterSize) this else format { it.copy(size = size) }

    /** Changes what is chosen or, if nothing is, what is typed next. */
    private fun format(change: (Format) -> Format): Draft =
        if (now.chosenLetters.isEmpty()) Draft(now, change(formatForTyping), past, future) else next(now.formatted(change))

    /** Makes the chosen lines headings or bullets or, if they already are, ordinary lines. */
    fun toggleKind(kind: ParagraphKind): Draft {
        val chosen = now.chosenLines
        val to = if (chosen.all { it.kind == kind }) ParagraphKind.BODY else kind
        return next(now.withKind(chosen, to), nextFormat = nextFormat)
    }

    /** Takes back the last thing that was done, or a word or a deletion that was done letter by letter. */
    fun undo(): Draft = if (past.isEmpty()) this else Draft(past.last(), null, past.dropLast(1), future + now)

    /** Does again what was undone last. */
    fun redo(): Draft = if (future.isEmpty()) this else Draft(future.last(), null, past + now, future.dropLast(1))

    /** What the person did last [joins] what they did before it if the two are undone together. */
    private fun next(next: Snapshot, step: ByLetter? = null, joins: Boolean = false, nextFormat: Format? = null): Draft {
        val before = if (joins) past else (past + now).takeLast(UNDO_STEPS)
        return Draft(next, nextFormat, before, emptyList(), step)
    }
}
