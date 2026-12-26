package tarottwin.core

private val majorArcana = listOf(
    "the-fool", "the-magician", "the-high-priestess", "the-empress", "the-emperor", "the-hierophant", "the-lovers",
    "the-chariot", "strength", "the-hermit", "wheel-of-fortune", "justice", "the-hanged-man", "death", "temperance",
    "the-devil", "the-tower", "the-star", "the-moon", "the-sun", "judgement", "the-world",
)
private val ranks = listOf(
    "ace", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "page", "knight", "queen", "king",
)
private val minorArcana = listOf("wands", "cups", "swords", "pentacles").flatMap { suit -> ranks.map { "$it-of-$suit" } }

/** The ids of all 78 Cards, whether or not they are written about yet. */
internal val deck = majorArcana + minorArcana
