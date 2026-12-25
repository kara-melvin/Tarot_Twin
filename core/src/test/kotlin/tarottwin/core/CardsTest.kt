package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.isDirectory
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private val theStar = """
    ---
    name: The Star
    keywords:
      upright: [hope, renewal, quiet trust]
      reversed: [doubt, dimmed hope, guardedness]
    ---

    ## Upright

    This card invites you to notice where calm has returned.

    ## Reversed

    Reversed, this card invites you to ask
    what has made hope feel far away.

""".trimIndent()

class CardsTest {
    private val folder: Path = createTempDirectory("tarot-twin-test-")
    private val content = folder.resolve("content")
    private val data = folder.resolve("data")

    @AfterTest
    fun deleteFolder() {
        folder.toFile().deleteRecursively()
    }

    private fun authorCard(file: String, text: String) =
        content.resolve("cards").createDirectories().resolve(file).writeText(text)

    private fun openCore() = Core(data, readContent(content))

    @Test
    fun `an authored Card can be read with its Core Meaning for each Orientation`() {
        authorCard("the-star.md", theStar)

        assertEquals(
            Card(
                id = "the-star",
                name = "The Star",
                upright = CoreMeaning(
                    keywords = listOf("hope", "renewal", "quiet trust"),
                    text = "This card invites you to notice where calm has returned.",
                ),
                reversed = CoreMeaning(
                    keywords = listOf("doubt", "dimmed hope", "guardedness"),
                    text = "Reversed, this card invites you to ask what has made hope feel far away.",
                ),
            ),
            openCore().getCard("the-star"),
        )
    }

    @Test
    fun `every authored Card is listed by name`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", theStar.replace("The Star", "Eight of Cups"))

        assertEquals(
            listOf(CardSummary("eight-of-cups", "Eight of Cups"), CardSummary("the-star", "The Star")),
            openCore().listCards(),
        )
    }

    @Test
    fun `asking for a Card that does not exist says which one`() {
        authorCard("the-star.md", theStar)

        val failure = assertFailsWith<IllegalArgumentException> { openCore().getCard("the-comet") }

        assertEquals("There is no Card \"the-comet\"", failure.message)
    }

    @Test
    fun `the data folder is made on first launch`() {
        authorCard("the-star.md", theStar)

        openCore()

        assertTrue(data.isDirectory())
    }

    @Test
    fun `a Card file saved with Windows line endings reads the same`() {
        authorCard("the-star.md", theStar)
        val saved = openCore().getCard("the-star")

        authorCard("the-star.md", theStar.replace("\n", "\r\n"))

        assertEquals(saved, openCore().getCard("the-star"))
    }

    @Test
    fun `a Card file with a part missing is refused, naming the file and the part`() {
        val broken = mapOf(
            "the header between \"---\" lines" to theStar.replace("---\n", ""),
            "\"name\"" to theStar.replace("name: The Star\n", ""),
            "\"keywords.upright\"" to theStar.replace("[hope, renewal, quiet trust]", "[]"),
            "\"keywords.reversed\"" to theStar.replace(Regex("  reversed: .*\n"), ""),
            "\"## Upright\"" to theStar.replace("## Upright", ""),
            "\"## Reversed\"" to theStar.substringBefore("## Reversed"),
        )

        for ((part, text) in broken) {
            authorCard("the-star.md", text)
            val failure = assertFailsWith<IllegalArgumentException>("without $part") { readContent(content) }
            assertEquals("the-star.md: $part is missing", failure.message)
        }
    }

    @Test
    fun `the sample Cards are compiled into the app`() {
        val core = Core(data, bundledContent())

        assertEquals(listOf("Eight of Cups", "Queen of Wands", "The Star"), core.listCards().map { it.name })
        assertEquals(listOf("hope", "renewal", "quiet trust"), core.getCard("the-star").upright.keywords)
    }

    @Test
    fun `quotation marks and stray commas in a Card file's header are not shown`() {
        authorCard("the-star.md", theStar)
        val tidy = openCore().getCard("the-star")

        authorCard(
            "the-star.md",
            theStar.replace("name: The Star", "name: \"The Star\"").replace("[hope, renewal, quiet trust]", "[hope, \"renewal\", , quiet trust,]"),
        )

        assertEquals(tidy, openCore().getCard("the-star"))
    }
}
