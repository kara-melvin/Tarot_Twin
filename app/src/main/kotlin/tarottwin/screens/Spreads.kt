package tarottwin.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tarottwin.core.Core

/** Every Spread, a line each. */
@Composable
fun Spreads(core: Core, onOpen: (id: String) -> Unit) {
    val spreads = remember { core.listSpreads() }
    Ledger("Spreads", button = { GoldButton("New Spread") { onOpen(core.createSpread().id) } }) {
        if (spreads.isEmpty() && core.unopenedSpreads.isEmpty()) LedgerNote("You have no Spreads yet.")
        for (spread in spreads) LedgerLine(spread.title, spread.description) { onOpen(spread.id) }
        for (problem in core.unopenedSpreads) LedgerNote(problem)
    }
}
