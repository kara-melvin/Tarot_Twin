package tarottwin.core

import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun `a release is refused if a Card of the deck has no artwork, whether or not it is written about`() {
        authorCard("the-star.md", theStar)
        for (id in deck - "king-of-cups") authorArtwork(id)
        assertRefused("artwork/king-of-cups.jpg: is missing", release = true)

        authorArtwork("king-of-cups")
        openCore(release = true)
    }

    @Test
    fun `artwork that is not named after a Card is refused`() {
        authorCard("the-star.md", theStar)
        authorArtwork("the-starr")

        assertRefused("artwork/the-starr.jpg: is not named after a Card")
    }

    @Test
    fun `artwork that is not a picture is refused`() {
        authorCard("the-star.md", theStar)
        author("artwork/the-star.jpg", "The Star")

        assertRefused("artwork/the-star.jpg: is not a picture")
    }

    @Test
    fun `artwork that breaks off is refused`() {
        authorCard("the-star.md", theStar)
        authorArtwork("the-star")
        val file = content.resolve("artwork/the-star.jpg")
        file.writeBytes(file.readBytes().copyOf(400))

        assertRefused("artwork/the-star.jpg: is not a picture")
    }

    @Test
    fun `all 78 Cards have their artwork in the app, large and as a thumbnail`() {
        val core = Core(data, bundledContent())
        assertEquals(78, deck.toSet().size)

        for (id in deck) {
            assertEquals(150, assertNotNull(core.artwork(id, 150), "$id has no thumbnail").width, id)
            assertTrue(assertNotNull(core.artwork(id, 300), "$id has no artwork").width >= 300, id)
        }
    }
}
