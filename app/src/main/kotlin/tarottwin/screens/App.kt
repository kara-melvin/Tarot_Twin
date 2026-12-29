package tarottwin.screens

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import tarottwin.core.Core

private enum class Section(val title: String) { JOURNAL("Journal"), SPREADS("Spreads"), CARD_LIBRARY("Card Library") }

/** What the window can show, and the [section] of the menu it belongs to. */
private sealed class Page(val section: Section) {
    data object Journal : Page(Section.JOURNAL)
    data object NewReading : Page(Section.JOURNAL)
    data class OpenReading(val id: String) : Page(Section.JOURNAL)
    data object Spreads : Page(Section.SPREADS)
    data class OpenSpread(val id: String) : Page(Section.SPREADS)
    data object CardLibrary : Page(Section.CARD_LIBRARY)
}

private fun firstPage(section: Section) = when (section) {
    Section.JOURNAL -> Page.Journal
    Section.SPREADS -> Page.Spreads
    Section.CARD_LIBRARY -> Page.CardLibrary
}

private val pageWidth = 1400.dp

/** Wider, because a canvas is drawn larger where there is room. */
private val canvasPageWidth = 1800.dp
private val pageMargins = PaddingValues(start = 40.dp, top = 36.dp, end = 40.dp, bottom = 56.dp)

/** Everything inside the window. */
@Composable
fun App(core: Core, reduceMotion: Boolean) = CompositionLocalProvider(
    LocalReduceMotion provides reduceMotion,
    scrollingIntoSight(reduceMotion),
    LocalTextSelectionColors provides TextSelectionColors(Colors.ink, Colors.writingSelection),
    LocalContextMenuRepresentation provides DefaultContextMenuRepresentation(
        backgroundColor = Colors.paper, textColor = Colors.ink, itemHoverColor = Colors.paperHover, disabledTextColor = Colors.inkSecondary,
    ),
) {
    // Until the opening screen exists (#31).
    var page by remember { mutableStateOf<Page>(Page.CardLibrary) }

    Sky()
    Column {
        Menu(page.section) { page = firstPage(it) }
        key(page) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val visible = maxHeight - pageMargins.calculateTopPadding() - pageMargins.calculateBottomPadding()
                // What the first row of Cards leaves above and below their sheets when nothing is scrolled.
                val tallestSheet = (maxHeight - 88.dp).coerceAtLeast(240.dp)
                when (val shown = page) {
                    Page.Journal -> ScrollingPage { Journal(core, onOpen = { page = Page.OpenReading(it) }, onNew = { page = Page.NewReading }) }
                    Page.NewReading -> ScrollingPage { NewReading(core, onStarted = { page = Page.OpenReading(it) }) }
                    // It scrolls by itself, because its Notes stay where they are.
                    is Page.OpenReading ->
                        OpenReading(core, shown.id, visible, pageMargins, Modifier.align(Alignment.TopCenter).widthIn(max = canvasPageWidth).fillMaxSize())
                    Page.Spreads -> ScrollingPage { Spreads(core, onOpen = { page = Page.OpenSpread(it) }) }
                    is Page.OpenSpread -> ScrollingPage(canvasPageWidth) { OpenSpread(core, shown.id, visible, Modifier.fillMaxWidth()) }
                    Page.CardLibrary -> ScrollingPage { Cards(core, tallestSheet, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

/** A page that scrolls as a whole if it is higher than the window. Its margins are inside what scrolls. Outside it, they would cut off the light around the Cards. */
@Composable
private fun ScrollingPage(widest: Dp = pageWidth, page: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
        Box(Modifier.widthIn(max = widest).fillMaxWidth().padding(pageMargins), Alignment.TopCenter) { page() }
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
