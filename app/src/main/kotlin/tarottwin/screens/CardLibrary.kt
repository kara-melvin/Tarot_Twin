package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tarottwin.core.Core

/** Between a sheet of paper and the Cards under it. */
private val aboveCards = 36.dp

/** How the Card Library was left, so that the person finds it like that when they come back from the page of a Correspondence. */
data class CardLibraryView(val search: String = "", val open: OpenCard? = null)

/** Every Card, or only those that the person searches for. It opens as they left it, in this [view]. */
@Composable
fun CardLibrary(
    core: Core, view: CardLibraryView, tallestSheet: Dp, onCorrespondences: () -> Unit, onCorrespondence: (id: String, leaving: CardLibraryView) -> Unit,
) {
    var search by remember { mutableStateOf(view.search) }
    var parts by remember { mutableStateOf(core.searchCardLibrary(search)) }
    var open by remember { mutableStateOf(view.open) }

    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(aboveCards)) {
        Ledger("Card Library", button = { LibraryTabs(cards = true, onCorrespondences) }) {
            val onSearch = { text: String ->
                search = text
                parts = core.searchCardLibrary(text)
                // A sheet has nothing to lie over once its Card is gone.
                val found = parts.flatMap { part -> part.cards.map { it.id } }
                open = open?.takeIf { it.id in found && it.over in found }
            }
            RuledField("Find a Card by name or keyword", search, onSearch, singleLine = true)
            if (parts.isEmpty()) BasicText("No Card has this in its name or its keywords.", Modifier.padding(top = 14.dp), Type.bodySecondary)
        }
        Cards(core, parts, open, tallestSheet, onOpen = { open = it }) { onCorrespondence(it, CardLibraryView(search, open)) }
    }
}

/** Every Correspondence, by its kind. Each leads to its page. */
@Composable
fun Correspondences(core: Core, onCards: () -> Unit, onCorrespondence: (id: String) -> Unit) {
    val kinds = remember { core.listCorrespondences() }
    // In the same place as the sheet above the Cards.
    Box(Modifier.fillMaxWidth()) {
        Ledger("Card Library", button = { LibraryTabs(cards = false, onCards) }) {
            for ((kind, correspondences) in kinds) {
                PaperRule()
                BasicText(kind.plural, Modifier.padding(top = 10.dp).semantics { heading() }, Type.lensPart)
                FlowRow(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    for (correspondence in correspondences) CorrespondenceLink(correspondence, Type.link, onClick = onCorrespondence)
                }
            }
        }
    }
}

/** What a Correspondence means, and the Cards it appears on. The sheet of the [opened] one, if there is one, is open from the start. */
@Composable
fun OpenCorrespondence(
    core: Core, id: String, opened: OpenCard?, tallestSheet: Dp, onBack: () -> Unit, onCorrespondence: (id: String, leaving: OpenCard?) -> Unit,
) {
    val correspondence = remember { core.getCorrespondence(id) }
    val parts = remember { core.findCardsWith(id) }
    var open by remember { mutableStateOf(opened) }
    val top = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(aboveCards)) {
        Box(Modifier.bringIntoViewRequester(top)) {
            Ledger(correspondence.name, button = { PaperButton("Back", onClick = onBack) }) {
                BasicText(correspondence.kind.title, style = Type.lensPart)
                BasicText(correspondence.interpretation, style = Type.body)
            }
        }
        Cards(core, parts, open, tallestSheet, onOpen = { open = it }) {
            if (it == id) {
                // The person is on its page already, under the sheet.
                open = null
                scope.launch { top.bringIntoView() }
            } else {
                onCorrespondence(it, open)
            }
        }
    }
}

/** The two parts of the Card Library: its [cards], and the Correspondences. */
@Composable
private fun LibraryTabs(cards: Boolean, onOther: () -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    PaperButton("Cards", chosen = cards) { if (!cards) onOther() }
    PaperButton("Correspondences", chosen = !cards) { if (cards) onOther() }
}
