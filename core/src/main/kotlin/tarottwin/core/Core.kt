package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.createDirectories

/** What a list of Cards needs to show one. */
data class CardSummary(val id: String, val name: String)

/** The one way into the app's rules and data. It knows nothing of Compose or the screen. */
class Core(dataFolder: Path, private val content: Content) {
    private val collapsedLensesFile = CollapsedLensesFile(dataFolder.createDirectories())

    /** The Lenses that are collapsed, on every Card alike. Until the person changes that, only Core Meaning is expanded. */
    var collapsedLenses: Set<LensType> = collapsedLensesFile.read() ?: (LensType.entries.toSet() - LensType.CORE_MEANING)
        private set

    fun listCards(): List<CardSummary> = content.cards.map { CardSummary(it.id, it.name) }

    fun getCard(id: String): Card =
        requireNotNull(content.cards.find { it.id == id }) { "There is no Card \"$id\"" }

    fun setCollapsed(lens: LensType, collapsed: Boolean) {
        collapsedLenses = if (collapsed) collapsedLenses + lens else collapsedLenses - lens
        collapsedLensesFile.write(collapsedLenses)
    }
}
