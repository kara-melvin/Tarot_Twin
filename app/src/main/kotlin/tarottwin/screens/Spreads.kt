package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Spread

/** Every Spread, a line each, on one sheet of paper. */
@Composable
fun Spreads(core: Core, onOpen: (id: String) -> Unit, modifier: Modifier = Modifier) {
    val spreads = remember { core.listSpreads() }
    Column(modifier.widthIn(max = 760.dp).fillMaxWidth().paper().padding(start = 32.dp, top = 26.dp, end = 32.dp, bottom = 32.dp)) {
        Row(Modifier.padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("Spreads", Modifier.weight(1f).semantics { heading() }, Type.sheetTitle)
            GoldButton("New Spread") { onOpen(core.createSpread().id) }
        }
        if (spreads.isEmpty() && core.unopenedSpreads.isEmpty()) {
            PaperRule()
            BasicText("You have no Spreads yet.", Modifier.padding(top = 14.dp), Type.bodySecondary)
        }
        for (spread in spreads) SpreadLine(spread) { onOpen(spread.id) }
        for (problem in core.unopenedSpreads) {
            PaperRule()
            BasicText(problem, Modifier.padding(vertical = 14.dp), Type.bodySecondary)
        }
    }
}

@Composable
private fun SpreadLine(spread: Spread, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    PaperRule()
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (interactions.isPointedAt()) Modifier.background(Colors.paperHover) else Modifier)
            .button(spread.title, interactions, onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        BasicText(spread.title, style = Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (spread.description.isNotBlank()) {
            BasicText(spread.description.trim(), style = Type.bodySecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PaperRule() = Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.paperRule))

