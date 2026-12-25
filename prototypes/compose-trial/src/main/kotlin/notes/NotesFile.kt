package notes

import androidx.compose.ui.text.TextRange
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

private const val VERSION = "tarot-twin-notes 1"

/**
 * The saved document: one line per paragraph, then one indented line per run of formatting. Only the
 * supported formatting can be written or read. A real build would use kotlinx.serialization and JSON;
 * this keeps the trial free of another library.
 */
fun Writing.encode(): String = buildString {
    appendLine(VERSION)
    var start = 0
    while (true) {
        val end = lineEnd(start)
        val kind = kindAt(start)
        appendLine(kind.name)
        var at = if (kind == Kind.Body) start else start + 1
        while (at < end) {
            val mark = marks[at]
            var until = at
            while (until < end && marks[until] == mark) until++
            appendLine("  ${if (mark.bold) "Bold" else "Plain"} ${mark.ink.name}|${text.substring(at, until)}")
            at = until
        }
        if (end == text.length) break
        start = end + 1
    }
}

fun decodeWriting(source: String): Writing {
    val lines = source.removeSuffix("\n").split('\n')
    require(lines.first() == VERSION) { "Not a Notes document: ${lines.first()}" }
    val text = StringBuilder()
    val marks = mutableListOf<Mark>()
    fun add(part: String, mark: Mark) {
        text.append(part)
        repeat(part.length) { marks += mark }
    }
    lines.drop(1).forEachIndexed { index, line ->
        if (!line.startsWith("  ")) {
            if (index > 0) add("\n", Mark())
            when (Kind.valueOf(line)) {
                Kind.Body -> {}
                Kind.Bullet -> add("$BULLET", Mark())
                Kind.Heading -> add("$HEADING", Mark())
            }
        } else {
            val (weight, ink) = line.substringBefore('|').trim().split(' ')
            add(line.substringAfter('|'), Mark(weight == "Bold", Ink.valueOf(ink)))
        }
    }
    return Writing(text.toString(), marks, TextRange(text.length))
}

/** Writes beside the file and then swaps, so a crash cannot leave half a document. */
fun save(file: File, writing: Writing) {
    file.absoluteFile.parentFile.mkdirs()
    val part = File(file.path + ".part")
    part.writeText(writing.encode())
    Files.move(part.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
}

fun load(file: File): Writing = if (file.exists()) decodeWriting(file.readText()) else Writing.Empty
