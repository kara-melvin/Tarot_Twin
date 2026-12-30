package tarottwin.core

import kotlinx.serialization.json.put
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

    fun delete(id: String) = documents.delete(id)

    fun write(spread: Spread) = documents.write(spread.id) {
        put("name", spread.name)
        put("description", spread.description)
        putPositions(spread.positions)
    }
}
