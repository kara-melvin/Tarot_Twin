package tarottwin.core

import java.nio.file.Path
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlin.io.path.createDirectories
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** What a list of Cards needs to show one. */
data class CardSummary(val id: String, val name: String)

/** The Major Arcana or a suit, with [cards] of it in the order of the deck. */
data class DeckPart(val name: String, val cards: List<CardSummary>)

private val lineBreak = Regex("\\R")

/** What the name of a copy ends with. */
private val copyEnding = Regex(" copy( \\d+)?$")

internal fun String.onOneLine() = replace(lineBreak, " ")

/** The line in the settings file that is there while the stars are stopped. */
private const val STARS_STOPPED = "STARS_STOPPED"

/**
 * The one way into the app's rules and data. It knows nothing of Compose or the screen.
 * Every change to a Spread or a Reading, and the deletion of one, is saved by itself within [saveDelay]; call [save] before the app closes.
 */
class Core(
    dataFolder: Path,
    private val content: Content,
    saveDelay: Duration = 500.milliseconds,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val collapsedLensesFile = RememberedFile(dataFolder.createDirectories(), "collapsed-lenses")
    private val settingsFile = RememberedFile(dataFolder, "settings")
    private val spreadFiles = SpreadFiles(dataFolder)
    private val readingFiles = ReadingFiles(dataFolder, content.cards.mapTo(mutableSetOf()) { it.id })

    /** The person's own Spreads. The Starter Spreads are never among them. */
    private val spreads = mutableMapOf<String, Spread>()
    private val readings = mutableMapOf<String, Reading>()
    private val autosave = Autosave(saveDelay)

    /** The Lenses that are collapsed, on every Card alike. Until the person changes that, only Core Meaning is expanded. */
    var collapsedLenses: Set<LensType> =
        collapsedLensesFile.read()?.let { names -> LensType.entries.filter { it.name in names }.toSet() } ?: (LensType.entries.toSet() - LensType.CORE_MEANING)
        private set

    /** Whether the person has stopped the stars. */
    var starsStopped: Boolean = STARS_STOPPED in settingsFile.read().orEmpty()
        private set

    /** What to tell the person about each saved Spread that cannot be opened. Its document is left as it is. */
    val unopenedSpreads: List<String>

    /** The same about each saved Reading that cannot be opened. */
    val unopenedReadings: List<String>

    init {
        val savedSpreads = spreadFiles.read()
        savedSpreads.opened.associateByTo(spreads) { it.id }
        unopenedSpreads = savedSpreads.problems
        val savedReadings = readingFiles.read()
        savedReadings.opened.associateByTo(readings) { it.id }
        unopenedReadings = savedReadings.problems
    }

    /** The Cards whose names contain [partOfName], in capitals or not. A part of the deck that has none of them is left out. */
    fun findCards(partOfName: String): List<DeckPart> = cardsThat { it.name.contains(partOfName.trim(), ignoreCase = true) }

    /** The same with the Cards that have [text] in their names or in a keyword of either Orientation. If [text] is blank, they are all there. */
    fun searchCardLibrary(text: String): List<DeckPart> = cardsThat { card ->
        (card.keywords + card.name).any { it.contains(text.trim(), ignoreCase = true) }
    }

    fun getCard(id: String): Card =
        requireNotNull(content.cards.find { it.id == id }) { "There is no Card \"$id\"" }

    fun getCorrespondence(id: String): Correspondence =
        requireNotNull(content.correspondences.find { it.id == id }) { "There is no Correspondence \"$id\"" }

    /**
     * Every Correspondence that is on a Card, by its kind. Numbers, suits and signs are in the order in which they are first met
     * in the deck, which is also the one in which people count them. The others are by name.
     */
    fun listCorrespondences(): Map<CorrespondenceKind, List<Correspondence>> {
        val met = content.correspondences.groupBy { it.kind }
        return CorrespondenceKind.entries.filter { it in met }.associateWith { kind ->
            met.getValue(kind).let { if (kind.inDeckOrder) it else it.sortedBy(Correspondence::name) }
        }
    }

    /** Every Card that a Correspondence appears on, by the parts of the deck. A part that has none of them is left out. */
    fun findCardsWith(correspondenceId: String): List<DeckPart> {
        val correspondence = getCorrespondence(correspondenceId)
        return cardsThat { correspondence in it.correspondences }
    }

    /**
     * A Card's picture, as a JPEG file: the smallest there is that is at least [width] pixels wide, or else the largest.
     * Null if the Card has none yet.
     */
    fun getArtwork(id: String, width: Int): ByteArray? =
        if (width <= THUMBNAIL_WIDTH) content.artwork.thumbnail(id) else content.artwork.large(id)

    fun setCollapsed(lens: LensType, collapsed: Boolean) {
        collapsedLenses = if (collapsed) collapsedLenses + lens else collapsedLenses - lens
        collapsedLensesFile.write(collapsedLenses.mapTo(mutableSetOf()) { it.name })
    }

    /** Stops the stars, or lets them drift again. */
    fun setStarsStopped(stopped: Boolean) {
        starsStopped = stopped
        settingsFile.write(if (stopped) setOf(STARS_STOPPED) else emptySet())
    }

    /** The Starter Spreads, the smallest first, and then the person's own Spreads, by name. */
    fun listSpreads(): List<Spread> = starterSpreads + spreads.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

    fun getSpread(id: String): Spread =
        requireNotNull(spreads[id] ?: starterSpreads.find { it.id == id }) { "There is no Spread \"$id\"" }

    fun createSpread(): Spread = Spread(UUID.randomUUID().toString(), name = "", description = "").also(::keep)

    /**
     * Makes a Spread of the person's own that is the same as this one, which may be a Starter Spread, and returns it.
     * Its name says that it is a copy, unless the other one has no name.
     */
    fun copySpread(id: String): Spread {
        val original = getSpread(id)
        return original.copy(id = UUID.randomUUID().toString(), name = nameOfCopy(original.name), isStarter = false).also(::keep)
    }

    /** Gives a Spread a name, which is kept on one line, and returns the Spread as it now is. */
    fun renameSpread(id: String, name: String): Spread = changeableSpread(id).copy(name = name.onOneLine()).also(::keep)

    /** Gives a Spread a description, and returns the Spread as it now is. */
    fun describeSpread(id: String, description: String): Spread = changeableSpread(id).copy(description = description).also(::keep)

    /** Deletes one of the person's own Spreads for good. The Readings that were started from it stay as they are. */
    fun deleteSpread(id: String) {
        changeableSpread(id)
        spreads -= id
        autosave.add(id) { spreadFiles.delete(id) }
    }

    /** Adds a Position with the next number, in a free place if there is one, and returns the Spread as it now is. */
    fun addPosition(id: String): Spread {
        val spread = changeableSpread(id)
        return spread.copy(positions = spread.positions + Position.after(spread.positions)).also(::keep)
    }

    /** Gives a Position a name, which is kept on one line, and returns the Spread as it now is. */
    fun renamePosition(id: String, number: Int, name: String): Spread = changePosition(id, number) { it.copy(name = name.onOneLine()) }

    /** Gives a Position its meaning, and returns the Spread as it now is. */
    fun setPositionMeaning(id: String, number: Int, meaning: String): Spread = changePosition(id, number) { it.copy(meaning = meaning) }

    /**
     * Moves the middle of a Position to [x], [y] on the [Canvas], or as near as it can be, and returns the Spread as it now is.
     * With [snap], a Position that would lie almost in line with another is put exactly in line with it.
     */
    fun movePosition(id: String, number: Int, x: Int, y: Int, snap: Boolean = false): Spread = changePositions(id, number) { positions ->
        val others = if (snap) positions.filter { it.number != number } else emptyList()
        positions.map { if (it.number == number) it.movedTo(snapped(x, others.map(Position::middleX)), snapped(y, others.map(Position::middleY))) else it }
    }

    /** Rotates a Position clockwise by [degrees], or the other way if they are negative, without changing where the person put it, and returns the Spread as it now is. */
    fun rotatePosition(id: String, number: Int, degrees: Int): Spread = changePosition(id, number) { it.rotatedTo(it.rotation + degrees) }

    /** Gives a Position the number [to]. Those between its old number and its new one shift by one. Returns the Spread as it now is. */
    fun renumberPosition(id: String, number: Int, to: Int): Spread = changePositions(id, number) { positions ->
        requirePosition(positions, to)
        val renumbered = positions[number - 1]
        (positions - renumbered).toMutableList().apply { add(to - 1, renumbered) }
    }

    /** Removes a Position, with its name and meaning, and returns the Spread as it now is. */
    fun removePosition(id: String, number: Int): Spread = changePositions(id, number) { it - it[number - 1] }

    /** Every Reading, by date, the newest first. Those of one day are in the order in which they were started, the last one first. */
    fun listReadings(): List<Reading> = readings.values.sortedWith(compareByDescending(Reading::date).thenByDescending(Reading::started))

    /**
     * The Readings that have [text] in their name, which may be the default one, their Reading Question, their Notes or a Position note, in capitals or not.
     * They are in the same order as in [listReadings]. If [text] is blank, they are all there.
     */
    fun findReadings(text: String): List<Reading> = listReadings().filter { it.contains(text.trim()) }

    fun getReading(id: String): Reading = requireNotNull(readings[id]) { "There is no Reading \"$id\"" }

    /** Starts a Reading from a Spread as it is now, which must have a Position. Every Position of the Reading is empty. */
    fun startReading(spreadId: String): Reading {
        val spread = getSpread(spreadId)
        require(spread.canStartReading) { "The Spread has no Positions yet" }
        return Reading(UUID.randomUUID().toString(), now(), spread.name, spread.positions).also(::keep)
    }

    /** Deletes a Reading for good, with everything the person wrote in it. */
    fun deleteReading(id: String) {
        getReading(id)
        readings -= id
        autosave.add(id) { readingFiles.delete(id) }
    }

    /**
     * Places a Card in a Position of a Reading, instead of any Card that is there, and returns the Reading as it now is.
     * To change a Card's Orientation, place it again. One that is already in another Position of the Reading is refused.
     */
    fun placeCard(id: String, number: Int, cardId: String, orientation: Orientation = Orientation.UPRIGHT): Reading {
        val card = getCard(cardId)
        return changeCards(id, number) { cards ->
            val elsewhere = cards.entries.find { it.value.cardId == cardId && it.key != number }
            require(elsewhere == null) { "${card.name} is already placed in Position ${elsewhere?.key}" }
            cards + (number to PlacedCard(cardId, orientation))
        }
    }

    /** Takes the Card, if there is one, out of a Position of a Reading, and returns the Reading as it now is. */
    fun clearPosition(id: String, number: Int): Reading = changeCards(id, number) { it - number }

    /** Gives a Reading a name, which is kept on one line, or its default one again if the name is blank, and returns the Reading as it now is. */
    fun renameReading(id: String, name: String): Reading = getReading(id).copy(name = name.onOneLine()).also(::keep)

    /** Gives a Reading another date, and returns the Reading as it now is. */
    fun setReadingDate(id: String, date: LocalDate): Reading = getReading(id).copy(date = date).also(::keep)

    /** Replaces the Notes of a Reading, and returns the Reading as it now is. */
    fun writeNotes(id: String, notes: FormattedText): Reading = getReading(id).copy(notes = notes).also(::keep)

    /** Replaces the Reading Question of a Reading, which is empty if the person asks nothing, and returns the Reading as it now is. */
    fun writeQuestion(id: String, question: String): Reading = getReading(id).copy(question = question).also(::keep)

    /**
     * Replaces the note on a Position of a Reading, or takes it away if the new one is blank, and returns the Reading as it now is.
     * A note stays with its Position whatever Card is placed there.
     */
    fun writePositionNote(id: String, number: Int, note: FormattedText): Reading {
        val reading = getReading(id)
        requirePosition(reading.positions, number)
        val others = reading.positionNotes - number
        return reading.copy(positionNotes = if (note.isBlank) others else others + (number to note)).also(::keep)
    }

    /** Saves now whatever is not saved yet. Fails with an [java.io.IOException] if that is impossible; the changes then stay in the app. */
    fun save() = autosave.save()

    /** Those of the Cards that [match], by the parts of the deck and in its order. */
    private fun cardsThat(match: (Card) -> Boolean): List<DeckPart> {
        val found = content.cards.filter(match).associate { it.id to CardSummary(it.id, it.name) }
        return deckParts.map { (name, ids) -> DeckPart(name, ids.mapNotNull(found::get)) }.filter { it.cards.isNotEmpty() }
    }

    /** "One Card copy", or the first of "One Card copy 2" and so on that no Spread is called yet. A copy of a copy is numbered on. */
    private fun nameOfCopy(name: String): String {
        if (name.isBlank()) return ""
        val first = name.trim().replace(copyEnding, "") + " copy"
        val taken = listSpreads().mapTo(mutableSetOf()) { it.name.trim().lowercase() }
        return (sequenceOf(first) + generateSequence(2) { it + 1 }.map { "$first $it" }).first { it.lowercase() !in taken }
    }

    /** One of the person's own Spreads. A Starter Spread is refused. */
    private fun changeableSpread(id: String): Spread = getSpread(id).also {
        require(!it.isStarter) { "\"${it.title}\" is a Starter Spread, which cannot be changed or deleted" }
    }

    private fun changePosition(id: String, number: Int, change: (Position) -> Position): Spread =
        changePositions(id, number) { positions -> positions.map { if (it.number == number) change(it) else it } }

    /** Makes [change], which is about the Position with this [number], and numbers the Positions in the order it leaves them in. */
    private fun changePositions(id: String, number: Int, change: (List<Position>) -> List<Position>): Spread {
        val spread = changeableSpread(id)
        requirePosition(spread.positions, number)
        return spread.copy(positions = change(spread.positions).mapIndexed { index, position -> position.copy(number = index + 1) }).also(::keep)
    }

    private fun changeCards(id: String, number: Int, change: (Map<Int, PlacedCard>) -> Map<Int, PlacedCard>): Reading {
        val reading = getReading(id)
        requirePosition(reading.positions, number)
        return reading.copy(cards = change(reading.cards)).also(::keep)
    }

    private fun requirePosition(positions: List<Position>, number: Int) =
        require(number in 1..positions.size) { "There is no Position $number" }

    private fun keep(spread: Spread) {
        spreads[spread.id] = spread
        autosave.add(spread.id) { spreadFiles.write(spread) }
    }

    private fun keep(reading: Reading) {
        readings[reading.id] = reading
        autosave.add(reading.id) { readingFiles.write(reading) }
    }
}
