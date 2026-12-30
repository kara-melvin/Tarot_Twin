package tarottwin.core

import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours

class ReadingsTest : AuthoredContent() {
    @Test
    fun `a Reading started from a Spread has its name and its layout`() {
        val core = openCore()
        val spread = core.twoPaths()

        val reading = core.startReading(spread)

        assertEquals("Two Paths", reading.spreadTitle)
        assertEquals(twoPaths, reading.positions)
        assertEquals(reading, core.getReading(reading.id))
    }

    @Test
    fun `changing a Spread does not change a Reading started from it, before or after the app is opened again`() {
        val core = openCore()
        val spread = core.twoPaths()
        val reading = core.startReading(spread).id

        core.renameSpread(spread, "Three Paths")
        core.renamePosition(spread, 1, "Wait")
        core.setPositionMeaning(spread, 1, "How long?")
        core.movePosition(spread, 2, 300, 300)
        core.rotatePosition(spread, 2, 45)
        core.renumberPosition(spread, 1, to = 2)
        core.removePosition(spread, 1)
        core.addPosition(spread)

        for (opened in listOf(core, core.run { save(); openCore() })) {
            assertEquals("Two Paths", opened.getReading(reading).spreadTitle)
            assertEquals(twoPaths, opened.getReading(reading).positions)
        }
    }

    @Test
    fun `a Reading stays as it was when its Spread is deleted, before and after the app is opened again`() {
        val core = openCore()
        val spread = core.twoPaths()
        val reading = core.startReading(spread)
        core.deleteSpread(spread)
        assertEquals(reading, core.getReading(reading.id))
        core.save()

        val reopened = openCore()

        assertEquals(emptyList(), reopened.ownSpreads())
        assertEquals(reading, reopened.getReading(reading.id))
    }

    @Test
    fun `Readings are listed with the newest first, before and after the app is opened again`() {
        var now = LocalDateTime.of(2026, 12, 27, 9, 30)
        val core = openCore(now = { now })
        val spread = core.twoPaths()
        val started = listOf("2026-12-27T09:30", "2027-01-02T08:00", "2026-12-27T21:15:04.250").map(LocalDateTime::parse)
        for (time in started) {
            now = time
            assertEquals(time, core.startReading(spread).started)
        }

        val newestFirst = listOf("2027-01-02T08:00", "2026-12-27T21:15:04.250", "2026-12-27T09:30").map(LocalDateTime::parse)
        assertEquals(newestFirst, core.listReadings().map { it.started })
        core.save()
        assertEquals(newestFirst, openCore().listReadings().map { it.started })
    }

    @Test
    fun `there are no Readings at first`() {
        assertEquals(emptyList(), openCore().listReadings())
    }

    @Test
    fun `asking for a Reading that does not exist says which one`() {
        val failure = assertFailsWith<IllegalArgumentException> { openCore().getReading("lost") }

        assertEquals("There is no Reading \"lost\"", failure.message)
    }

    @Test
    fun `a Reading cannot be started from a Spread without Positions`() {
        val core = openCore()
        val spread = core.createSpread().id

        val failure = assertFailsWith<IllegalArgumentException> { core.startReading(spread) }

        assertEquals("The Spread has no Positions yet", failure.message)
        assertEquals(emptyList(), core.listReadings())
    }

    @Test
    fun `a new Reading is saved by itself shortly after it is started`() {
        val core = openCore()
        val reading = core.startReading(core.twoPaths())

        waitUntil("the Reading is saved") { openCore().listReadings() == listOf(reading) }
    }

    @Test
    fun `a Reading that cannot be saved is reported on closing, and does not keep the Spreads from being saved`() {
        val core = openCore(saveDelay = 1.hours)
        val spread = core.twoPaths()
        val reading = core.startReading(spread)
        // A folder in its place, which cannot be replaced by a file.
        savedDocument(reading.id).resolve("in the way").createDirectories()
        core.renameSpread(spread, "Three Paths")

        assertFailsWith<IOException> { core.save() }

        assertEquals(listOf("Three Paths"), openCore().ownSpreads().map { it.title })
        savedDocument(reading.id).toFile().deleteRecursively()
        core.save()
        assertEquals(listOf(reading), openCore().listReadings())
    }

    /** Saved Readings must open for ever, so the text in this test may only be added to, never changed. */
    @Test
    fun `a Reading in format 1, which had no Cards, opens`() {
        val saved = """{"format":1,"started":"2026-12-27T21:15:04.250","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards = emptyMap())), openCore().listReadings())
    }

    /** Neither may the text in this one. */
    @Test
    fun `a Reading in format 2, which had no Notes, opens`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val saved = """{"format":2,"started":"2026-12-27T21:15:04.250","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}],"cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"eight-of-cups","orientation":"reversed"}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        val cards = mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 2 to PlacedCard("eight-of-cups", Orientation.REVERSED))
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards, notes = FormattedText())), openCore().listReadings())
    }

    /** Nor may the text in this one. */
    @Test
    fun `a Reading in format 3, which had no Reading Question and no Position notes, opens`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val saved = """{"format":3,"started":"2026-12-27T21:15:04.250","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}],"cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"eight-of-cups","orientation":"reversed"}],"notes":[{"kind":"heading","runs":[{"text":"Leaving"}]},{"kind":"bullet","runs":[{"text":"the "},{"text":"moon","bold":true}]},{"kind":"body","runs":[]}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        val cards = mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 2 to PlacedCard("eight-of-cups", Orientation.REVERSED))
        val notes = FormattedText(
            listOf(
                Paragraph(ParagraphKind.HEADING, listOf(Run("Leaving"))),
                Paragraph(ParagraphKind.BULLET, listOf(Run("the "), Run("moon", Format(bold = true)))),
                Paragraph(ParagraphKind.BODY),
            ),
        )
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards, notes, question = "", positionNotes = emptyMap())), openCore().listReadings())
    }

    /** Nor in this one. */
    @Test
    fun `a Reading in format 4, whose only formatting of letters was bold, opens`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val saved = """{"format":4,"started":"2026-12-27T21:15:04.250","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}],"cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"eight-of-cups","orientation":"reversed"}],"notes":[{"kind":"heading","runs":[{"text":"Leaving"}]},{"kind":"bullet","runs":[{"text":"the "},{"text":"moon","bold":true}]},{"kind":"body","runs":[]}],"question":"Why \"now\"?","positionNotes":[{"position":1,"note":[{"kind":"bullet","runs":[{"text":"so "},{"text":"still","bold":true}]}]},{"position":2,"note":[{"kind":"body","runs":[{"text":"Not yet."}]}]}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        val cards = mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 2 to PlacedCard("eight-of-cups", Orientation.REVERSED))
        val notes = FormattedText(
            listOf(
                Paragraph(ParagraphKind.HEADING, listOf(Run("Leaving"))),
                Paragraph(ParagraphKind.BULLET, listOf(Run("the "), Run("moon", Format(bold = true)))),
                Paragraph(ParagraphKind.BODY),
            ),
        )
        val positionNotes = mapOf(
            1 to FormattedText(listOf(Paragraph(ParagraphKind.BULLET, listOf(Run("so "), Run("still", Format(bold = true)))))),
            2 to FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("Not yet."))))),
        )
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards, notes, "Why \"now\"?", positionNotes)), openCore().listReadings())
    }

    /** Nor in this one. */
    @Test
    fun `a Reading in format 5, which had no name and no date of its own, opens`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val saved = """{"format":5,"started":"2026-12-27T21:15:04.250","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}],"cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"eight-of-cups","orientation":"reversed"}],"notes":[{"kind":"heading","runs":[{"text":"Leaving","underline":true,"ink":"forest_green"}]},{"kind":"bullet","runs":[{"text":"the "},{"text":"moon","bold":true}]},{"kind":"body","runs":[]}],"question":"Why \"now\"?","positionNotes":[{"position":1,"note":[{"kind":"bullet","runs":[{"text":"so "},{"text":"still","bold":true,"italic":true,"size":"large"}]}]},{"position":2,"note":[{"kind":"body","runs":[{"text":"Not yet."}]}]}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        val cards = mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 2 to PlacedCard("eight-of-cups", Orientation.REVERSED))
        val notes = FormattedText(
            listOf(
                Paragraph(ParagraphKind.HEADING, listOf(Run("Leaving", Format(underline = true, ink = Ink.FOREST_GREEN)))),
                Paragraph(ParagraphKind.BULLET, listOf(Run("the "), Run("moon", Format(bold = true)))),
                Paragraph(ParagraphKind.BODY),
            ),
        )
        val positionNotes = mapOf(
            1 to FormattedText(listOf(Paragraph(ParagraphKind.BULLET, listOf(Run("so "), Run("still", Format(bold = true, italic = true, size = LetterSize.LARGE)))))),
            2 to FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("Not yet."))))),
        )
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards, notes, "Why \"now\"?", positionNotes, name = "", date = LocalDate.of(2026, 12, 27))), openCore().listReadings())
    }

    /** Nor in this one. */
    @Test
    fun `a Reading in format 6 opens, and is what the app writes`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        val saved = """{"format":6,"started":"2026-12-27T21:15:04.250","name":"The \"coast\"","date":"2026-12-24","spread":"Two Paths","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"Go","meaning":"","x":700,"y":650,"rotation":90}],"cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"eight-of-cups","orientation":"reversed"}],"notes":[{"kind":"heading","runs":[{"text":"Leaving","underline":true,"ink":"forest_green"}]},{"kind":"bullet","runs":[{"text":"the "},{"text":"moon","bold":true}]},{"kind":"body","runs":[]}],"question":"Why \"now\"?","positionNotes":[{"position":1,"note":[{"kind":"bullet","runs":[{"text":"so "},{"text":"still","bold":true,"italic":true,"size":"large"}]}]},{"position":2,"note":[{"kind":"body","runs":[{"text":"Not yet."}]}]}]}"""
        savedDocument("paths").writeText(saved)
        val started = LocalDateTime.of(2026, 12, 27, 21, 15, 4, 250_000_000)
        val cards = mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 2 to PlacedCard("eight-of-cups", Orientation.REVERSED))
        val notes = FormattedText(
            listOf(
                Paragraph(ParagraphKind.HEADING, listOf(Run("Leaving", Format(underline = true, ink = Ink.FOREST_GREEN)))),
                Paragraph(ParagraphKind.BULLET, listOf(Run("the "), Run("moon", Format(bold = true)))),
                Paragraph(ParagraphKind.BODY),
            ),
        )
        val positionNotes = mapOf(
            1 to FormattedText(listOf(Paragraph(ParagraphKind.BULLET, listOf(Run("so "), Run("still", Format(bold = true, italic = true, size = LetterSize.LARGE)))))),
            2 to FormattedText(listOf(Paragraph(ParagraphKind.BODY, listOf(Run("Not yet."))))),
        )
        assertEquals(listOf(Reading("paths", started, "Two Paths", twoPaths, cards, notes, "Why \"now\"?", positionNotes, "The \"coast\"", LocalDate.of(2026, 12, 24))), openCore().listReadings())

        val core = openCore(now = { started })
        val reading = core.startReading(core.twoPaths()).id
        // Not in the order of their Positions, in which they are saved.
        core.placeCard(reading, 2, "eight-of-cups", Orientation.REVERSED)
        core.placeCard(reading, 1, "the-star")
        core.writeNotes(reading, notes)
        core.writeQuestion(reading, "Why \"now\"?")
        for (number in listOf(2, 1)) core.writePositionNote(reading, number, positionNotes.getValue(number))
        core.renameReading(reading, "The \"coast\"")
        core.setReadingDate(reading, LocalDate.of(2026, 12, 24))
        core.save()
        assertEquals(saved, savedDocument(reading).readText())
    }

    @Test
    fun `a Reading from a newer version of the app and damaged ones are reported and left as they are, and the others open`() {
        authorCard("the-star.md", theStar)
        val core = openCore()
        val reading = core.startReading(core.twoPaths())
        core.save()
        fun withCards(cards: String) = """{"format":2,"started":"2026-12-27T21:15","spread":"","positions":[{"name":"","meaning":"","x":700,"y":650,"rotation":0},{"name":"","meaning":"","x":200,"y":650,"rotation":0}]$cards}"""
        fun withWriting(writing: String) = withCards(""","cards":[],"notes":[]$writing""").replace("\"format\":2", "\"format\":4")
        fun withName(name: String) = withWriting(""","question":"","positionNotes":[]$name""").replace("\"format\":4", "\"format\":6")
        val newer = "A Reading was saved by a newer version of Tarot Twin, so this version cannot open it. (unopened.json)"
        val damaged = "A saved Reading is damaged or cannot be read. (unopened.json)"
        val unopened = listOf(
            """{"format":7,"journal":[]}""" to newer,
            "" to damaged,
            """{"format":1}""" to damaged,
            """{"format":1,"started":"yesterday","spread":"","positions":[]}""" to damaged,
            """{"format":1,"started":"2026-12-27T21:15","positions":[]}""" to damaged,
            """{"format":1,"started":"2026-12-27T21:15","spread":""}""" to damaged,
            """{"format":1,"started":"2026-12-27T21:15","spread":"","positions":[{"name":"","meaning":"","x":1,"y":1}]}""" to damaged,
            withCards("") to damaged,
            withCards(""","cards":[{"position":3,"card":"the-star","orientation":"upright"}]""") to damaged,
            withCards(""","cards":[{"position":1,"card":"the-comet","orientation":"upright"}]""") to damaged,
            withCards(""","cards":[{"position":1,"card":"the-star","orientation":"sideways"}]""") to damaged,
            withCards(""","cards":[{"position":1,"card":"the-star","orientation":"upright"},{"position":2,"card":"the-star","orientation":"upright"}]""") to damaged,
            withWriting(""","positionNotes":[]""") to damaged,
            withWriting(""","question":"Why?"""") to damaged,
            withWriting(""","question":"","positionNotes":[{"position":3,"note":[]}]""") to damaged,
            withWriting(""","question":"","positionNotes":[{"position":1,"note":"still"}]""") to damaged,
            withWriting(""","question":"","positionNotes":[{"position":1,"note":[]},{"position":1,"note":[]}]""") to damaged,
            withName("") to damaged,
            withName(""","name":""""") to damaged,
            withName(""","date":"2026-12-27"""") to damaged,
            withName(""","name":"","date":"yesterday"""") to damaged,
        )
        for ((text, problem) in unopened) {
            savedDocument("unopened").writeText(text)

            val reopened = openCore()

            assertEquals(listOf(reading), reopened.listReadings(), text)
            assertEquals(listOf(problem), reopened.unopenedReadings, text)
            assertEquals(emptyList(), reopened.unopenedSpreads, text)
            reopened.save()
            assertEquals(text, savedDocument("unopened").readText())
        }
    }

    private fun savedDocument(id: String) = data.resolve("readings").createDirectories().resolve("$id.json")

    private val twoPaths = listOf(
        Position(1, "Stay", "What \"no\" asks.\nOf me.", 700, 650, rotation = 0),
        Position(2, "Go", "", 700, 650, rotation = 90),
    )

    /** Makes the Spread whose Positions are [twoPaths], and returns its id. */
    private fun Core.twoPaths(): String {
        val id = createSpread().id
        renameSpread(id, "Two Paths")
        repeat(2) { addPosition(id) }
        renamePosition(id, 1, "Stay")
        setPositionMeaning(id, 1, "What \"no\" asks.\nOf me.")
        renamePosition(id, 2, "Go")
        for (number in 1..2) movePosition(id, number, 700, 650)
        rotatePosition(id, 2, 90)
        return id
    }
}
