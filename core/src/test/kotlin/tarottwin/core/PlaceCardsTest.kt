package tarottwin.core

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlaceCardsTest : AuthoredContent() {
    @BeforeTest
    fun authorCards() {
        authorCard("the-star.md", theStar)
        authorCard("eight-of-cups.md", eightOfCups)
        authorCard("queen-of-wands.md", queenOfWands)
    }

    @Test
    fun `a Card is placed in a Position upright, unless it is said to be reversed`() {
        val core = openCore()
        val reading = core.threeCards()
        assertEquals(emptyMap(), reading.cards)

        core.placeCard(reading.id, 1, "the-star")
        val placed = core.placeCard(reading.id, 3, "eight-of-cups", Orientation.REVERSED)

        assertEquals(
            mapOf(1 to PlacedCard("the-star", Orientation.UPRIGHT), 3 to PlacedCard("eight-of-cups", Orientation.REVERSED)),
            placed.cards,
        )
        assertEquals(placed, core.getReading(reading.id))
    }

    @Test
    fun `a Card that is already placed in a Reading cannot be placed in another of its Positions`() {
        val core = openCore()
        val reading = core.threeCards().id
        val before = core.placeCard(reading, 1, "the-star")

        for (orientation in Orientation.entries) {
            val failure = assertFailsWith<IllegalArgumentException> { core.placeCard(reading, 2, "the-star", orientation) }
            assertEquals("The Star is already placed in Position 1", failure.message)
        }

        assertEquals(before, core.getReading(reading))
    }

    @Test
    fun `a Card can be placed in two Readings`() {
        val core = openCore()
        val readings = List(2) { core.threeCards().id }

        for (reading in readings) core.placeCard(reading, 1, "the-star")

        for (reading in readings) assertEquals(setOf(1), core.getReading(reading).cards.keys)
    }

    @Test
    fun `the Orientation of a placed Card can be changed`() {
        val core = openCore()
        val reading = core.threeCards().id
        core.placeCard(reading, 1, "the-star")

        assertEquals(mapOf(1 to PlacedCard("the-star", Orientation.REVERSED)), core.placeCard(reading, 1, "the-star", Orientation.REVERSED).cards)
    }

    @Test
    fun `a Card can take the place of another, which can then be placed elsewhere`() {
        val core = openCore()
        val reading = core.threeCards().id
        core.placeCard(reading, 1, "the-star")

        assertEquals(mapOf(1 to PlacedCard("queen-of-wands", Orientation.UPRIGHT)), core.placeCard(reading, 1, "queen-of-wands").cards)
        assertEquals(PlacedCard("the-star", Orientation.UPRIGHT), core.placeCard(reading, 2, "the-star").cards[2])
    }

    @Test
    fun `a cleared Position is empty, and its Card can be placed again`() {
        val core = openCore()
        val reading = core.threeCards().id
        core.placeCard(reading, 1, "the-star")
        core.placeCard(reading, 2, "eight-of-cups")

        assertEquals(setOf(2), core.clearPosition(reading, 1).cards.keys)
        assertEquals(setOf(2), core.clearPosition(reading, 1).cards.keys)
        assertEquals(setOf(2, 3), core.placeCard(reading, 3, "the-star").cards.keys)
    }

    @Test
    fun `a Position or a Card that does not exist is refused`() {
        val core = openCore()
        val reading = core.threeCards()

        val refusals = mapOf<String, () -> Unit>(
            "There is no Position 0" to { core.placeCard(reading.id, 0, "the-star") },
            "There is no Position 4" to { core.placeCard(reading.id, 4, "the-star") },
            "There is no Card \"the-comet\"" to { core.placeCard(reading.id, 1, "the-comet") },
            "There is no Position 5" to { core.clearPosition(reading.id, 5) },
        )
        for ((message, refused) in refusals) assertEquals(message, assertFailsWith<IllegalArgumentException> { refused() }.message)
        assertEquals(reading, core.getReading(reading.id))
    }

    @Test
    fun `placed Cards are saved by themselves, and are there when the app is opened again`() {
        val core = openCore()
        val reading = core.threeCards().id
        core.placeCard(reading, 1, "queen-of-wands")
        core.placeCard(reading, 2, "the-star", Orientation.REVERSED)
        core.clearPosition(reading, 1)
        val left = core.placeCard(reading, 3, "eight-of-cups")

        waitUntil("the Reading is saved") { openCore().listReadings() == listOf(left) }
    }

    /** Starts a Reading with three Positions. */
    private fun Core.threeCards(): Reading {
        val spread = createSpread().id
        repeat(3) { addPosition(spread) }
        return startReading(spread)
    }
}
