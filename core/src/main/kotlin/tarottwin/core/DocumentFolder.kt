package tarottwin.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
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
import kotlin.io.path.deleteIfExists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.moveTo
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText

/** What could be [opened] from a folder, and what to tell the person about each document that could not. */
internal class SavedDocuments<T>(val opened: List<T>, val problems: List<String>)

/** A folder of saved documents of one kind, each named after its id. Messages call one [what], and [format] is the newest format it can have. */
internal class DocumentFolder(private val folder: Path, private val what: String, private val format: Int) {
    init {
        folder.createDirectories()
    }

    /** Opens every document with [open], which refuses a damaged one with an [IllegalArgumentException]. */
    fun <T> read(open: (id: String, document: JsonObject) -> T): SavedDocuments<T> {
        val opened = mutableListOf<T>()
        val problems = mutableListOf<String>()
        for (file in folder.listDirectoryEntries("*.json").sorted()) {
            try {
                val document = Json.parseToJsonElement(file.readText()).jsonObject
                if (document.format() > format) {
                    problems += "A $what was saved by a newer version of Tarot Twin, so this version cannot open it. (${file.name})"
                } else {
                    opened += open(file.nameWithoutExtension, document)
                }
            } catch (problem: Exception) {
                if (problem !is IllegalArgumentException && problem !is IOException) throw problem
                problems += "A saved $what is damaged or cannot be read. (${file.name})"
            }
        }
        return SavedDocuments(opened, problems)
    }

    /** Saves the document that has these [parts], in the newest format. */
    fun write(id: String, parts: JsonObjectBuilder.() -> Unit) {
        val document = buildJsonObject {
            put("format", format)
            parts()
        }
        writeWhole(folder.resolve("$id.json"), document.toString())
    }

    /** Deletes the document with this [id], and what a failed attempt to save it may have left behind. */
    fun delete(id: String) {
        val file = folder.resolve("$id.json")
        unfinished(file).deleteIfExists()
        file.deleteIfExists()
    }
}

internal fun JsonObject.format(): Int = whole("format")

internal fun JsonObject.text(part: String): String =
    requireNotNull((this[part] as? JsonPrimitive)?.takeIf { it.isString }) { "It has no $part" }.content

internal fun JsonObject.array(part: String): JsonArray = requireNotNull(this[part]) { "It has no $part" }.jsonArray

internal fun JsonObject.whole(part: String): Int =
    requireNotNull((this[part] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull) { "It has no $part" }

/** Where [file] is written before it is whole. */
private fun unfinished(file: Path) = file.resolveSibling("${file.fileName}.tmp")

/** Replaces [file] in one step once [text] is safely on the disk, so that a crash leaves the old document or the new one. */
private fun writeWhole(file: Path, text: String) {
    val unfinished = unfinished(file)
    FileChannel.open(unfinished, CREATE, WRITE, TRUNCATE_EXISTING).use { channel ->
        val bytes = ByteBuffer.wrap(text.encodeToByteArray())
        while (bytes.hasRemaining()) channel.write(bytes)
        channel.force(true)
    }
    unfinished.moveTo(file, ATOMIC_MOVE, REPLACE_EXISTING)
}
