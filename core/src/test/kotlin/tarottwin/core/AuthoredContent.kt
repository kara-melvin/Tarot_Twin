package tarottwin.core

import java.awt.image.BufferedImage
import java.nio.file.Path
import java.time.LocalDateTime
import javax.imageio.ImageIO
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** For tests that author content files in a temporary folder and open a Core on them. */
abstract class AuthoredContent {
    private val folder: Path = createTempDirectory("tarot-twin-test-")
    protected val content = folder.resolve("content")
    protected val data: Path = folder.resolve("data")

    @BeforeTest
    fun authorCorrespondences() {
        for ((id, text) in correspondences) author("correspondences/$id.md", text)
    }

    @AfterTest
    fun deleteFolder() {
        folder.toFile().deleteRecursively()
    }

    protected fun author(file: String, text: String) =
        content.resolve(file).createParentDirectories().writeText(text)

    /** Draws a plain picture as the artwork of the Card [id]. */
    protected fun authorArtwork(id: String, width: Int = 300, height: Int = 520) {
        val file = content.resolve("artwork/$id.jpg").createParentDirectories()
        ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", file.toFile())
    }

    protected fun deleteAuthored(file: String) = content.resolve(file).deleteIfExists()

    protected fun authorCard(file: String, text: String) = author("cards/$file", text)

    protected fun openCore(
        saveDelay: Duration = 500.milliseconds, release: Boolean = false, now: () -> LocalDateTime = LocalDateTime::now,
    ) = Core(data, readContent(content, release), saveDelay, now)

    /** Every Card, in the order of the deck. */
    protected fun Core.allCards() = searchCardLibrary("").flatMap { it.cards }

    /** Every Spread but the Starter Spreads. */
    protected fun Core.ownSpreads() = listSpreads().filterNot { it.isStarter }

    /** Starts a Reading with this many Positions, and returns its id. */
    protected fun Core.reading(positions: Int = 1): String {
        val spread = createSpread().id
        repeat(positions) { addPosition(spread) }
        return startReading(spread).id
    }

    protected fun assertRefused(message: String, release: Boolean = false) =
        assertEquals(message, assertFailsWith<IllegalArgumentException>(message) { readContent(content, release) }.message)

    protected fun waitUntil(what: String, isSo: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!isSo()) {
            assertTrue(System.nanoTime() < end, "Waited 10 seconds, but not so: $what")
            Thread.sleep(20)
        }
    }
}
