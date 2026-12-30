package tarottwin.core

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours

class JournalTest : AuthoredContent() {
    private var now = LocalDateTime.of(2026, 12, 27, 21, 15)

    @Test
    fun `a Reading is called after its Spread and its date until the person names it`() {
        val core = openCore(now = { now })
        val reading = core.reading("Two Paths")
        assertEquals("Two Paths, 27 December 2026", core.getReading(reading).title)

        assertEquals("Leaving the coast", core.renameReading(reading, "Leaving\nthe coast").title)
        assertEquals("Leaving the coast", core.getReading(reading).title)

        assertEquals("Two Paths, 27 December 2026", core.renameReading(reading, " ").title)
    }

    @Test
    fun `a Reading has the date on which it is started until the person changes it, and its default name follows`() {
        val core = openCore(now = { now })
        val reading = core.reading("Two Paths")
        assertEquals(LocalDate.of(2026, 12, 27), core.getReading(reading).date)

        val changed = core.setReadingDate(reading, LocalDate.of(2025, 3, 1))

        assertEquals(LocalDate.of(2025, 3, 1), changed.date)
        assertEquals("Two Paths, 1 March 2025", changed.title)
        assertEquals(changed, core.getReading(reading))
        assertEquals(LocalDateTime.of(2026, 12, 27, 21, 15), changed.started)
    }

    @Test
    fun `Readings are listed by date, the newest first, and those of one day by when they were started`() {
        val core = openCore(now = { now })
        val (morning, evening, other) = listOf("2026-12-27T09:00", "2026-12-27T21:00", "2026-12-29T12:00").map {
            now = LocalDateTime.parse(it)
            core.reading("Two Paths")
        }
        assertEquals(listOf(other, evening, morning), core.listReadings().map { it.id })

        core.setReadingDate(other, LocalDate.of(2026, 12, 26))
        assertEquals(listOf(evening, morning, other), core.listReadings().map { it.id })

        // It was started last.
        core.setReadingDate(other, LocalDate.of(2026, 12, 27))
        assertEquals(listOf(other, evening, morning), core.listReadings().map { it.id })
    }

    @Test
    fun `search finds what is written in a Reading's name, Reading Question, Notes and Position notes`() {
        val core = openCore(now = { now })
        val named = core.reading("Two Paths").also { core.renameReading(it, "Leaving the coast") }
        val asking = core.reading("Year Ahead").also { core.writeQuestion(it, "What about\nthe harbour?") }
        val noted = core.reading("Year Ahead").also {
            // The bold letters are in the middle of a word.
            core.writeNotes(it, bullet(Run("A light"), Run("hou", Format(bold = true)), Run("se")))
        }
        val positionNoted = core.reading("Year Ahead").also { core.writePositionNote(it, 1, bullet(Run("Still water"))) }

        fun found(text: String) = core.findReadings(text).map { it.id }
        assertEquals(listOf(named), found("coast"))
        assertEquals(listOf(asking), found("harbour"))
        // The search is on one line, but the question is not.
        assertEquals(listOf(asking), found("about the harbour"))
        assertEquals(listOf(noted), found("lighthouse"))
        assertEquals(listOf(positionNoted), found("still wat"))
        assertEquals(listOf(named), found("  LEAVING "))
        assertEquals(emptyList(), found("mountain"))
        // The dot of a bullet is not something the person wrote.
        assertEquals(emptyList(), found("•"))
    }

    @Test
    fun `search finds a Reading by its default name only until it has another`() {
        val core = openCore(now = { now })
        val reading = core.reading("Two Paths")
        assertEquals(listOf(reading), core.findReadings("paths, 27 december").map { it.id })

        core.renameReading(reading, "Leaving")

        assertEquals(emptyList(), core.findReadings("paths"))
    }

    @Test
    fun `what search finds is in the order of the Journal, and searching for nothing finds every Reading`() {
        val core = openCore(now = { now })
        val (first, second, third) = listOf("Two Paths", "Year Ahead", "Two Paths").map {
            now = now.plusDays(1)
            core.reading(it)
        }

        assertEquals(listOf(third, first), core.findReadings("two").map { it.id })
        assertEquals(listOf(third, second, first), core.findReadings(" ").map { it.id })
    }

    @Test
    fun `a deleted Reading is gone, and its document with it, and the others stay`() {
        val core = openCore(saveDelay = 1.hours, now = { now })
        val (deleted, kept) = List(2) { core.reading("Two Paths") }
        core.save()

        core.deleteReading(deleted)

        assertEquals(listOf(kept), core.listReadings().map { it.id })
        assertFailsWith<IllegalArgumentException> { core.getReading(deleted) }
        core.save()
        assertEquals(listOf("$kept.json"), data.resolve("readings").listDirectoryEntries().map { it.name })
        assertEquals(listOf(kept), openCore().listReadings().map { it.id })
    }

    @Test
    fun `a Reading that is deleted before it was ever saved is not saved afterwards`() {
        val core = openCore(saveDelay = 1.hours)
        val reading = core.reading("Two Paths")

        core.deleteReading(reading)
        core.save()

        assertEquals(emptyList(), openCore().listReadings())
    }

    @Test
    fun `deleting a Reading is saved by itself shortly afterwards`() {
        val core = openCore()
        val reading = core.reading("Two Paths")
        core.save()

        core.deleteReading(reading)

        waitUntil("the Reading is gone") { openCore().listReadings().isEmpty() }
    }

    @Test
    fun `deleting a Reading that does not exist says which one`() {
        val failure = assertFailsWith<IllegalArgumentException> { openCore().deleteReading("lost") }

        assertEquals("There is no Reading \"lost\"", failure.message)
    }

    /** Starts a Reading from a new Spread with this name and one Position, and returns its id. */
    private fun Core.reading(spread: String): String {
        val id = createSpread().id
        renameSpread(id, spread)
        addPosition(id)
        return startReading(id).id
    }

    private fun bullet(vararg runs: Run) = FormattedText(listOf(Paragraph(ParagraphKind.BULLET, runs.toList())))
}
