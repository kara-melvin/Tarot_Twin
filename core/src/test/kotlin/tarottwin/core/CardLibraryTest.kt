package tarottwin.core

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CardLibraryTest : AuthoredContent() {
    @BeforeTest
    fun authorCards() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        authorCard("queen-of-wands.md", queenOfWands)
    }

    private fun List<DeckPart>.names() = map { part -> part.name to part.cards.map { it.name } }

    @Test
    fun `search finds Cards by any part of their names or of their keywords in either Orientation`() {
        val core = openCore()
        fun found(text: String) = core.searchCardLibrary(text).names()

        assertEquals(listOf("Cups" to listOf("Eight of Cups")), found("eight"))
        assertEquals(listOf("Major Arcana" to listOf("The Star")), found("quiet trust"))
        assertEquals(listOf("Wands" to listOf("Queen of Wands")), found("burnout"))
        assertEquals(listOf("Major Arcana" to listOf("The Star")), found("  RENEW "))
        // "Guardedness" and "wholeheartedness".
        assertEquals(listOf("Major Arcana" to listOf("The Star"), "Wands" to listOf("Queen of Wands")), found("ness"))
        // It is in the text of The Star, but not in a keyword.
        assertEquals(emptyList(), found("calm"))
    }

    @Test
    fun `a Correspondence is on every Card that links to it in any Lens, in the order of the deck`() {
        val core = openCore()

        assertEquals("Eight asks where your strength goes.", core.getCorrespondence("number/8").interpretation)
        assertEquals(
            listOf("Major Arcana" to listOf("The Star"), "Cups" to listOf("Eight of Cups")),
            core.findCardsWith("number/8").names(),
        )
        // The Star has water among its Symbols, which is another Correspondence.
        assertEquals(listOf("Cups" to listOf("Eight of Cups")), core.findCardsWith("element/water").names())
        assertEquals(listOf("Major Arcana" to listOf("The Star")), core.findCardsWith("symbol/water").names())
    }

    @Test
    fun `asking for a Correspondence that is on no Card says which one`() {
        for (ask in listOf<Core.(String) -> Any>(Core::getCorrespondence, Core::findCardsWith)) {
            val failure = assertFailsWith<IllegalArgumentException> { openCore().ask("sign/comet") }
            assertEquals("There is no Correspondence \"sign/comet\"", failure.message)
        }
    }

    @Test
    fun `the Correspondences are listed by kind, without any that is on no Card`() {
        // Only the Queen of Wands links to Fire and Wands.
        deleteAuthored("cards/queen-of-wands.md")

        assertEquals(
            mapOf(
                CorrespondenceKind.NUMBER to listOf("Eight"),
                CorrespondenceKind.COLOR to listOf("Blue", "Yellow"),
                CorrespondenceKind.SYMBOL to listOf("Water"),
                CorrespondenceKind.SUIT to listOf("Cups"),
                CorrespondenceKind.ELEMENT to listOf("Water"),
                CorrespondenceKind.PLANET to listOf("Saturn"),
                CorrespondenceKind.SIGN to listOf("Aquarius"),
            ),
            openCore().listCorrespondences().mapValues { (_, those) -> those.map { it.name } },
        )
    }

    @Test
    fun `numbers, suits and signs are in the order in which they are counted, and the other Correspondences by name`() {
        val listed = Core(data, bundledContent()).listCorrespondences().mapValues { (_, those) -> those.map { it.name } }

        assertEquals(CorrespondenceKind.entries.toList(), listed.keys.toList())
        assertEquals(
            listOf("Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten"), listed[CorrespondenceKind.NUMBER],
        )
        assertEquals(listOf("Wands", "Cups", "Swords", "Pentacles"), listed[CorrespondenceKind.SUIT])
        assertEquals(
            listOf(
                "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
            ),
            listed[CorrespondenceKind.SIGN],
        )
        assertEquals(listOf("Air", "Earth", "Fire", "Water"), listed[CorrespondenceKind.ELEMENT])
        assertEquals(listOf("Jupiter", "Mars", "Mercury", "Moon", "Saturn", "Sun", "Venus"), listed[CorrespondenceKind.PLANET])
    }
}
