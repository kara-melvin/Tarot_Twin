package tarottwin

import tarottwin.core.Content
import tarottwin.core.readContent
import kotlin.io.path.Path
import kotlin.io.path.copyTo
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.relativeTo
import kotlin.io.path.walk

/**
 * The real content, but with only three Cards, which all fit in the window at once. The tests use it so that
 * they stay the same while the rest of the deck is written.
 */
val threeCards: Content by lazy {
    val ids = listOf("eight-of-cups", "queen-of-wands", "the-star")
    val authored = Path("../content")
    val folder = createTempDirectory("tarot-twin-e2e-content-")
    try {
        for (file in authored.walk()) {
            val path = file.relativeTo(authored)
            if (path.startsWith("correspondences") || file.nameWithoutExtension in ids) {
                file.copyTo(folder.resolve("$path").createParentDirectories())
            }
        }
        readContent(folder)
    } finally {
        folder.toFile().deleteRecursively()
    }
}
