package tarottwin.core

private const val CARDS = "cards/"
private const val CORRESPONDENCES = "correspondences/"

/**
 * The Lenses made of Correspondences, in order, with the kinds that belong in each. An element is in two:
 * a Minor Arcana Card has one through its suit, and some Major Arcana Cards have one as their astrology.
 */
private val correspondenceLenses = mapOf(
    "Suit & Element" to setOf(Kind.SUIT, Kind.ELEMENT),
    "Numerology" to setOf(Kind.NUMBER),
    "Colors" to setOf(Kind.COLOR),
    "Symbols" to setOf(Kind.SYMBOL),
    "Astrology" to setOf(Kind.PLANET, Kind.SIGN, Kind.ELEMENT),
)
private const val UPRIGHT = "Upright"
private const val REVERSED = "Reversed"
private const val FOOLS_JOURNEY = "Fool's Journey"
private const val REFLECTION_QUESTIONS = "Reflection Questions"
private val cardSections = correspondenceLenses.keys + setOf(UPRIGHT, REVERSED, FOOLS_JOURNEY, REFLECTION_QUESTIONS)

// How much can be read at a glance, at the table.
private val keywordsAllowed = 3..5
private const val MOST_SENTENCES = 3
private const val MOST_SENTENCES_IN_CORE_MEANING = 5

private val kinds = Kind.entries.associateBy { it.name.lowercase() }
private val courtCard = Regex("(Page|Knight|Queen|King) of .*")

/** Turns the authored [files], by their path within the content folder, into the app's content. */
internal fun parseContent(files: Map<String, String>): Content {
    fun <T> parseEach(folder: String, parse: (AuthoredFile) -> T) = files.filterKeys { it.startsWith(folder) }
        .map { (path, source) -> parse(AuthoredFile(path.removePrefix(folder), source)) }

    val correspondences = parseEach(CORRESPONDENCES, ::parseCorrespondence).associateBy { it.id }
    return Content(parseEach(CARDS) { parseCard(it, correspondences) })
}

private fun parseCorrespondence(file: AuthoredFile) = Correspondence(
    id = file.id,
    kind = kinds[file.id.substringBefore("/", missingDelimiterValue = "")]
        ?: file.refuse("should be in a folder named for its kind: ${kinds.keys.toList().dropLast(1).joinToString()} or ${kinds.keys.last()}"),
    name = file.name,
    interpretation = file.short(file.required(joinLines(file.body), "the Interpretation"), "the Interpretation", MOST_SENTENCES),
)

private fun parseCard(file: AuthoredFile, correspondences: Map<String, Correspondence>): Card {
    file.sections.keys.find { it !in cardSections }?.let { file.refuse("\"## $it\" is not a part of a Card") }

    fun orientationMeaning(orientation: String, title: String): OrientationMeaning {
        val keywords = file.keywords(orientation)
        if (keywords.size !in keywordsAllowed) {
            file.refuse("\"keywords.$orientation\" has ${keywords.size} keywords; it should have ${keywordsAllowed.first} to ${keywordsAllowed.last}")
        }
        val paragraphs = file.requiredSection(title).trim().split(Regex("\n\\s*\n"))
        if (paragraphs.size > 1) file.refuse("\"## $title\" has ${paragraphs.size} paragraphs; it should be one")
        val text = file.short(joinLines(paragraphs.single()), "\"## $title\"", MOST_SENTENCES_IN_CORE_MEANING)
        return OrientationMeaning(keywords, text)
    }

    fun links(title: String, kinds: Set<Kind>) = file.items(title).map { item ->
        val (id, line) = Regex("([^\\s:]+/[^\\s:]+): *(.+)").matchEntire(item)?.destructured
            ?: file.refuse("\"$item\" under \"## $title\" should be a Correspondence, a colon and a line about this Card")
        val correspondence = correspondences[id]
            ?: file.refuse("\"## $title\" links to $id, but there is no $CORRESPONDENCES$id.md")
        if (correspondence.kind !in kinds) file.refuse("\"## $title\" links to $id, which belongs in another Lens")
        Link(correspondence, file.short(line, id, MOST_SENTENCES))
    }

    fun foolsJourney() =
        file.short(joinLines(file.requiredSection(FOOLS_JOURNEY)), "\"## $FOOLS_JOURNEY\"", MOST_SENTENCES)

    fun reflectionQuestions(): List<String> {
        file.requiredSection(REFLECTION_QUESTIONS)
        return file.items(REFLECTION_QUESTIONS)
            .map { file.short(it, "a question under \"## $REFLECTION_QUESTIONS\"", MOST_SENTENCES) }
    }

    val name = file.name
    val arcana = when (file.required(file.header("arcana"), "\"arcana\"")) {
        "major" -> Arcana.MAJOR
        "minor" -> Arcana.MINOR
        else -> file.refuse("\"arcana\" should be major or minor")
    }
    val shared = correspondenceLenses
        .map { (title, kinds) -> Lens.OfCorrespondences(title, links(title, kinds)) }
        .filter { it.links.isNotEmpty() }
    if (arcana == Arcana.MINOR) {
        if (shared.none { lens -> lens.links.any { it.correspondence.kind == Kind.SUIT } }) {
            file.refuse("a link to its suit under \"## Suit & Element\" is missing")
        }
        if (FOOLS_JOURNEY in file.sections) file.refuse("\"## $FOOLS_JOURNEY\" is only for the Major Arcana")
    }

    return Card(
        id = file.id,
        name = name,
        arcana = arcana,
        number = when {
            arcana == Arcana.MAJOR -> file.number(0..21)
            courtCard.matches(name) -> null
            else -> file.number(1..10)
        },
        lenses = buildList {
            add(Lens.CoreMeaning(orientationMeaning("upright", UPRIGHT), orientationMeaning("reversed", REVERSED)))
            addAll(shared)
            if (arcana == Arcana.MAJOR) add(Lens.FoolsJourney(foolsJourney()))
            add(Lens.ReflectionQuestions(reflectionQuestions()))
        },
    )
}
