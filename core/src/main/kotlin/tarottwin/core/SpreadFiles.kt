package tarottwin.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.nio.file.Path

/** Format 1 had no Positions, and in format 2 they had no rotation. */
private const val FORMAT = 3

/** The saved Spreads: one document each. */
internal class SpreadFiles(dataFolder: Path) {
    private val documents = DocumentFolder(dataFolder.resolve("spreads"), "Spread", FORMAT)

    fun read(): SavedDocuments<Spread> = documents.read { id, document ->
        val format = document.format()
        val positions = if (format < 2) emptyList() else document.positions(rotated = format >= 3)
        Spread(id, document.text("name"), document.text("description"), positions)
    }

    fun write(spread: Spread) = documents.write(spread.id) {
        put("name", spread.name)
        put("description", spread.description)
        putPositions(spread.positions)
    }
}

/** The Positions of a Spread or a Reading. They are saved in the order of their numbers, so the numbers themselves are not. */
internal fun JsonObject.positions(rotated: Boolean = true): List<Position> {
    val positions = requireNotNull(this["positions"]) { "It has no positions" }.jsonArray
    return positions.mapIndexed { index, position -> position.jsonObject.position(index + 1, rotated) }
}

private fun JsonObject.position(number: Int, rotated: Boolean) =
    Position(number, text("name"), text("meaning"), whole("x"), whole("y")).rotatedTo(if (rotated) whole("rotation") else 0).onCanvas()

/** A change to what is saved here is a new format of Spreads and of Readings. */
internal fun JsonObjectBuilder.putPositions(positions: List<Position>) = putJsonArray("positions") {
    for (position in positions) add(
        buildJsonObject {
            put("name", position.name)
            put("meaning", position.meaning)
            put("x", position.x)
            put("y", position.y)
            put("rotation", position.rotation)
        },
    )
}
