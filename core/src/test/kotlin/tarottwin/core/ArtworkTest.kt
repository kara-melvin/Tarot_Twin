package tarottwin.core

import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ArtworkTest : AuthoredContent() {
    private fun Core.artwork(id: String, width: Int): BufferedImage? = getArtwork(id, width)?.let { ImageIO.read(it.inputStream()) }

    @Test
    fun `a Card's artwork comes as a thumbnail where that is wide enough, and large where it is not`() {
        authorCard("the-star.md", theStar)
        authorArtwork("the-star", width = 300, height = 520)
        val core = openCore()

        for (width in listOf(40, 150)) {
            val thumbnail = assertNotNull(core.artwork("the-star", width))
            assertEquals(150 to 260, thumbnail.width to thumbnail.height)
        }
        for (width in listOf(151, 900)) {
            val large = assertNotNull(core.artwork("the-star", width))
            assertEquals(300 to 520, large.width to large.height)
        }
    }

    @Test
    fun `a Card without artwork is accepted while the deck is being written`() {
        authorCard("the-star.md", theStar)

        assertNull(openCore().getArtwork("the-star", 150))
        assertNull(openCore().getArtwork("the-star", 300))
    }

    @Test
    fun `a release is refused if a Card has no artwork`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        authorArtwork("the-star")
        assertRefused("eight-of-cups.md: there is no artwork/eight-of-cups.jpg", release = true)

        authorArtwork("eight-of-cups")
        openCore(release = true)
    }

    @Test
    fun `artwork that is not a picture is refused`() {
        authorCard("the-star.md", theStar)
        author("artwork/the-star.jpg", "The Star")

        assertRefused("artwork/the-star.jpg: is not a picture")
    }

    private val majorArcana = listOf(
        "the-fool", "the-magician", "the-high-priestess", "the-empress", "the-emperor", "the-hierophant", "the-lovers",
        "the-chariot", "strength", "the-hermit", "wheel-of-fortune", "justice", "the-hanged-man", "death", "temperance",
        "the-devil", "the-tower", "the-star", "the-moon", "the-sun", "judgement", "the-world",
    )
    private val ranks = listOf(
        "ace", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "page", "knight", "queen", "king",
    )
    private val minorArcana = listOf("wands", "cups", "swords", "pentacles").flatMap { suit -> ranks.map { "$it-of-$suit" } }

    @Test
    fun `all 78 Cards have their artwork in the app, large and as a thumbnail`() {
        val core = Core(data, bundledContent())
        val deck = majorArcana + minorArcana
        assertEquals(78, deck.size)

        for (id in deck) {
            assertEquals(150, assertNotNull(core.artwork(id, 150), "$id has no thumbnail").width, id)
            assertEquals(300, assertNotNull(core.artwork(id, 300), "$id has no artwork").width, id)
        }
    }
}
