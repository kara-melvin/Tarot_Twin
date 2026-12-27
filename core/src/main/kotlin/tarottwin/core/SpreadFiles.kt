package tarottwin.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
import java.nio.file.StandardOpenOption.WRITE
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.moveTo
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText

/** Format 1 had no Positions, and in format 2 they had no rotation. */
private const val FORMAT = 3

/** The Spreads that could be [opened], and what to tell the person about each that could not. */
internal class SavedSpreads(val opened: List<Spread>, val problems: List<String>)

/** The saved Spreads: one document each, named after the Spread's id. */
internal class SpreadFiles(dataFolder: Path) {
    private val folder = dataFolder.resolve("spreads").createDirectories()

    fun read(): SavedSpreads {
        val opened = mutableListOf<Spread>()
        val problems = mutableListOf<String>()
        for (file in folder.listDirectoryEntries("*.json").sorted()) {
            try {
                val document = Json.parseToJsonElement(file.readText()).jsonObject
                if (document.format() > FORMAT) {
                    problems += "A Spread was saved by a newer version of Tarot Twin, so this version cannot open it. (${file.name})"
                } else {
                    opened += document.spread(file.nameWithoutExtension)
                }
            } catch (problem: Exception) {
                if (problem !is IllegalArgumentException && problem !is IOException) throw problem
                problems += "A saved Spread is damaged or cannot be read. (${file.name})"
            }
        }
        return SavedSpreads(opened, problems)
    }

    fun write(spread: Spread) {
        val document = buildJsonObject {
            put("format", FORMAT)
            put("name", spread.name)
            put("description", spread.description)
            putJsonArray("positions") { spread.positions.forEach { add(it.document()) } }
        }
        writeWhole(folder.resolve("${spread.id}.json"), document.toString())
    }
}

private fun JsonObject.format(): Int = whole("format")

private fun JsonObject.spread(id: String) = Spread(id, text("name"), text("description"), positions(format()))

/** They are saved in the order of their numbers, so the numbers themselves are not. */
private fun JsonObject.positions(format: Int): List<Position> {
    if (format < 2) return emptyList()
    val positions = requireNotNull(this["positions"]) { "It has no positions" }.jsonArray
    return positions.mapIndexed { index, position -> position.jsonObject.position(format, index + 1) }
}

private fun JsonObject.position(format: Int, number: Int) =
    Position(number, text("name"), text("meaning"), whole("x"), whole("y")).rotatedTo(if (format < 3) 0 else whole("rotation")).onCanvas()

private fun Position.document() = buildJsonObject {
    put("name", name)
    put("meaning", meaning)
    put("x", x)
    put("y", y)
    put("rotation", rotation)
}

private fun JsonObject.text(part: String): String =
    requireNotNull((this[part] as? JsonPrimitive)?.takeIf { it.isString }) { "It has no $part" }.content

private fun JsonObject.whole(part: String): Int =
    requireNotNull((this[part] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull) { "It has no $part" }

/** Replaces [file] in one step once [text] is safely on the disk, so that a crash leaves the old document or the new one. */
private fun writeWhole(file: Path, text: String) {
    val unfinished = file.resolveSibling("${file.fileName}.tmp")
    FileChannel.open(unfinished, CREATE, WRITE, TRUNCATE_EXISTING).use { channel ->
        val bytes = ByteBuffer.wrap(text.encodeToByteArray())
        while (bytes.hasRemaining()) channel.write(bytes)
        channel.force(true)
    }
    unfinished.moveTo(file, ATOMIC_MOVE, REPLACE_EXISTING)
}
