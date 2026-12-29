package tarottwin.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/** Format 1 had no Cards, and format 2 no Notes. */
private const val FORMAT = 3

/** The saved Readings: one document each. The Cards in them are among [cardIds]. */
internal class ReadingFiles(dataFolder: Path, private val cardIds: Set<String>) {
    private val documents = DocumentFolder(dataFolder.resolve("readings"), "Reading", FORMAT)

    fun read(): SavedDocuments<Reading> = documents.read { id, document ->
        val cards = if (document.format() < 2) emptyMap() else document.cards()
        val notes = if (document.format() < 3) FormattedText() else document.notes()
        cards.values.find { it.cardId !in cardIds }?.let { throw IllegalArgumentException("There is no Card \"${it.cardId}\"") }
        Reading(id, document.time("started"), document.text("spread"), document.positions(), cards, notes)
    }

    fun write(reading: Reading) = documents.write(reading.id) {
        put("started", reading.started.toString())
        put("spread", reading.spreadName)
        putPositions(reading.positions)
        putCards(reading.cards)
        put("notes", reading.notes.toJson())
    }
}

private fun JsonObject.cards(): Map<Int, PlacedCard> {
    val cards = requireNotNull(this["cards"]) { "It has no cards" }.jsonArray.map { it.jsonObject }
    val placed = cards.associate { it.whole("position") to PlacedCard(it.text("card"), it.orientation()) }
    require(placed.size == cards.size) { "Two of its Cards are in one Position" }
    return placed
}

private fun JsonObject.notes() = requireNotNull(this["notes"]) { "It has no notes" }.formattedText()

private fun JsonObject.orientation(): Orientation {
    val saved = text("orientation")
    return requireNotNull(Orientation.entries.find { it.saved == saved }) { "There is no orientation \"$saved\"" }
}

private val Orientation.saved get() = name.lowercase()

private fun JsonObjectBuilder.putCards(cards: Map<Int, PlacedCard>) = putJsonArray("cards") {
    for ((number, card) in cards.toSortedMap()) add(
        buildJsonObject {
            put("position", number)
            put("card", card.cardId)
            put("orientation", card.orientation.saved)
        },
    )
}

private fun JsonObject.time(part: String): LocalDateTime = try {
    LocalDateTime.parse(text(part))
} catch (problem: DateTimeParseException) {
    throw IllegalArgumentException("Its $part is not a time", problem)
}
