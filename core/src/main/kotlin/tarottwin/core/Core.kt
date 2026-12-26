package tarottwin.core

import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.createDirectories
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** What a list of Cards needs to show one. */
data class CardSummary(val id: String, val name: String)

private val lineBreak = Regex("\\R")

/**
 * The one way into the app's rules and data. It knows nothing of Compose or the screen.
 * Every change to a Spread is saved by itself within [saveDelay]; call [save] before the app closes.
 */
class Core(dataFolder: Path, private val content: Content, saveDelay: Duration = 500.milliseconds) {
    private val collapsedLensesFile = CollapsedLensesFile(dataFolder.createDirectories())
    private val spreadFiles = SpreadFiles(dataFolder)
    private val spreads = mutableMapOf<String, Spread>()
    private val autosave = Autosave(saveDelay, spreadFiles::write)

    /** The Lenses that are collapsed, on every Card alike. Until the person changes that, only Core Meaning is expanded. */
    var collapsedLenses: Set<LensType> = collapsedLensesFile.read() ?: (LensType.entries.toSet() - LensType.CORE_MEANING)
        private set

    /** What to tell the person about each saved Spread that cannot be opened. Its document is left as it is. */
    val unopenedSpreads: List<String>

    init {
        val saved = spreadFiles.read()
        saved.opened.associateByTo(spreads) { it.id }
        unopenedSpreads = saved.problems
    }

    fun listCards(): List<CardSummary> = content.cards.map { CardSummary(it.id, it.name) }

    fun getCard(id: String): Card =
        requireNotNull(content.cards.find { it.id == id }) { "There is no Card \"$id\"" }

    /**
     * A Card's picture, as a JPEG file: the smallest there is that is at least [width] pixels wide, or else the largest.
     * Null if the Card has none yet.
     */
    fun getArtwork(id: String, width: Int): ByteArray? =
        if (width <= THUMBNAIL_WIDTH) content.artwork.thumbnail(id) else content.artwork.large(id)

    fun setCollapsed(lens: LensType, collapsed: Boolean) {
        collapsedLenses = if (collapsed) collapsedLenses + lens else collapsedLenses - lens
        collapsedLensesFile.write(collapsedLenses)
    }

    /** Every Spread, by name. */
    fun listSpreads(): List<Spread> = spreads.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

    fun getSpread(id: String): Spread = requireNotNull(spreads[id]) { "There is no Spread \"$id\"" }

    fun createSpread(): Spread = Spread(UUID.randomUUID().toString(), name = "", description = "").also(::keep)

    /** Gives a Spread a name, which is kept on one line, and returns the Spread as it now is. */
    fun renameSpread(id: String, name: String): Spread = getSpread(id).copy(name = name.replace(lineBreak, " ")).also(::keep)

    fun describeSpread(id: String, description: String) = keep(getSpread(id).copy(description = description))

    /** Saves now whatever is not saved yet. Fails with an [java.io.IOException] if that is impossible; the changes then stay in the app. */
    fun save() = autosave.save()

    private fun keep(spread: Spread) {
        spreads[spread.id] = spread
        autosave.add(spread)
    }
}
