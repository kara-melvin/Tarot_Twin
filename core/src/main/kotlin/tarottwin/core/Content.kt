package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.system.exitProcess

/** The app's own content: what is written about the Cards, and their pictures. */
class Content internal constructor(val cards: List<Card>, internal val artwork: Artwork) {
    /** Every Correspondence that is on a Card, in the order in which they are first met in the deck. */
    internal val correspondences: List<Correspondence> =
        cards.associateBy { it.id }.let { written -> deck.mapNotNull(written::get) }.flatMap { it.correspondences }.distinct()
}

/**
 * Reads the authored files in [folder]. Fails, naming the file, if something in one is wrong,
 * or if this is for a [release] and the deck is not whole: all 78 Cards, each in the file
 * named after it and with its artwork.
 */
fun readContent(folder: Path, release: Boolean = false): Content =
    contentOf(authoredFiles(folder), AuthoredArtwork(folder), release)

private fun contentOf(files: Map<String, String>, artwork: Artwork, release: Boolean): Content {
    val cards = parseCards(files)
    if (release) requireWholeDeck(cards, artwork)
    return Content(cards, artwork)
}

private fun requireWholeDeck(cards: List<Card>, artwork: Artwork) {
    val written = cards.associateBy { it.id }
    for (id in deck) {
        require(id in written) { "${cardFile(id)}: is missing" }
        requireNotNull(artwork.large(id)) { "${artworkFile(id)}: is missing" }
    }
    for ((id, card) in written) {
        require(id in deck) { "${cardFile(id)}: is not named after a Card" }
        require(card.name.lowercase().replace(' ', '-') == id) { "${cardFile(id)}: is about ${card.name}" }
    }
}

/** The text of every authored file, by its path within [folder]. */
private fun authoredFiles(folder: Path): Map<String, String> = folder.walk().filter { it.extension == "md" }
    .associate { it.relativeTo(folder).invariantSeparatorsPathString to it.readText() }
    .toSortedMap()

/** The content compiled into the app. */
fun bundledContent(): Content = Content(parseCards(bundledText("files.txt").lines().associateWith(::bundledText)), BundledArtwork)

private object BundledArtwork : Artwork {
    override fun large(cardId: String) = bundled(artworkFile(cardId))
    override fun thumbnail(cardId: String) = bundled(thumbnailFile(cardId))
}

private fun bundledText(file: String) = checkNotNull(bundled(file)) { "The app is missing $file" }.decodeToString()

private fun bundled(file: String): ByteArray? =
    Content::class.java.getResourceAsStream("/content/$file")?.use { it.readBytes() }

/**
 * Run by the build: compiles the authored files in the first folder into the second, which is bundled
 * with the app. Content that is wrong stops the build; after a third word, "release", so does a deck that
 * is not whole. The list of files is there because Java has no simple way to ask what is inside a bundle.
 */
fun main(arguments: Array<String>) {
    val (authored, compiled) = arguments.take(2).map { Path(it) }
    val more = arguments.drop(2)
    require(more.isEmpty() || more == listOf("release")) { "Not understood: $more" }
    val files = authoredFiles(authored)
    val artwork = try {
        AuthoredArtwork(authored).also { contentOf(files, it, release = more.isNotEmpty()) }
    } catch (problem: IllegalArgumentException) {
        // Only the message: a stack trace would bury it.
        System.err.println("The content cannot be built. ${problem.message}")
        exitProcess(1)
    }
    val bundle = compiled.resolve("content").createDirectories()
    for ((file, text) in files) bundle.resolve(file).createParentDirectories().writeText(text)
    for ((file, picture) in artwork.files) bundle.resolve(file).createParentDirectories().writeBytes(picture)
    bundle.resolve("files.txt").writeText(files.keys.joinToString("\n"))
}
