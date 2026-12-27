package tarottwin.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.put
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

private const val FORMAT = 1

/** The saved Readings: one document each. */
internal class ReadingFiles(dataFolder: Path) {
    private val documents = DocumentFolder(dataFolder.resolve("readings"), "Reading", FORMAT)

    fun read(): SavedDocuments<Reading> = documents.read { id, document ->
        Reading(id, document.time("started"), document.text("spread"), document.positions())
    }

    fun write(reading: Reading) = documents.write(reading.id) {
        put("started", reading.started.toString())
        put("spread", reading.spreadName)
        putPositions(reading.positions)
    }
}

private fun JsonObject.time(part: String): LocalDateTime = try {
    LocalDateTime.parse(text(part))
} catch (problem: DateTimeParseException) {
    throw IllegalArgumentException("Its $part is not a time", problem)
}
