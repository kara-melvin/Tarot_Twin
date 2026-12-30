package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The parts of the app that the menu leads to. */
enum class Section(val title: String) { JOURNAL("Journal"), SPREADS("Spreads"), CARD_LIBRARY("Card Library"), SETTINGS("Settings") }

/** The menu along the top of every screen. No section is [active] on the opening screen, to which the app's name leads. */
@Composable
fun Menu(active: Section?, onOpeningScreen: () -> Unit, onChosen: (Section) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        AppName(onOpeningScreen)
        for (section in Section.entries - Section.SETTINGS) {
            MenuItem(section, section == active, Modifier.padding(end = 4.dp), onChosen) {
                BasicText(section.title, style = if (it) Type.activeMenuItem else Type.menuItem)
            }
        }
        Spacer(Modifier.weight(1f))
        MenuItem(Section.SETTINGS, active == Section.SETTINGS, onChosen = onChosen) {
            Gear(if (it) Colors.gold else Colors.onSky)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.onSkyRule))
}

@Composable
private fun AppName(onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    BasicText(
        "Tarot Twin",
        Modifier.button("Tarot Twin", interactions, onClick).padding(top = 12.dp, end = 16.dp, bottom = 12.dp),
        if (interactions.isPointedAt()) Type.menuItem else Type.menu,
    )
}

@Composable
private fun MenuItem(section: Section, active: Boolean, modifier: Modifier = Modifier, onChosen: (Section) -> Unit, content: @Composable (active: Boolean) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val underline = if (active) Colors.gold else if (interactions.isPointedAt()) Colors.onSkyRule else null
    Box(
        modifier
            .button(section.title, interactions, { onChosen(section) })
            .semantics { selected = active }
            .drawBehind {
                val thickness = 2.dp.toPx()
                underline?.let { drawRect(it, Offset(0f, size.height - thickness), Size(size.width, thickness)) }
            }
            .padding(12.dp),
    ) { content(active) }
}

/** The gear, a square of the grid to each letter. */
private val gear = listOf(
    "....##....",
    ".#.####.#.",
    "..######..",
    ".###..###.",
    "###....###",
    "###....###",
    ".###..###.",
    "..######..",
    ".#.####.#.",
    "....##....",
)

@Composable
private fun Gear(color: Color) {
    // In a box as high as the words beside it.
    Box(Modifier.height(with(LocalDensity.current) { Type.menu.lineHeight.toDp() }), Alignment.Center) {
        Spacer(Modifier.size(20.dp).drawWithCache {
            val side = size.width / gear.size
            // One path, so that no seams show between the squares.
            val squares = Path().apply {
                for ((y, row) in gear.withIndex()) for ((x, square) in row.withIndex()) {
                    if (square == '#') addRect(Rect(Offset(x * side, y * side), Size(side, side)))
                }
            }
            onDrawBehind { drawPath(squares, color) }
        })
    }
}
