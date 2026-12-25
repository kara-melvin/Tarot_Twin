package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** For tests that author content files in a temporary folder and open a Core on them. */
abstract class AuthoredContent {
    private val folder: Path = createTempDirectory("tarot-twin-test-")
    private val content = folder.resolve("content")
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

    protected fun deleteAuthored(file: String) = content.resolve(file).deleteIfExists()

    protected fun authorCard(file: String, text: String) = author("cards/$file", text)

    protected fun openCore(saveDelay: Duration = 500.milliseconds) = Core(data, readContent(content), saveDelay)

    protected fun assertRefused(message: String) =
        assertEquals(message, assertFailsWith<IllegalArgumentException>(message) { readContent(content) }.message)
}
