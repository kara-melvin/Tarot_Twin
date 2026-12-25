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
 * Where the app remembers which Lenses are collapsed: the format's version, then a line for each Lens.
 * It only saves the person a few clicks, so a file that cannot be read or written is passed over in silence.
 */
internal class CollapsedLensesFile(folder: Path) {
    private val file = folder.resolve("collapsed-lenses.txt")
    private val unfinished = folder.resolve("collapsed-lenses.txt.tmp")

    /** Null if nothing was saved yet, or nothing that can be read. */
    fun read(): Set<LensType>? {
        val lines = lines().orEmpty()
        return if (lines.firstOrNull() == FORMAT) LensType.entries.filter { it.name in lines }.toSet() else null
    }

    fun write(collapsed: Set<LensType>) {
        // A file from a newer version of the app is left as it is. A damaged one is replaced.
        val format = lines()?.firstOrNull()
        if (format != null && format != FORMAT && anyFormat.matches(format)) return
        try {
            unfinished.writeLines(listOf(FORMAT) + collapsed.map { it.name })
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
