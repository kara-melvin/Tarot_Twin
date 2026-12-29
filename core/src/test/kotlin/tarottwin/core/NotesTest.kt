package tarottwin.core

import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NotesTest : AuthoredContent() {
    private val notes = FormattedText(
        listOf(
            Paragraph(ParagraphKind.HEADING, listOf(Run("What I see"))),
            Paragraph(ParagraphKind.BODY, listOf(Run("She "), Run("kneels", Format(bold = true)), Run(" by \"the\" water."))),
            Paragraph(ParagraphKind.BODY),
            Paragraph(ParagraphKind.BULLET, listOf(Run("A bird 🐦", Format(bold = true)))),
            Paragraph(ParagraphKind.BULLET),
        ),
    )

    @Test
    fun `a new Reading has no Notes`() {
        val core = openCore()

        assertEquals(FormattedText(), core.getReading(core.reading()).notes)
    }

    @Test
    fun `formatted Notes are there when the app is opened again`() {
        val core = openCore()
        val reading = core.reading()

        assertEquals(notes, core.writeNotes(reading, notes).notes)
        core.save()

        assertEquals(notes, openCore().getReading(reading).notes)
    }

    @Test
    fun `every kind of formatting is there when the app is opened again`() {
        val kinds = listOf(Format(bold = true), Format(italic = true), Format(underline = true)) +
            Ink.entries.map { Format(ink = it) } + LetterSize.entries.map { Format(size = it) } +
            Format(bold = true, italic = true, underline = true, ink = Ink.OXBLOOD, size = LetterSize.LARGE)

        for (format in kinds) {
            val core = openCore()
            val reading = core.reading()
            val written = FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("She "), Run("kneels", format)))))
            core.writeNotes(reading, written)
            core.writePositionNote(reading, 1, written)
            core.save()

            val reopened = openCore().getReading(reading)
            assertEquals(written, reopened.notes)
            assertEquals(written, reopened.positionNotes[1])
        }
    }

    @Test
    fun `Notes are saved by themselves shortly after they are written`() {
        val core = openCore()
        val reading = core.reading()

        core.writeNotes(reading, notes)

        waitUntil("the Notes are saved") { openCore().listReadings().any { it.notes == notes } }
    }

    @Test
    fun `placing a Card leaves the Notes as they are`() {
        authorCard("the-star.md", theStar)
        val core = openCore()
        val reading = core.reading()
        core.writeNotes(reading, notes)

        assertEquals(notes, core.placeCard(reading, 1, "the-star").notes)
    }

    @Test
    fun `the plain text of Notes has a line for each paragraph, and dots for bullets`() {
        assertEquals("What I see\nShe kneels by \"the\" water.\n\n• A bird 🐦\n• ", notes.plain)
    }

    @Test
    fun `Notes can be passed on as a text of their own, and anything else is refused`() {
        assertEquals(notes, FormattedText.decode(notes.encode()))

        for (other in listOf("", "What I see", "{}", """[{"kind":"table"}]""")) {
            assertFailsWith<IllegalArgumentException>(other) { FormattedText.decode(other) }
        }
    }

    @Test
    fun `a Reading whose Notes are damaged is reported and left as it is`() {
        val core = openCore()
        val reading = core.reading()
        core.save()
        val file = data.resolve("readings/$reading.json")
        val whole = file.readText()
        val damaged = listOf(
            "",
            ""","notes":"She kneels"""",
            ""","notes":[{"kind":"table","runs":[]}]""",
            ""","notes":[{"kind":"body"}]""",
            ""","notes":[{"kind":"body","runs":[{"bold":true}]}]""",
            ""","notes":[{"kind":"body","runs":[{"text":"a","bold":"yes"}]}]""",
            ""","notes":[{"kind":"body","runs":[{"text":"two\nlines"}]}]""",
            ""","notes":[{"kind":"body","runs":[{"text":"a","ink":"gold"}]}]""",
            ""","notes":[{"kind":"body","runs":[{"text":"a","size":28}]}]""",
        )
        for (notes in damaged) {
            val text = whole.replace(""","notes":[]""", notes)
            file.writeText(text)

            val reopened = openCore()

            assertEquals(listOf("A saved Reading is damaged or cannot be read. ($reading.json)"), reopened.unopenedReadings, notes)
            assertEquals(text, file.readText())
        }
    }
}
