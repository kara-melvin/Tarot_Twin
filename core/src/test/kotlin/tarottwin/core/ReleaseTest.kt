package tarottwin.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** What stops a release, although a build for development accepts it. */
class ReleaseTest : AuthoredContent() {
    /** Authors a whole deck: every Card with its text and artwork. */
    private fun authorDeck() {
        for (id in deck) {
            authorCard("$id.md", theStar.replace("The Star", id.replace('-', ' ')))
            authorArtwork(id)
        }
    }

    @Test
    fun `a whole deck is accepted`() {
        authorDeck()

        assertEquals(78, openCore(release = true).listCards().size)
    }

    @Test
    fun `a release is refused if a Card of the deck is not written about`() {
        authorDeck()
        deleteAuthored("cards/king-of-cups.md")

        assertRefused("cards/king-of-cups.md: is missing", release = true)
        openCore()
    }

    @Test
    fun `a release is refused if a Card of the deck has no artwork`() {
        authorDeck()
        deleteAuthored("artwork/king-of-cups.jpg")

        assertRefused("artwork/king-of-cups.jpg: is missing", release = true)
        openCore()
    }

    @Test
    fun `a release is refused if a file is not named after a Card of the deck`() {
        authorDeck()
        authorCard("the-starr.md", theStar)

        assertRefused("cards/the-starr.md: is not named after a Card", release = true)
        openCore()
    }

    @Test
    fun `a release is refused if a file is about another Card than its name says`() {
        authorDeck()
        authorCard("king-of-cups.md", theStar)

        assertRefused("cards/king-of-cups.md: is about The Star", release = true)
        openCore()
    }

    @Test
    fun `a release is refused if a Card is wrong`() {
        authorDeck()
        authorCard("the-star.md", theStar.replace("name: The Star\n", ""))

        assertRefused("the-star.md: \"name\" is missing", release = true)
    }
}
