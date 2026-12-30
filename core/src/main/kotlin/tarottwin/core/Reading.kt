package tarottwin.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val wholeDate = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** A date as a person reads it, such as "27 December 2026". */
val LocalDate.inWords: String get() = wholeDate.format(this)

/**
 * One sitting with the cards. Its [id] is permanent. [spreadName] and [positions] are its own copy of what the
 * Spread was when the Reading was started, so nothing that happens to the Spread afterwards changes them.
 * [started] is by the clock on the person's wall. [date] is the day it belongs to, which the person can change.
 * [cards] are the Cards placed so far, by the numbers of their Positions.
 * A Card is in it at most once. [question] is what the person asks the cards, if anything. [notes] are their own writing about
 * the whole of it, and [positionNotes] about single Positions, by their numbers; a Position without a note is not among them.
 */
data class Reading(
    val id: String,
    val started: LocalDateTime,
    val spreadName: String,
    val positions: List<Position>,
    val cards: Map<Int, PlacedCard> = emptyMap(),
    val notes: FormattedText = FormattedText(),
    val question: String = "",
    val positionNotes: Map<Int, FormattedText> = emptyMap(),
    val name: String = "",
    val date: LocalDate = started.toLocalDate(),
) {
    init {
        val numbers = positions.map { it.number }
        require(numbers.containsAll(cards.keys)) { "A Card is in a Position that does not exist" }
        require(numbers.containsAll(positionNotes.keys)) { "A note is on a Position that does not exist" }
        require(cards.values.distinctBy { it.cardId }.size == cards.size) { "A Card is placed twice" }
    }

    /** What to call the Spread it was started from, which the person may not have named. */
    val spreadTitle: String get() = spreadTitle(spreadName)

    /** Its [date] in words. */
    val day: String get() = date.inWords

    /** What it is called: after its Spread and its date, until the person gives it a name. */
    val title: String get() = name.ifBlank { "$spreadTitle, $day" }

    /** Whether [text] is in its [title] or in anything the person wrote in it, in capitals or not. A line break counts as a space. */
    internal fun contains(text: String): Boolean {
        val written = (positionNotes.values + notes).map { note -> note.paragraphs.joinToString(" ") { it.text } }
        return (written + title + question.onOneLine()).any { it.contains(text, ignoreCase = true) }
    }
}

/** A Card as it came out in a [Reading]. */
data class PlacedCard(val cardId: String, val orientation: Orientation)
