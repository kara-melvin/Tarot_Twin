package tarottwin.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a person does in a text field, and what is then written there. */
class DraftTest {
    @Test
    fun `what is typed is written where the cursor is`() {
        val draft = Draft(written("She by the water")).cursorAfter("She").type(" kneels")

        assertEquals(written("She kneels by the water"), draft.document)
        assertEquals(written("Two", "lines"), Draft(written("Two", "lines")).document)
        assertEquals(FormattedText(), Draft(written("a")).choose("a").type("").document)
    }

    @Test
    fun `bold makes the chosen words bold, and not bold if all of them are`() {
        val draft = Draft(written("She kneels *by* the water"))

        val bold = draft.choose("kneels by the").toggleBold()
        assertEquals(written("She *kneels by the* water"), bold.document)
        assertTrue(bold.isBold)

        val plain = bold.choose("by the").toggleBold()
        assertEquals(written("She *kneels *by the water"), plain.document)
        assertFalse(plain.isBold)
    }

    @Test
    fun `with nothing chosen, bold is for what is typed next, until the cursor is put elsewhere`() {
        val draft = Draft(written("She ")).cursorAfter("She ").toggleBold()
        assertTrue(draft.isBold)
        assertEquals(written("She "), draft.document)

        val typed = draft.type("kneels")
        assertEquals(written("She *kneels*"), typed.document)
        assertTrue(typed.isBold)
        assertEquals(written("She *kneels* down"), typed.toggleBold().type(" down").document)

        assertFalse(draft.cursorAfter("S").isBold)
    }

    @Test
    fun `italic and underline are switched on and off as bold is, and leave the rest of the format`() {
        val draft = Draft(written("She *kneels*")).choose("She kneels")

        val italic = draft.toggleItalic()
        assertTrue(italic.isItalic)
        assertEquals(listOf(Run("She ", Format(italic = true)), Run("kneels", Format(bold = true, italic = true))), italic.document.paragraphs.single().runs)
        val both = italic.choose("kneels").toggleUnderline()
        assertTrue(both.isUnderlined)
        assertFalse(both.choose("She kneels").isUnderlined)
        assertEquals(Run("kneels", Format(bold = true, italic = true, underline = true)), both.document.paragraphs.single().runs.last())
        assertEquals(draft.document, both.toggleUnderline().selectAll().toggleItalic().document)

        val typed = Draft(FormattedText()).toggleItalic().toggleUnderline().type("hope")
        assertEquals(listOf(Run("hope", Format(italic = true, underline = true))), typed.document.paragraphs.single().runs)
    }

    @Test
    fun `the chosen words get an ink and a size, which are unknown where they are not all the same`() {
        val draft = Draft(written("She *kneels*"))
        assertEquals(Ink.BLACK_BROWN, draft.ink)
        assertEquals(LetterSize.NORMAL, draft.letterSize)

        val rust = draft.choose("kneels").withInk(Ink.RUST).withLetterSize(LetterSize.LARGE)
        assertEquals(listOf(Run("She "), Run("kneels", Format(bold = true, ink = Ink.RUST, size = LetterSize.LARGE))), rust.document.paragraphs.single().runs)
        assertEquals(Ink.RUST, rust.ink)
        assertEquals(LetterSize.LARGE, rust.letterSize)
        assertNull(rust.selectAll().ink)
        assertNull(rust.selectAll().letterSize)

        val plain = rust.selectAll().withInk(Ink.BLACK_BROWN).withLetterSize(LetterSize.NORMAL)
        assertEquals(draft.document, plain.document)
    }

    @Test
    fun `with nothing chosen, an ink and a size are for what is typed next, also on the next line`() {
        val draft = Draft(written("She ")).cursorAfter("She ").withInk(Ink.NAVY).withLetterSize(LetterSize.SMALL)
        assertEquals(written("She "), draft.document)
        assertEquals(Ink.NAVY, draft.ink)

        val small = Format(ink = Ink.NAVY, size = LetterSize.SMALL)
        val typed = draft.type("kneels\nthere").document
        assertEquals(listOf(listOf(Run("She "), Run("kneels", small)), listOf(Run("there", small))), typed.paragraphs.map { it.runs })
    }

    @Test
    fun `an ink that was asked for stays so when the only letter written in it is deleted`() {
        val navy = Draft(FormattedText()).withInk(Ink.NAVY)

        assertEquals(Ink.NAVY, navy.type("x").backspace().ink)
        assertEquals(listOf(Run("y", Format(ink = Ink.NAVY))), navy.type("x").backspace().type("y").document.paragraphs.single().runs)
    }

    @Test
    fun `choosing the ink or the size that is there already is nothing to undo`() {
        val draft = Draft(written("She kneels")).choose("kneels").withInk(Ink.TEAL)

        assertEquals(written("She kneels"), draft.withInk(Ink.TEAL).withLetterSize(LetterSize.NORMAL).undo().document)
    }

    @Test
    fun `undo, copy and paste keep every kind of formatting`() {
        val format = Format(italic = true, underline = true, ink = Ink.PLUM, size = LetterSize.VERY_LARGE)
        val draft = Draft(FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("She "), Run("kneels", format)))))).choose("kneels")

        assertEquals(draft.document, draft.deleteChosen().undo().document)
        assertEquals(draft.document, draft.deleteChosen().paste(draft.chosen).document)
        assertEquals(draft.document, draft.deleteChosen().paste(FormattedText.decode(draft.chosen.encode())).document)
    }

    @Test
    fun `typing goes on in the format of the letter before the cursor`() {
        assertEquals(written("She *kneels* there"), Draft(written("She *kneel* there")).cursorAfter("kneel").type("s").document)
        assertEquals(written("*The* moon"), Draft(written("*A* moon")).choose("A").type("The").document)
    }

    @Test
    fun `a line becomes a heading or a bullet, and an ordinary line again`() {
        val draft = Draft(written("The Star", "*hope*")).cursorAfter("Star")

        val heading = draft.toggleKind(ParagraphKind.HEADING)
        assertEquals(written("# The Star", "*hope*"), heading.document)
        assertEquals(ParagraphKind.HEADING, heading.kind)
        assertEquals(written("# The Stars", "*hope*"), heading.type("s").document)

        val bullet = heading.toggleKind(ParagraphKind.BULLET)
        assertEquals(written("- The Star", "*hope*"), bullet.document)
        assertEquals(written("The Star", "*hope*"), bullet.toggleKind(ParagraphKind.BULLET).document)
    }

    @Test
    fun `every line that is touched by what is chosen becomes a bullet, unless all of them are`() {
        val draft = Draft(written("one", "- two", "three", "four"))

        val bullets = draft.choose("ne", "thr").toggleKind(ParagraphKind.BULLET)
        assertEquals(written("- one", "- two", "- three", "four"), bullets.document)
        // The same words are still chosen.
        assertEquals(written("- o*ne*", "- *two*", "- *thr*ee", "four"), bullets.toggleBold().document)
        assertEquals(written("one", "two", "three", "four"), bullets.toggleKind(ParagraphKind.BULLET).document)
        assertEquals(ParagraphKind.BODY, draft.choose("ne", "thr").kind)
    }

    @Test
    fun `a line of which nothing is chosen but its beginning is left as it is`() {
        val draft = Draft(written("one", "two"))

        assertEquals(written("- one", "two"), draft.select(Selection(0, 4)).toggleKind(ParagraphKind.BULLET).document)
    }

    @Test
    fun `an empty line can be made a bullet and then written in`() {
        val draft = Draft(FormattedText()).toggleKind(ParagraphKind.BULLET)

        assertEquals(written("- "), draft.document)
        assertEquals(written("- hope"), draft.type("hope").document)
    }

    @Test
    fun `Enter in a bullet starts another, and in an empty one ends the list`() {
        val another = Draft(written("- one")).cursorAfter("one").type("\n")
        assertEquals(written("- one", "- "), another.document)
        assertEquals(written("- one", "- two"), another.type("two").document)

        val ended = another.type("\n")
        assertEquals(written("- one", ""), ended.document)
        assertEquals(written("- one", "two"), ended.type("two").document)

        assertEquals(written("- one", "- two"), Draft(written("- one or two")).choose(" or ").type("\n").document)
    }

    @Test
    fun `Enter after a heading starts an ordinary line, and inside one makes two`() {
        assertEquals(written("# The Star", "hope"), Draft(written("# The Star")).cursorAfter("Star").type("\nhope").document)
        assertEquals(written("# The", "# Star"), Draft(written("# The Star")).choose(" ").type("\n").document)
    }

    @Test
    fun `Enter keeps the format`() {
        assertEquals(written("*one*", "*two*"), Draft(written("*one*")).cursorAfter("one").type("\ntwo").document)
        assertEquals(written("- *one*", "- *two*"), Draft(written("- *one*")).cursorAfter("one").type("\ntwo").document)
    }

    @Test
    fun `Backspace at the start of a bullet makes it an ordinary line, and there joins it to the line above`() {
        val draft = Draft(written("- one", "- two")).cursorBefore("two")

        val ordinary = draft.backspace()
        assertEquals(written("- one", "two"), ordinary.document)
        assertEquals(written("- onetwo"), ordinary.backspace().document)
    }

    @Test
    fun `deleting from the middle of one line to the middle of another joins them, whatever they are`() {
        assertEquals(written("# The hope"), Draft(written("# The Star", "between", "- a hope")).choose("Star", "a ").type("").document)
        // The Delete key, at the end of a line.
        val draft = Draft(written("one", "- two"))
        assertEquals(written("onetwo"), draft.type(3, 4, "").document)
    }

    @Test
    fun `the cursor is never in front of the beginning of a bullet, and one step to the left of it is the line above`() {
        val draft = Draft(written("one", "- two")).cursorBefore("two")
        val before = draft.selection.end - 1

        // The Home key, or a click beside the line.
        assertEquals(draft.selection, draft.select(Selection(before, before)).selection)
        assertEquals(draft.selection, draft.cursorAfter("two").select(Selection(before, before)).selection)
        assertEquals(Selection(3, 3), draft.select(Selection(before, before), stepLeft = true).selection)
        // With Shift, what was chosen stays chosen.
        val chosen = draft.cursorAfter("t").select(Selection(before + 2, before), stepLeft = false)
        assertEquals(Selection(before + 2, before + 1), chosen.selection)
        // There is no line above.
        val first = Draft(written("- one")).cursorBefore("one")
        assertEquals(first.selection, first.select(Selection(0, 0), stepLeft = true).selection)
        assertEquals(first.selection, Draft(written("- one")).selection)
    }

    @Test
    fun `the lines of a Draft say where they are and what they are, and its runs how they are written`() {
        val draft = Draft(written("# Star", "a *b*"))

        assertEquals(listOf(ParagraphKind.HEADING, ParagraphKind.BODY), draft.lines.map { it.kind })
        assertEquals(listOf("Star", "a b"), draft.lines.map { draft.text.substring(it.start, it.end).filter { letter -> letter in "Star ab" } })
        assertEquals(listOf("b"), draft.runs.filter { it.format.bold }.map { draft.text.substring(it.start, it.end) })
        assertEquals(listOf("Star"), draft.runs.filter { it.kind == ParagraphKind.HEADING }.map { draft.text.substring(it.start, it.end) })
    }

    @Test
    fun `bold that was asked for stays so when the line becomes a bullet`() {
        val draft = Draft(FormattedText()).toggleBold().toggleKind(ParagraphKind.BULLET)

        assertEquals(written("- *hope*"), draft.type("hope").document)
    }

    @Test
    fun `undo takes back one thing at a time with its formatting, and redo does it again`() {
        val start = Draft(written("The Star")).choose("Star")
        val bold = start.toggleBold()
        val bullet = bold.toggleKind(ParagraphKind.BULLET)
        val cut = bullet.type("")
        assertEquals(written("- The "), cut.document)

        assertEquals(bullet.document, cut.undo().document)
        assertEquals(bold.document, cut.undo().undo().document)
        val back = cut.undo().undo().undo()
        assertEquals(start.document, back.document)
        assertEquals(start.selection, back.selection)
        assertEquals(start.document, back.undo().document)

        assertEquals(bold.document, back.redo().document)
        assertEquals(cut.document, back.redo().redo().redo().redo().document)
        // Something new takes the place of what could be done again.
        assertEquals(written("The Moon"), back.type("Moon").redo().document)
    }

    @Test
    fun `undo takes back a word that was typed, and letters that were deleted one after the other`() {
        val typed = Draft(written("A")).cursorAfter("A").type(" bird flies")
        assertEquals(written("A bird "), typed.undo().document)
        // The space before the word was typed before it.
        assertEquals(written("A "), typed.undo().undo().document)
        assertEquals(written("A"), typed.undo().undo().undo().document)

        val deleted = typed.backspace().backspace().backspace()
        assertEquals(written("A bird fl"), deleted.document)
        assertEquals(written("A bird flies"), deleted.undo().document)

        // Moving the cursor in between makes them two things.
        val elsewhere = Draft(written("one")).cursorAfter("one").type("s").cursorAfter("n").type("n")
        assertEquals(written("ones"), elsewhere.undo().document)
    }

    @Test
    fun `what is copied keeps its formatting where it is pasted`() {
        val copied = Draft(written("# The Star", "She *kneels* there", "- hope")).choose("Star", "kneels").chosen
        assertEquals(written("Star", "She *kneels*"), copied)

        assertEquals(written("one Star", "She *kneels* two"), Draft(written("one  two")).cursorAfter("one ").paste(copied).document)
        assertEquals(written("Star", "She *kneels*"), Draft(written("one")).choose("one").paste(copied).document)
        assertEquals(FormattedText(), Draft(written("one")).chosen)
    }

    @Test
    fun `a heading or a bullet that is copied whole stays one on an empty line, and in another line joins it`() {
        val draft = Draft(written("# The Star", "- hope", "rest"))
        val heading = draft.choose("The Star").chosen
        val both = draft.choose("The Star", "hope").chosen
        assertEquals(written("# The Star", "- hope"), both)

        assertEquals(written("# The Star"), Draft(FormattedText()).paste(heading).document)
        assertEquals(written("- see The Star"), Draft(written("- see ")).cursorAfter("see ").paste(heading).document)
        assertEquals(written("- see The Star", "- hope!"), Draft(written("- see !")).cursorAfter("see ").paste(both).document)
        assertEquals(written("Star"), draft.choose("Star").chosen)
    }

    @Test
    fun `after pasting, the cursor is behind what was pasted, and undo takes all of it back`() {
        val draft = Draft(written("one two")).cursorAfter("one ").paste(written("*a*", "- b"))

        assertEquals(written("one *a*", "- btwo"), draft.document)
        assertEquals(written("one *a*", "- bctwo"), draft.type("c").document)
        assertEquals(written("one two"), draft.undo().document)
    }

    @Test
    fun `text from another program is written in the format of the letters around it, with its own lines and bullets`() {
        val draft = Draft(written("*one*")).cursorAfter("one")

        assertEquals(written("*one two*"), draft.paste(" two").document)
        assertEquals(written("*one two*", "- *three*", "*four*"), draft.paste(" two\r\n• three\rfour").document)
        // It can also come through the text field itself, for example when it is dragged there.
        assertEquals(written("*one*", "*two*"), draft.type(3, 3, "\ntwo").document)
    }

    @Test
    fun `invisible characters that mean something in a Draft are left out of text from another program`() {
        val markers = Draft(written("# a", "- b")).text.filter { it != 'a' && it != 'b' && it != '\n' }
        assertEquals(2, markers.length)

        assertEquals(written("one"), Draft(FormattedText()).paste("${markers}one").document)
        assertEquals(written("one"), Draft(FormattedText()).type(0, 0, "${markers}one").document)
    }

    @Test
    fun `a bullet of which all words are chosen stays one when they are replaced or cut, however they were chosen`() {
        val draft = Draft(written("one", "- two three"))
        // A triple click chooses the whole line, with its invisible beginning.
        val line = draft.lines.last()
        val tripleClick = draft.select(Selection(line.start, line.end))

        for (chosen in listOf(tripleClick, draft.choose("two three"))) {
            assertEquals(written("one", "- x"), chosen.type("x").document)
            assertEquals(written("one", "- "), chosen.deleteChosen().document)
            assertEquals(written("- two three"), chosen.chosen)
        }
        assertEquals(written("- "), Draft(written("- one", "# two")).selectAll().deleteChosen().document)
    }

    @Test
    fun `a line that is deleted with its line break leaves the next one what it is`() {
        for (next in listOf("two", "- two", "# two")) {
            val draft = Draft(written("# one", next))
            // Shift and the Down key, from the beginning of the line.
            val chosen = draft.select(Selection(draft.cursorBefore("one").selection.end, draft.cursorBefore("two").selection.end))

            assertEquals(written(next), chosen.deleteChosen().document)
            assertEquals(written("# one", ""), chosen.chosen)
            assertEquals(written("# one", next), chosen.deleteChosen().paste(chosen.chosen).document)
        }
        // The Delete key, on an empty line.
        assertEquals(written("- two"), Draft(written("", "- two")).type(0, 1, "").document)
    }

    @Test
    fun `a whole line that is pasted into the middle of a bullet leaves the rest of it a bullet`() {
        assertEquals(written("- tone", "- wo"), Draft(written("- two")).cursorAfter("t").paste(written("one", "")).document)
    }

    @Test
    fun `Enter replaces what is chosen, also from an empty bullet on`() {
        val draft = Draft(written("- ", "- two", "three"))
        val chosen = draft.select(Selection(draft.selection.end, draft.cursorAfter("two").selection.end))

        assertEquals(written("- ", "- ", "three"), chosen.type("\n").document)
        assertEquals(written("- ", "- "), Draft(written("- one")).choose("one").type("\n").document)
    }

    @Test
    fun `whatever is done, a Draft is what its document says, and undo leads back to the beginning`() {
        val random = Random(28)
        repeat(300) {
            val start = Draft(written("# The Star", "She *kneels* by", "- the *water*", "- "))
            var draft = start
            val done = mutableListOf<String>()
            repeat(40) {
                fun place() = random.nextInt(draft.text.length + 1)
                val (from, to) = listOf(place(), place()).sorted()
                val pasted = listOf(written("a"), written("- *a*", "b"), written("", "# c"), draft.chosen).random(random)
                val (what, next) = listOf<Pair<String, () -> Draft>>(
                    "select" to { draft.select(Selection(from, to), stepLeft = random.nextBoolean()) },
                    "select back" to { draft.select(Selection(to, from)) },
                    "type" to { draft.type(from, to, "x") },
                    "Enter" to { draft.type(from, to, "\n") },
                    "delete" to { draft.type(from, to, "") },
                    "bold" to { draft.toggleBold() },
                    "ink" to { draft.withInk(Ink.entries.random(random)) },
                    "heading" to { draft.toggleKind(ParagraphKind.HEADING) },
                    "bullet" to { draft.toggleKind(ParagraphKind.BULLET) },
                    "paste" to { draft.paste(pasted) },
                ).random(random)
                draft = next()
                done += "$what $from $to"

                assertEquals(draft.text, Draft(draft.document).text, "$done")
                assertEquals(draft.document, FormattedText.decode(draft.document.encode()), "$done")
                val cursor = draft.selection.end
                assertTrue(draft.lines.none { it.kind != ParagraphKind.BODY && it.start == cursor }, "The cursor is in front of a marker: $done")
            }
            repeat(done.size) { draft = draft.undo() }
            assertEquals(start.document, draft.document, "$done")
        }
    }

    /** Text with a paragraph for each line: a heading after "# ", a bullet after "- ". What is between asterisks is bold. */
    private fun written(vararg lines: String) = FormattedText(
        lines.map { line ->
            val kind = if (line.startsWith("# ")) ParagraphKind.HEADING else if (line.startsWith("- ")) ParagraphKind.BULLET else ParagraphKind.BODY
            val runs = line.removePrefix("# ").removePrefix("- ").split("*").mapIndexed { index, text -> Run(text, Format(bold = index % 2 == 1)) }
            Paragraph(kind, runs.filter { it.text.isNotEmpty() })
        },
    )

    private fun Draft.choose(words: String): Draft {
        val start = text.indexOf(words)
        check(start >= 0) { "\"$words\" is not in \"$text\"" }
        return select(Selection(start, start + words.length))
    }

    private fun Draft.choose(from: String, to: String): Draft = select(Selection(text.indexOf(from), text.indexOf(to) + to.length))

    private fun Draft.cursorBefore(words: String) = choose(words).run { select(Selection(selection.min, selection.min)) }

    private fun Draft.backspace() = type(selection.end - 1, selection.end, "")

    private fun Draft.cursorAfter(words: String) = choose(words).run { select(Selection(selection.max, selection.max)) }

    /** Types one letter after the other, as the keyboard does. No letters stand for the Delete key. */
    private fun Draft.type(letters: String): Draft {
        if (letters.isEmpty()) return type(selection.min, selection.max, "")
        return letters.fold(this) { draft, letter -> draft.type(draft.selection.min, draft.selection.max, "$letter") }
    }
}
