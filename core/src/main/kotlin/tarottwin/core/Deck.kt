package tarottwin.core

private val majorArcana = listOf(
    "the-fool", "the-magician", "the-high-priestess", "the-empress", "the-emperor", "the-hierophant", "the-lovers",
    "the-chariot", "strength", "the-hermit", "wheel-of-fortune", "justice", "the-hanged-man", "death", "temperance",
    "the-devil", "the-tower", "the-star", "the-moon", "the-sun", "judgement", "the-world",
)
private val ranks = listOf(
    "ace", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "page", "knight", "queen", "king",
)
private val suits = listOf("Wands", "Cups", "Swords", "Pentacles")

/** The ids of the Cards in the Major Arcana and in each suit, by its name. */
internal val deckParts: Map<String, List<String>> =
    mapOf("Major Arcana" to majorArcana) + suits.associateWith { suit -> ranks.map { "$it-of-${suit.lowercase()}" } }

/** The ids of all 78 Cards, whether or not they are written about yet. */
internal val deck = deckParts.values.flatten()
