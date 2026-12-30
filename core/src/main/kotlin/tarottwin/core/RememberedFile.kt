package tarottwin.core

import java.io.IOException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.io.path.moveTo
import kotlin.io.path.readLines
import kotlin.io.path.writeLines

private const val FORMAT = "format 1"
private val anyFormat = Regex("format \\d+")

/**
 * Where the app remembers how the person likes it: the format's version, then a line for each thing that is so.
 * It only saves the person a few clicks, so a file that cannot be read or written is passed over in silence.
 */
internal class RememberedFile(folder: Path, name: String) {
    private val file = folder.resolve("$name.txt")
    private val unfinished = folder.resolve("$name.txt.tmp")

    /** Null if nothing was saved yet, or nothing that can be read. */
    fun read(): Set<String>? {
        val lines = lines().orEmpty()
        return if (lines.firstOrNull() == FORMAT) lines.drop(1).toSet() else null
    }

    fun write(remembered: Set<String>) {
        // A file from a newer version of the app is left as it is. A damaged one is replaced.
        val format = lines()?.firstOrNull()
        if (format != null && format != FORMAT && anyFormat.matches(format)) return
        try {
            unfinished.writeLines(listOf(FORMAT) + remembered)
            // In one step, so that a crash cannot leave half a file.
            unfinished.moveTo(file, ATOMIC_MOVE, REPLACE_EXISTING)
        } catch (_: IOException) {
        }
    }

    private fun lines(): List<String>? = try {
        file.readLines()
    } catch (_: IOException) {
        null
    }
}
