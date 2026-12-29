package tarottwin.core

import kotlin.io.path.isDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CardsTest : AuthoredContent() {
    @Test
    fun `an authored Card can be read with its Core Meaning for each Orientation`() {
        authorCard("the-star.md", theStar)

        val card = openCore().getCard("the-star")

        assertEquals("The Star", card.name)
        assertEquals(
            Lens.CoreMeaning(
                upright = OrientationMeaning(
                    keywords = listOf("hope", "renewal", "quiet trust"),
                    text = "This card invites you to notice where calm has returned.",
                ),
                reversed = OrientationMeaning(
                    keywords = listOf("doubt", "dimmed hope", "guardedness"),
                    text = "Reversed, this card invites you to ask what has made hope feel far away.",
                ),
            ),
            card.lenses.first(),
        )
    }

    @Test
    fun `every authored Card is listed by name`() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)

        assertEquals(
            listOf(CardSummary("eight-of-cups", "Eight of Cups"), CardSummary("the-star", "The Star")),
            openCore().listCards(),
        )
    }

    @Test
    fun `Cards are found by any part of their names, grouped by Major Arcana and suit in the order of the deck`() {
        authorCard("the-star.md", theStar)
        authorCard("the-fool.md", theStar.replace("The Star", "The Fool").replace("number: 17", "number: 0"))
        authorCard("eight-of-cups.md", eightOfCups)
        authorCard("queen-of-wands.md", queenOfWands)
        authorCard("ace-of-wands.md", eightOfCups.replace("Eight of Cups", "Ace of Wands").replace("number: 8", "number: 1"))
        val core = openCore()
        fun found(partOfName: String) = core.findCards(partOfName).map { part -> part.name to part.cards.map { it.name } }

        val all = listOf(
            "Major Arcana" to listOf("The Fool", "The Star"),
            "Wands" to listOf("Ace of Wands", "Queen of Wands"),
            "Cups" to listOf("Eight of Cups"),
        )
        assertEquals(all, found(""))
        assertEquals(all, found("  "))
        assertEquals(listOf("Major Arcana" to listOf("The Star")), found("sta"))
        assertEquals(listOf("Wands" to listOf("Ace of Wands", "Queen of Wands")), found(" OF wands"))
        assertEquals(emptyList(), found("comet"))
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
    fun `the written Cards are compiled into the app`() {
        val core = Core(data, bundledContent())

        assertTrue(core.listCards().map { it.name }.containsAll(listOf("Eight of Cups", "Queen of Wands", "The Star")))
        assertEquals(listOf("openness", "generosity", "hope"), core.getCard("the-star").lenses.filterIsInstance<Lens.CoreMeaning>().single().upright.keywords)
    }

    @Test
    fun `the sample content has a Correspondence of every kind`() {
        val core = Core(data, bundledContent())
        val links = core.listCards().flatMap { core.getCard(it.id).lenses }.filterIsInstance<Lens.OfCorrespondences>().flatMap { it.links }

        assertEquals(CorrespondenceKind.entries.toSet(), links.map { it.correspondence.kind }.toSet())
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
