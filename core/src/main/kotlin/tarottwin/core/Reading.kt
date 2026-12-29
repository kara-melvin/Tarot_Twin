package tarottwin.core

import java.time.LocalDateTime

/**
 * One sitting with the cards. Its [id] is permanent. [spreadName] and [positions] are its own copy of what the
 * Spread was when the Reading was started, so nothing that happens to the Spread afterwards changes them.
 * [started] is by the clock on the person's wall. [cards] are the Cards placed so far, by the numbers of their Positions.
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
) {
    init {
        val numbers = positions.map { it.number }
        require(numbers.containsAll(cards.keys)) { "A Card is in a Position that does not exist" }
        require(numbers.containsAll(positionNotes.keys)) { "A note is on a Position that does not exist" }
        require(cards.values.distinctBy { it.cardId }.size == cards.size) { "A Card is placed twice" }
    }

    /** What to call the Spread it was started from, which the person may not have named. */
    val spreadTitle: String get() = spreadTitle(spreadName)
}

/** A Card as it came out in a [Reading]. */
data class PlacedCard(val cardId: String, val orientation: Orientation)
