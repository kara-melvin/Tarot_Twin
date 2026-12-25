package tarottwin.core

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LensesTest : AuthoredContent() {
    @BeforeTest
    fun authorCards() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        authorCard("queen-of-wands.md", queenOfWands)
    }

    private fun lensesOf(id: String) = openCore().getCard(id).lenses

    /** Each of a Card's Lenses that is made of Correspondences, with the ids of those. */
    private fun linksOf(id: String) = lensesOf(id).filterIsInstance<Lens.OfCorrespondences>()
        .associate { lens -> lens.type.title to lens.links.map { it.correspondence.id } }

    @Test
    fun `a Major Arcana Card's Lenses are read in order, without a suit it does not have`() {
        assertEquals(
            listOf("Core Meaning", "Numerology", "Colors", "Symbols", "Astrology", "Fool's Journey", "Reflection Questions"),
            lensesOf("the-star").map { it.type.title },
        )
    }

    @Test
    fun `a Minor Arcana Card has no Fool's Journey, nor any Lens it has nothing for`() {
        assertEquals(
            listOf("Core Meaning", "Suit & Element", "Numerology", "Astrology", "Reflection Questions"),
            lensesOf("eight-of-cups").map { it.type.title },
        )
        assertEquals(
            listOf("Core Meaning", "Suit & Element", "Reflection Questions"),
            lensesOf("queen-of-wands").map { it.type.title },
        )
    }

    @Test
    fun `each Lens shows the Correspondences that the Card links to in it`() {
        assertEquals(
            mapOf(
                "Numerology" to listOf("number/8"),
                "Colors" to listOf("color/blue", "color/yellow"),
                "Symbols" to listOf("symbol/water"),
                "Astrology" to listOf("sign/aquarius"),
            ),
            linksOf("the-star"),
        )
        assertEquals(
            mapOf(
                "Suit & Element" to listOf("suit/cups", "element/water"),
                "Numerology" to listOf("number/8"),
                "Astrology" to listOf("planet/saturn"),
            ),
            linksOf("eight-of-cups"),
        )
    }

    @Test
    fun `a Correspondence in a Lens carries its shared Interpretation and the Card's own line`() {
        val colors = lensesOf("the-star").filterIsInstance<Lens.OfCorrespondences>().single { it.type == LensType.COLORS }

        assertEquals(
            Link(
                Correspondence("color/blue", CorrespondenceKind.COLOR, "Blue", "Blue asks what lies beneath the surface."),
                onThisCard = "The clear night sky gives the scene its stillness.",
            ),
            colors.links.first(),
        )
    }

    @Test
    fun `the Fool's Journey and the Reflection Questions are the Card's own`() {
        assertEquals(
            listOf(
                Lens.FoolsJourney("After the Tower falls, the Fool rests under an open sky."),
                Lens.ReflectionQuestions(listOf("What are you ready to pour yourself into again?", "Where has calm returned?")),
            ),
            lensesOf("the-star").takeLast(2),
        )
    }

    @Test
    fun `a Card knows its arcana, and its number if it has one`() {
        val core = openCore()

        assertEquals(
            listOf(Arcana.MAJOR to 17, Arcana.MINOR to 8, Arcana.MINOR to null),
            listOf("the-star", "eight-of-cups", "queen-of-wands").map { core.getCard(it) }.map { it.arcana to it.number },
        )
    }
}
