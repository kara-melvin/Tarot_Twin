package tarottwin.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/** Format 1 had no Cards, format 2 no Notes, and format 3 no Reading Question and no Position notes. In format 4, letters could only be bold. */
private const val FORMAT = 5

/** The saved Readings: one document each. The Cards in them are among [cardIds]. */
internal class ReadingFiles(dataFolder: Path, private val cardIds: Set<String>) {
    private val documents = DocumentFolder(dataFolder.resolve("readings"), "Reading", FORMAT)

    fun read(): SavedDocuments<Reading> = documents.read { id, document ->
        val cards = if (document.format() < 2) emptyMap() else document.cards()
        val notes = if (document.format() < 3) FormattedText() else document.notes()
        val question = if (document.format() < 4) "" else document.text("question")
        val positionNotes = if (document.format() < 4) emptyMap() else document.positionNotes()
        cards.values.find { it.cardId !in cardIds }?.let { throw IllegalArgumentException("There is no Card \"${it.cardId}\"") }
        Reading(id, document.time("started"), document.text("spread"), document.positions(), cards, notes, question, positionNotes)
    }

    fun write(reading: Reading) = documents.write(reading.id) {
        put("started", reading.started.toString())
        put("spread", reading.spreadName)
        putPositions(reading.positions)
        putCards(reading.cards)
        put("notes", reading.notes.toJson())
        put("question", reading.question)
        putPositionNotes(reading.positionNotes)
    }
}

private fun JsonObject.cards(): Map<Int, PlacedCard> {
    val cards = array("cards").map { it.jsonObject }
    val placed = cards.associate { it.whole("position") to PlacedCard(it.text("card"), it.orientation()) }
    require(placed.size == cards.size) { "Two of its Cards are in one Position" }
    return placed
}

private fun JsonObject.notes() = array("notes").formattedText()

private fun JsonObject.positionNotes(): Map<Int, FormattedText> {
    val notes = array("positionNotes").map { it.jsonObject }
    val written = notes.associate { it.whole("position") to it.array("note").formattedText() }
    require(written.size == notes.size) { "Two of its notes are on one Position" }
    return written
}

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

private fun JsonObjectBuilder.putPositionNotes(notes: Map<Int, FormattedText>) = putJsonArray("positionNotes") {
    for ((number, note) in notes.toSortedMap()) add(
        buildJsonObject {
            put("position", number)
            put("note", note.toJson())
        },
    )
}

private fun JsonObject.time(part: String): LocalDateTime = try {
    LocalDateTime.parse(text(part))
} catch (problem: DateTimeParseException) {
    throw IllegalArgumentException("Its $part is not a time", problem)
}
