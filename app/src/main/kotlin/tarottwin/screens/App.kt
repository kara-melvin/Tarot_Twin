package tarottwin.screens

import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import tarottwin.core.Core

/** What the window can show, and the [section] of the menu it belongs to. The opening screen belongs to none. */
private sealed class Page(val section: Section?) {
    data object Opening : Page(null)
    data object Journal : Page(Section.JOURNAL)
    data object NewReading : Page(Section.JOURNAL)
    data class OpenReading(val id: String, val openPosition: Int? = null) : Page(Section.JOURNAL)
    data object Spreads : Page(Section.SPREADS)
    data class OpenSpread(val id: String) : Page(Section.SPREADS)
    data class CardLibrary(val view: CardLibraryView = CardLibraryView()) : Page(Section.CARD_LIBRARY)
    data object Correspondences : Page(Section.CARD_LIBRARY)

    /** [from] is the page that led to it, as it was left. */
    data class OpenCorrespondence(val id: String, val from: Page, val open: OpenCard? = null) : Page(Section.CARD_LIBRARY)
    data object Settings : Page(Section.SETTINGS)
}

private fun firstPage(section: Section) = when (section) {
    Section.JOURNAL -> Page.Journal
    Section.SPREADS -> Page.Spreads
    Section.CARD_LIBRARY -> Page.CardLibrary()
    Section.SETTINGS -> Page.Settings
}

private val pageWidth = 1400.dp

/** Wider, because a canvas is drawn larger where there is room. */
private val canvasPageWidth = 1800.dp
private val pageMargins = PaddingValues(start = 40.dp, top = 36.dp, end = 40.dp, bottom = 56.dp)

/** Everything inside the window. [version] is that of the installed app, or null in one that was not installed. */
@Composable
fun App(core: Core, reduceMotion: Boolean, version: String?) = CompositionLocalProvider(
    LocalReduceMotion provides reduceMotion,
    scrollingIntoSight(reduceMotion),
    LocalTextSelectionColors provides TextSelectionColors(Colors.ink, Colors.writingSelection),
    LocalContextMenuRepresentation provides DefaultContextMenuRepresentation(
        backgroundColor = Colors.paper, textColor = Colors.ink, itemHoverColor = Colors.paperHover, disabledTextColor = Colors.inkSecondary,
    ),
) {
    var page by remember { mutableStateOf<Page>(Page.Opening) }
    var starsStopped by remember { mutableStateOf(core.starsStopped) }

    Sky(drifting = !reduceMotion && !starsStopped)
    Column {
        Menu(page.section, onOpeningScreen = { page = Page.Opening }, onChosen = { page = firstPage(it) })
        key(page) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val visible = maxHeight - pageMargins.calculateTopPadding() - pageMargins.calculateBottomPadding()
                // What is left between the sky above and below a Card's sheet in the Card Library.
                val tallestSheet = (maxHeight - 88.dp).coerceAtLeast(240.dp)
                when (val shown = page) {
                    // A little above the middle, where the sky is lightest.
                    Page.Opening -> OpeningScreen(Modifier.align(BiasAlignment(0f, -0.2f))) { page = Page.NewReading }
                    Page.Journal -> ScrollingPage { Journal(core, onOpen = { page = Page.OpenReading(it) }, onNew = { page = Page.NewReading }) }
                    Page.NewReading -> ScrollingPage { NewReading(core, onStarted = { page = Page.OpenReading(it) }) }
                    // It scrolls by itself, because its Notes stay where they are.
                    is Page.OpenReading ->
                        OpenReading(
                            core, shown.id, shown.openPosition, visible, pageMargins, Modifier.align(Alignment.TopCenter).widthIn(max = canvasPageWidth).fillMaxSize(),
                        ) { id, leaving ->
                            page = Page.OpenCorrespondence(id, from = shown.copy(openPosition = leaving))
                        }
                    Page.Spreads -> ScrollingPage { Spreads(core, onOpen = { page = Page.OpenSpread(it) }) }
                    is Page.OpenSpread -> ScrollingPage(canvasPageWidth) {
                        val spread = core.getSpread(shown.id)
                        if (spread.isStarter) {
                            StarterSpread(core, spread, visible, Modifier.fillMaxWidth()) { page = Page.OpenSpread(it) }
                        } else {
                            OpenSpread(core, shown.id, visible, Modifier.fillMaxWidth())
                        }
                    }
                    is Page.CardLibrary -> ScrollingPage {
                        CardLibrary(core, shown.view, tallestSheet, onCorrespondences = { page = Page.Correspondences }) { id, leaving ->
                            page = Page.OpenCorrespondence(id, from = Page.CardLibrary(leaving))
                        }
                    }
                    Page.Correspondences -> ScrollingPage {
                        Correspondences(core, onCards = { page = Page.CardLibrary() }) { page = Page.OpenCorrespondence(it, from = shown) }
                    }
                    is Page.OpenCorrespondence -> ScrollingPage {
                        OpenCorrespondence(core, shown.id, shown.open, tallestSheet, onBack = { page = shown.from }) { id, leaving ->
                            page = Page.OpenCorrespondence(id, from = shown.copy(open = leaving))
                        }
                    }
                    Page.Settings -> ScrollingPage {
                        Settings(version, starsStopped) {
                            core.setStarsStopped(it)
                            starsStopped = core.starsStopped
                        }
                    }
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
