package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.copyTo
import kotlin.io.path.createDirectories
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** The app's own written content. */
class Content(val cards: List<Card>)

/** One of the deck's Cards. Its [id] is permanent, because saved Readings will refer to Cards by it. */
data class Card(val id: String, val name: String, val upright: CoreMeaning, val reversed: CoreMeaning)

/** A Card's traditional meaning in one Orientation. */
data class CoreMeaning(val keywords: List<String>, val text: String)

/** Reads the authored files in [folder]. Fails, naming the file, if a part of one is missing. */
fun readContent(folder: Path): Content = Content(cardFiles(folder).map { parseCard(it.name, it.readText()) })

private fun cardFiles(folder: Path) = folder.resolve("cards").listDirectoryEntries("*.md").sorted()

/** Authors may put quotation marks around a name or keyword; they are not part of it. */
private fun unquoted(words: String) = words.trim().removeSurrounding("\"").trim()

/** The content compiled into the app. */
fun bundledContent(): Content = Content(
    bundled("cards.txt").lines().map { file -> parseCard(file, bundled("cards/$file")) },
)

private fun bundled(file: String): String =
    checkNotNull(Content::class.java.getResourceAsStream("/content/$file")) { "The app is missing $file" }
        .use { it.readBytes().decodeToString() }

/**
 * Run by the build: compiles the authored files in the first folder into the second, which is bundled
 * with the app. A Card with a part missing stops the build. The list of files is there because
 * Java has no simple way to ask what is inside a bundle.
 */
fun main(folders: Array<String>) {
    val (authored, compiled) = folders.map { Path(it) }
    readContent(authored)
    val cards = compiled.resolve("content/cards").createDirectories()
    for (file in cardFiles(authored)) file.copyTo(cards.resolve(file.name))
    cards.resolveSibling("cards.txt").writeText(cardFiles(authored).joinToString("\n") { it.name })
}

private fun parseCard(file: String, source: String): Card {
    fun String?.required(part: String): String {
        require(!isNullOrBlank()) { "$file: $part is missing" }
        return trim()
    }

    val parts = Regex("^---\n(.*?)\n---\n(.*)$", RegexOption.DOT_MATCHES_ALL).find(source.replace("\r\n", "\n"))
    val header = parts?.groupValues?.get(1).required("the header between \"---\" lines")
    val body = "\n" + parts?.groupValues?.get(2)

    fun headerLine(pattern: String) = Regex("^$pattern$", RegexOption.MULTILINE).find(header)?.groupValues?.get(1)
    fun keywords(orientation: String): List<String> {
        val written = headerLine(" +$orientation: *\\[(.*)] *").orEmpty()
        return written.split(",").map(::unquoted).filter { it.isNotEmpty() }
            .also { require(it.isNotEmpty()) { "$file: \"keywords.$orientation\" is missing" } }
    }
    fun coreMeaning(orientation: String, title: String) = CoreMeaning(
        keywords = keywords(orientation),
        // An author may wrap a paragraph over several lines.
        text = body.substringAfter("\n## $title\n", "").substringBefore("\n## ").required("\"## $title\"").replace(Regex("\\s+"), " "),
    )

    return Card(
        id = file.removeSuffix(".md"),
        name = unquoted(headerLine("name: *(.*)").orEmpty()).required("\"name\""),
        upright = coreMeaning("upright", "Upright"),
        reversed = coreMeaning("reversed", "Reversed"),
    )
}
