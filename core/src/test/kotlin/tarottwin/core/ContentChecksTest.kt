package tarottwin.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** What stops the build. Each message is what the author reads. */
class ContentChecksTest : AuthoredContent() {
    /** Asserts that [card], authored on its own as the-card.md, is refused with the message "the-card.md: [problem]". */
    private fun assertCardRefused(problem: String, card: String) {
        authorCard("the-card.md", card)
        assertRefused("the-card.md: $problem")
    }

    private fun String.without(section: String) = replace(Regex("## $section\n.*?(?=\n## |$)", RegexOption.DOT_MATCHES_ALL), "")

    @Test
    fun `a partial deck is accepted, down to one Card`() {
        authorCard("the-star.md", theStar)

        assertEquals(listOf("The Star"), openCore().listCards().map { it.name })
    }

    @Test
    fun `a link to a Correspondence that does not exist is refused`() {
        assertCardRefused(
            "\"## Colors\" links to color/bleu, but there is no correspondences/color/bleu.md",
            theStar.replace("color/blue", "color/bleu"),
        )
    }

    @Test
    fun `a link in a Lens of another kind is refused`() {
        assertCardRefused(
            "\"## Colors\" links to symbol/water, which belongs in another Lens",
            theStar.replace("color/blue", "symbol/water"),
        )
    }

    @Test
    fun `a link without the Card's own line is refused`() {
        for (broken in listOf("- number/8", "- number/8:", "- One and seven make eight.")) assertCardRefused(
            "\"${broken.removePrefix("- ")}\" under \"## Numerology\" should be a Correspondence, a colon and a line about this Card",
            theStar.replace("- number/8: One and seven make eight.", broken),
        )
    }

    @Test
    fun `a Card with a part missing is refused`() {
        assertCardRefused("the header between \"---\" lines is missing", theStar.replace("---\n", ""))
        assertCardRefused("\"name\" is missing", theStar.replace("name: The Star\n", ""))
        assertCardRefused("\"arcana\" is missing", theStar.replace("arcana: major\n", ""))
        assertCardRefused("\"keywords.upright\" is missing", theStar.replace("[hope, renewal, quiet trust]", "[]"))
        assertCardRefused("\"keywords.reversed\" is missing", theStar.replace(Regex("  reversed: .*\n"), ""))
        for (section in listOf("Upright", "Reversed", "Fool's Journey")) {
            assertCardRefused("\"## $section\" is missing", theStar.without(section))
        }
    }

    @Test
    fun `only a court Card may leave out its number`() {
        assertCardRefused("\"number\" is missing", theStar.replace("number: 17\n", ""))
        assertCardRefused("\"number\" is missing", eightOfCups.replace("number: 8\n", ""))
    }

    @Test
    fun `an arcana or number that no Card has is refused`() {
        assertCardRefused("\"arcana\" should be major or minor", theStar.replace("arcana: major", "arcana: middle"))
        for (number in listOf("22", "XVII")) {
            assertCardRefused("\"number\" should be from 0 to 21", theStar.replace("number: 17", "number: $number"))
        }
        assertCardRefused("\"number\" should be from 1 to 10", eightOfCups.replace("number: 8", "number: 11"))
    }

    @Test
    fun `a Minor Arcana Card must link to one suit and its element`() {
        assertCardRefused("\"## Suit & Element\" is missing", eightOfCups.without("Suit & Element"))
        assertCardRefused("\"## Suit & Element\" should link to one suit", eightOfCups.replace(Regex("- suit/.*\n"), ""))
        assertCardRefused("\"## Suit & Element\" should link to one suit", eightOfCups.replace("- element/water", "- suit/wands"))
        assertCardRefused("\"## Suit & Element\" should link to an element", eightOfCups.replace(Regex("- element/.*\n"), ""))
    }

    @Test
    fun `a Major Arcana Card cannot have a suit`() {
        assertCardRefused(
            "\"## Suit & Element\" is only for the Minor Arcana",
            "$theStar\n\n## Suit & Element\n\n- suit/cups: She has none.",
        )
    }

    @Test
    fun `a Card with a number must have its Numerology`() {
        assertCardRefused("\"## Numerology\" is missing", theStar.without("Numerology"))
        assertCardRefused("\"## Numerology\" is missing", eightOfCups.without("Numerology"))
    }

    @Test
    fun `a Minor Arcana Card cannot have a Fool's Journey`() {
        assertCardRefused(
            "\"## Fool's Journey\" is only for the Major Arcana",
            "$eightOfCups\n\n## Fool's Journey\n\nThe Fool rests.",
        )
    }

    @Test
    fun `writing that would never be shown is refused`() {
        assertCardRefused("\"## Symbol\" is not a part of a Card", theStar.replace("## Symbols", "## Symbol"))
        assertCardRefused("there is writing before the first \"## \" heading", theStar.replace("## Upright", "A note.\n\n## Upright"))
        assertCardRefused("\"## Colors\" is there twice", theStar.replace("## Symbols", "## Colors"))
        assertCardRefused("\"## Colors\" is empty", theStar.replace(Regex("- color/blue(.|\n)*golden\\."), ""))
        assertCardRefused(
            "\"## Symbols\" should be a list, each item starting with \"- \"",
            theStar.replace("- symbol/water", "symbol/water"),
        )
        // Once a Lens, and no longer.
        assertCardRefused("\"## Reflection Questions\" is not a part of a Card", "$theStar\n\n## Reflection Questions\n\n- Where has calm returned?")
    }

    @Test
    fun `a Correspondence with a part missing is refused`() {
        author("correspondences/color/blue.md", "---\nname:\n---\n\nBlue asks.")
        assertRefused("color/blue.md: \"name\" is missing")

        author("correspondences/color/blue.md", "---\nname: Blue\n---\n")
        assertRefused("color/blue.md: the Interpretation is missing")
    }

    @Test
    fun `a Correspondence of a kind that does not exist is refused`() {
        for (file in listOf("colour/blue.md", "blue.md")) {
            deleteAuthored("correspondences/colour/blue.md")
            author("correspondences/$file", correspondence("Blue", "Blue asks."))
            assertRefused("$file: should be in a folder named for its kind: number, color, symbol, suit, element, planet or sign")
        }
    }

    private fun sentences(count: Int) = List(count) { "She pours." }.joinToString(" ")

    @Test
    fun `an Orientation has three to five keywords`() {
        fun withKeywords(keywords: String) = theStar.replace("hope, renewal, quiet trust", keywords)

        authorCard("the-card.md", withKeywords("a, b, c, d, e"))
        openCore()

        assertCardRefused("\"keywords.upright\" has 2 keywords; it should have 3 to 5", withKeywords("a, b"))
        assertCardRefused("\"keywords.upright\" has 6 keywords; it should have 3 to 5", withKeywords("a, b, c, d, e, f"))
    }

    @Test
    fun `an Orientation's meaning is one short paragraph`() {
        fun withMeaning(text: String) = theStar.replace("This card invites you to notice where calm has returned.", text)

        authorCard("the-card.md", withMeaning(sentences(5)))
        openCore()

        assertCardRefused("\"## Upright\" has 6 sentences; the most is 5", withMeaning(sentences(6)))
        assertCardRefused("\"## Upright\" has 2 paragraphs; it should be one", withMeaning("She pours.\n\nShe rests."))
    }

    @Test
    fun `everything else a Card says has at most three sentences`() {
        val limited = mapOf(
            "color/yellow" to "The great star is golden.",
            "\"## Fool's Journey\"" to "After the Tower falls, the Fool\nrests under an open sky.",
        )
        for ((part, text) in limited) {
            authorCard("the-card.md", theStar.replace(text, sentences(3)))
            openCore()

            assertCardRefused("$part has 4 sentences; the most is 3", theStar.replace(text, sentences(4)))
        }
    }

    @Test
    fun `an Interpretation of a Correspondence has at most three sentences`() {
        author("correspondences/color/blue.md", correspondence("Blue", "${sentences(3)}"))
        openCore()

        author("correspondences/color/blue.md", correspondence("Blue", "${sentences(4)}"))
        assertRefused("color/blue.md: the Interpretation has 4 sentences; the most is 3")
    }

    @Test
    fun `sentences are counted as a reader would`() {
        val threeSentences = "\"Why now?\" asks A. E. Waite, e.g. of the 7.5 stars... or so. What if she stops?! Mr. Waite rests."

        author("correspondences/color/blue.md", correspondence("Blue", threeSentences))
        openCore()

        author("correspondences/color/blue.md", correspondence("Blue", "$threeSentences She pours."))
        assertRefused("color/blue.md: the Interpretation has 4 sentences; the most is 3")
    }

    @Test
    fun `a list item that is not written as one is refused, not joined to the one before`() {
        for (bullet in listOf("* ", "  - ", "-", "• ")) assertCardRefused(
            "\"${bullet.trim()}${if (bullet == "-") "" else " "}color/yellow: The great star is golden.\" under \"## Colors\" should start with \"- \"",
            theStar.replace("- color/yellow", "${bullet}color/yellow"),
        )
        assertCardRefused("\"## Colors\" has an empty item", theStar.replace("- color/yellow", "- \n- color/yellow"))
    }

    @Test
    fun `a heading that is not written as one is refused, not shown as text`() {
        assertCardRefused("\"##Symbols\" should be a heading of its own, starting with \"## \"", theStar.replace("## Symbols", "##Symbols"))
        assertCardRefused("\"### Love\" should be a heading of its own, starting with \"## \"", theStar.replace("## Reversed", "### Love\n\n## Reversed"))

        author("correspondences/color/blue.md", correspondence("Blue", "Blue asks.\n\n## Upright\n\nMore."))
        assertRefused("color/blue.md: a Correspondence has no headings, but \"## Upright\" is there")
    }

    @Test
    fun `a file in a folder that is never read is refused`() {
        for (file in listOf("card/the-moon.md", "Cards/the-moon.md", "the-moon.md")) {
            author(file, theStar)
            assertRefused("$file: should be in cards/ or correspondences/")
            deleteAuthored(file)
        }
    }
}
