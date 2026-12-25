package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.system.exitProcess

/** The app's own written content. */
class Content(val cards: List<Card>)

/** Reads the authored files in [folder]. Fails, naming the file, if something in one is wrong. */
fun readContent(folder: Path): Content = parseContent(authoredFiles(folder))

/** The text of every authored file, by its path within [folder]. */
private fun authoredFiles(folder: Path): Map<String, String> = folder.walk()
    .associate { it.relativeTo(folder).invariantSeparatorsPathString to it.readText() }
    .filterKeys { it.endsWith(".md") }
    .toSortedMap()

/** The content compiled into the app. */
fun bundledContent(): Content = parseContent(bundled("files.txt").lines().associateWith(::bundled))

private fun bundled(file: String): String =
    checkNotNull(Content::class.java.getResourceAsStream("/content/$file")) { "The app is missing $file" }
        .use { it.readBytes().decodeToString() }

/**
 * Run by the build: compiles the authored files in the first folder into the second, which is bundled
 * with the app. Content that is wrong stops the build. The list of files is there because
 * Java has no simple way to ask what is inside a bundle.
 */
fun main(folders: Array<String>) {
    val (authored, compiled) = folders.map { Path(it) }
    val files = authoredFiles(authored)
    try {
        parseContent(files)
    } catch (problem: IllegalArgumentException) {
        // Only the message: a stack trace would bury it.
        System.err.println("The content cannot be built. ${problem.message}")
        exitProcess(1)
    }
    val bundle = compiled.resolve("content").createDirectories()
    for ((file, text) in files) bundle.resolve(file).createParentDirectories().writeText(text)
    bundle.resolve("files.txt").writeText(files.keys.joinToString("\n"))
}
