package tarottwin.core

import java.nio.file.Path
import kotlin.io.path.createDirectories

/** What a list of Cards needs to show one. */
data class CardSummary(val id: String, val name: String)

/** The one way into the app's rules and data. It knows nothing of Compose or the screen. */
class Core(dataFolder: Path, private val content: Content) {
    init {
        dataFolder.createDirectories()
    }

    fun listCards(): List<CardSummary> = content.cards.map { CardSummary(it.id, it.name) }

    fun getCard(id: String): Card =
        requireNotNull(content.cards.find { it.id == id }) { "There is no Card \"$id\"" }
}
