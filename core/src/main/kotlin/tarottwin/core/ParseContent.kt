package tarottwin.core

private const val CARDS = "cards/"
private const val CORRESPONDENCES = "correspondences/"

private const val UPRIGHT = "Upright"
private const val REVERSED = "Reversed"

/** The Lenses made of Correspondences, with the kinds that belong in each. */
private val kindsInLens = mapOf(
    LensType.SUIT_AND_ELEMENT to setOf(CorrespondenceKind.SUIT, CorrespondenceKind.ELEMENT),
    LensType.NUMEROLOGY to setOf(CorrespondenceKind.NUMBER),
    LensType.COLORS to setOf(CorrespondenceKind.COLOR),
    LensType.SYMBOLS to setOf(CorrespondenceKind.SYMBOL),
    // Some Major Arcana Cards have an element here. A Minor Arcana Card has one through its suit.
    LensType.ASTROLOGY to setOf(CorrespondenceKind.PLANET, CorrespondenceKind.SIGN, CorrespondenceKind.ELEMENT),
)

/** The headings a Card may have. Its Core Meaning is under one for each Orientation. */
private val cardHeadings = setOf(UPRIGHT, REVERSED) + (LensType.entries - LensType.CORE_MEANING).map { it.title }

// How much can be read at a glance, at the table.
private val keywordsAllowed = 3..5
private const val MOST_SENTENCES = 3
private const val MOST_SENTENCES_IN_CORE_MEANING = 5

private val kindsByFolder = CorrespondenceKind.entries.associateBy { it.name.lowercase() }
private val courtCard = Regex("(Page|Knight|Queen|King) of .*")
private val writtenLink = Regex("([^\\s:]+/[^\\s:]+): *(.+)")

internal fun cardFile(cardId: String) = "$CARDS$cardId.md"

/** Turns the authored [files], by their path within the content folder, into the Cards they describe. */
internal fun parseCards(files: Map<String, String>): List<Card> {
    files.keys.find { !it.startsWith(CARDS) && !it.startsWith(CORRESPONDENCES) }
        ?.let { throw IllegalArgumentException("$it: should be in $CARDS or $CORRESPONDENCES") }

    fun <T> parseEach(folder: String, parse: (AuthoredFile) -> T) = files.filterKeys { it.startsWith(folder) }
        .map { (path, source) -> parse(AuthoredFile(path.removePrefix(folder), source)) }

    val correspondences = parseEach(CORRESPONDENCES, ::parseCorrespondence).associateBy { it.id }
    return parseEach(CARDS) { parseCard(it, correspondences) }
}

private fun parseCorrespondence(file: AuthoredFile) = Correspondence(
    id = file.id,
    kind = kindsByFolder[file.id.substringBefore("/", missingDelimiterValue = "")] ?: file.refuse(
        "should be in a folder named for its kind: " +
            kindsByFolder.keys.toList().let { "${it.dropLast(1).joinToString()} or ${it.last()}" },
    ),
    name = file.name,
    interpretation = file.withoutHeadings("the Interpretation", MOST_SENTENCES),
)

private fun parseCard(file: AuthoredFile, correspondences: Map<String, Correspondence>): Card {
    file.sections.keys.find { it !in cardHeadings }?.let { file.refuse("${heading(it)} is not a part of a Card") }

    fun orientationMeaning(orientation: String, title: String): OrientationMeaning {
        val keywords = file.keywords(orientation)
        if (keywords.size !in keywordsAllowed) file.refuse(
            "\"keywords.$orientation\" has ${keywords.size} keywords; " +
                "it should have ${keywordsAllowed.first} to ${keywordsAllowed.last}",
        )
        return OrientationMeaning(keywords, file.paragraph(title, MOST_SENTENCES_IN_CORE_MEANING))
    }

    fun links(lens: LensType): List<Link> = file.items(lens.title).map { item ->
        val under = heading(lens.title)
        val (id, line) = writtenLink.matchEntire(item)?.destructured
            ?: file.refuse("\"$item\" under $under should be a Correspondence, a colon and a line about this Card")
        val correspondence = correspondences[id]
            ?: file.refuse("$under links to $id, but there is no $CORRESPONDENCES$id.md")
        if (correspondence.kind !in kindsInLens.getValue(lens)) {
            file.refuse("$under links to $id, which belongs in another Lens")
        }
        Link(correspondence, file.refuseLong(line, id, MOST_SENTENCES))
    }

    val name = file.name
    val arcana = when (file.required(file.header("arcana"), "\"arcana\"")) {
        "major" -> Arcana.MAJOR
        "minor" -> Arcana.MINOR
        else -> file.refuse("\"arcana\" should be major or minor")
    }
    val number = when {
        arcana == Arcana.MAJOR -> file.number(0..21)
        courtCard.matches(name) -> null
        else -> file.number(1..10)
    }
    val shared = kindsInLens.keys.associateWith(::links)

    val suitAndElement = heading(LensType.SUIT_AND_ELEMENT.title)
    val foolsJourney = LensType.FOOLS_JOURNEY.title
    when (arcana) {
        Arcana.MAJOR -> if (LensType.SUIT_AND_ELEMENT.title in file.sections) {
            file.refuse("$suitAndElement is only for the Minor Arcana")
        }
        Arcana.MINOR -> {
            file.section(LensType.SUIT_AND_ELEMENT.title)
            val kinds = shared.getValue(LensType.SUIT_AND_ELEMENT).map { it.correspondence.kind }
            if (kinds.count { it == CorrespondenceKind.SUIT } != 1) file.refuse("$suitAndElement should link to one suit")
            if (CorrespondenceKind.ELEMENT !in kinds) file.refuse("$suitAndElement should link to an element")
            if (foolsJourney in file.sections) file.refuse("${heading(foolsJourney)} is only for the Major Arcana")
        }
    }
    if (number != null) file.section(LensType.NUMEROLOGY.title)

    fun lens(type: LensType): Lens? = when (type) {
        LensType.CORE_MEANING ->
            Lens.CoreMeaning(orientationMeaning("upright", UPRIGHT), orientationMeaning("reversed", REVERSED))
        LensType.FOOLS_JOURNEY ->
            if (arcana == Arcana.MAJOR) Lens.FoolsJourney(file.paragraph(foolsJourney, MOST_SENTENCES)) else null
        LensType.REFLECTION_QUESTIONS -> {
            file.section(type.title)
            val questions = file.items(type.title)
            for (question in questions) file.refuseLong(question, "a question under ${heading(type.title)}", MOST_SENTENCES)
            Lens.ReflectionQuestions(questions)
        }
        else -> shared.getValue(type).ifEmpty { null }?.let { Lens.OfCorrespondences(type, it) }
    }

    return Card(file.id, name, arcana, number, LensType.entries.mapNotNull(::lens))
}
