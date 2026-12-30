package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Spread

/** Every Spread, a line each. One that is new or a copy is opened at once. */
@Composable
fun Spreads(core: Core, onOpen: (id: String) -> Unit) {
    var spreads by remember { mutableStateOf(core.listSpreads()) }
    // The Spread that the person may be about to delete.
    var deleting by remember { mutableStateOf<String?>(null) }
    val justDeleted = remember { JustDeleted() }

    Ledger("Spreads", widest = wideLedger, button = { GoldButton("New Spread") { onOpen(core.createSpread().id) } }) {
        DeletableLines(justDeleted) {
            for (spread in spreads) key(spread.id) {
                if (spread.id == deleting) {
                    DeletingLine(spread.title, "This cannot be undone. Your Readings with it stay as they are.", spreadLineHeight, onKept = { deleting = null }) {
                        core.deleteSpread(spread.id)
                        justDeleted.begin()
                        spreads = core.listSpreads()
                        deleting = null
                    }
                } else {
                    SpreadLine(spread, onClick = { onOpen(spread.id) }) {
                        PaperButton("Copy", name = "Copy ${spread.label}") { onOpen(core.copySpread(spread.id).id) }
                        if (!spread.isStarter) PaperButton("Delete", name = "Delete ${spread.label}") { deleting = spread.id }
                    }
                }
            }
        }
        for (problem in core.unopenedSpreads) LedgerNote(problem)
    }
}

/** A picture and the space above and below it. */
private val spreadLineHeight = spreadPictureHeight + ledgerLineMargin * 2

/** What a screen reader calls a Spread in a list. */
private val Spread.label get() = if (isStarter) "$title, Starter Spread" else title

/** The picture, the name and the description of a Spread, to click, and its [buttons]. If there is a [problem], it says that instead, and cannot be clicked. */
@Composable
fun SpreadLine(spread: Spread, problem: String? = null, onClick: () -> Unit, buttons: @Composable RowScope.() -> Unit = {}) {
    val more = problem ?: spread.description.trim()
    PaperRule()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).ledgerButton(if (problem == null) spread.label else "${spread.label}. $problem", enabled = problem == null, onClick),
            Arrangement.spacedBy(20.dp),
            Alignment.CenterVertically,
        ) {
            SpreadPicture(spread.positions)
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicText(
                        spread.title, Modifier.weight(1f, fill = false), if (problem == null) Type.body else Type.bodySecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (spread.isStarter) BasicText("Starter Spread", style = Type.fieldName, maxLines = 1)
                }
                if (more.isNotEmpty()) BasicText(more, style = Type.bodySecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        buttons()
    }
}
