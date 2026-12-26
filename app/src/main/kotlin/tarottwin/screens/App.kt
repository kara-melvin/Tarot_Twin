package tarottwin.screens

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import tarottwin.core.Core

private enum class Section(val title: String) { SPREADS("Spreads"), CARD_LIBRARY("Card Library") }

private val pageWidth = 1400.dp

/** Wider, because a Spread's canvas is drawn larger where there is room. */
private val openSpreadWidth = 1800.dp
private val marginAbove = 36.dp
private val marginBelow = 56.dp

/** Everything inside the window. */
@Composable
fun App(core: Core, reduceMotion: Boolean) = CompositionLocalProvider(
    LocalReduceMotion provides reduceMotion,
    LocalTextSelectionColors provides TextSelectionColors(Colors.ink, Colors.writingSelection),
    LocalContextMenuRepresentation provides DefaultContextMenuRepresentation(
        backgroundColor = Colors.paper, textColor = Colors.ink, itemHoverColor = Colors.paperHover, disabledTextColor = Colors.inkSecondary,
    ),
) {
    // Until the opening screen exists (#31).
    var section by remember { mutableStateOf(Section.CARD_LIBRARY) }
    var openSpread by remember { mutableStateOf<String?>(null) }

    Sky()
    Column {
        Menu(section) {
            section = it
            openSpread = null
        }
        key(section, openSpread) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val visible = maxHeight - marginAbove - marginBelow
                // What the first row of Cards leaves above and below their sheets when nothing is scrolled.
                val tallestSheet = (maxHeight - 88.dp).coerceAtLeast(240.dp)
                // The margins are inside what scrolls. Outside it, they would cut off the light around the Cards.
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
                    val margins = Modifier.widthIn(max = if (openSpread == null) pageWidth else openSpreadWidth).fillMaxWidth()
                        .padding(start = 40.dp, top = marginAbove, end = 40.dp, bottom = marginBelow)
                    val spread = openSpread
                    when {
                        section == Section.CARD_LIBRARY -> Cards(core, tallestSheet, margins)
                        spread != null -> OpenSpread(core, spread, visible, margins)
                        else -> Box(margins, Alignment.TopCenter) { Spreads(core, onOpen = { openSpread = it }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Menu(active: Section, onChosen: (Section) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(4.dp)) {
        BasicText("Tarot Twin", Modifier.padding(top = 12.dp, end = 16.dp, bottom = 12.dp), Type.menu)
        for (section in Section.entries) MenuItem(section.title, section == active) { onChosen(section) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.onSkyRule))
}

@Composable
private fun MenuItem(name: String, active: Boolean, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val underline = if (active) Colors.gold else if (interactions.isPointedAt()) Colors.onSkyRule else null
    BasicText(
        name,
        Modifier
            .button(name, interactions, onClick)
            .semantics { selected = active }
            .drawBehind {
                val thickness = 2.dp.toPx()
                underline?.let { drawRect(it, Offset(0f, size.height - thickness), Size(size.width, thickness)) }
            }
            .padding(12.dp),
        if (active) Type.activeMenuItem else Type.menuItem,
    )
}
