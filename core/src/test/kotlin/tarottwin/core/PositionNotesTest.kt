package tarottwin.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PositionNotesTest : AuthoredContent() {
    private val note = FormattedText(
        listOf(
            Paragraph(ParagraphKind.HEADING, listOf(Run("At first"))),
            Paragraph(ParagraphKind.BULLET, listOf(Run("so "), Run("still", Format(bold = true)))),
        ),
    )
    private val other = FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("Not yet.")))))

    @Test
    fun `each Position has a note of its own, and none at first`() {
        val core = openCore()
        val reading = core.reading(positions = 2)
        assertEquals(emptyMap(), core.getReading(reading).positionNotes)

        core.writePositionNote(reading, 2, note)
        val written = core.writePositionNote(reading, 1, other)

        assertEquals(mapOf(1 to other, 2 to note), written.positionNotes)
        assertEquals(written, core.getReading(reading))
        assertEquals(FormattedText(), written.notes)
    }

    @Test
    fun `a note of which nothing is left is gone`() {
        val core = openCore()
        val reading = core.reading(positions = 2)
        // An empty bullet and an empty line are nothing either.
        val nothing = listOf(FormattedText(), FormattedText(listOf(Paragraph(ParagraphKind.BULLET), Paragraph(ParagraphKind.BODY))))

        for (left in nothing) {
            core.writePositionNote(reading, 1, note)
            assertEquals(emptyMap(), core.writePositionNote(reading, 1, left).positionNotes)
        }
    }

    @Test
    fun `a note stays with its Position when the Card in it is placed, changed or cleared`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val core = openCore()
        val reading = core.reading(positions = 2)
        core.writePositionNote(reading, 1, note)

        assertEquals(mapOf(1 to note), core.placeCard(reading, 1, "the-star").positionNotes)
        assertEquals(mapOf(1 to note), core.placeCard(reading, 1, "eight-of-cups").positionNotes)
        assertEquals(mapOf(1 to note), core.clearPosition(reading, 1).positionNotes)
    }

    @Test
    fun `a note on a Position that does not exist is refused`() {
        val core = openCore()
        val reading = core.reading(positions = 2)

        for (number in listOf(0, 3)) {
            val failure = assertFailsWith<IllegalArgumentException> { core.writePositionNote(reading, number, note) }
            assertEquals("There is no Position $number", failure.message)
        }
        assertEquals(emptyMap(), core.getReading(reading).positionNotes)
    }

    @Test
    fun `notes are saved by themselves shortly after they are written, with their formatting`() {
        val core = openCore()
        val reading = core.reading(positions = 2)

        core.writePositionNote(reading, 2, note)

        waitUntil("the note is saved") { openCore().listReadings().any { it.positionNotes == mapOf(2 to note) } }
    }
}
