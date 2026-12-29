package tarottwin.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import tarottwin.core.Core
import tarottwin.core.PlacedCard
import tarottwin.core.Position

private val underHeading = 28.dp

/**
 * One Reading: its day and its Spread's name, and under them its layout, which is made to fit in [visibleHeight] if it can.
 * Clicking an empty Position opens the card picker over it, and clicking a Card opens its sheet, which has a way to the picker.
 * All of it, the sheet too, stays within the width it is given. Every change goes straight to the Core, which saves it.
 */
@Composable
fun OpenReading(core: Core, id: String, visibleHeight: Dp, modifier: Modifier = Modifier) {
    var reading by remember { mutableStateOf(core.getReading(id)) }
    var openNumber by remember { mutableStateOf<Int?>(null) }
    // Whether the Card in the open Position is being changed in the card picker, and not read.
    var changing by remember { mutableStateOf(false) }
    val headingHeight = with(LocalDensity.current) { Type.dayOnSky.lineHeight.toDp() + Type.titleOnSky.lineHeight.toDp() } + underHeading

    BoxWithConstraints(modifier) {
        val width = maxWidth
        val scale = CanvasScale.toFit(width, visibleHeight - headingHeight)
        val open = reading.positions.find { it.number == openNumber }
        val toRead = if (changing) null else reading.cards[openNumber]

        Column(Modifier.fillMaxWidth()) {
            BasicText(reading.day, style = Type.dayOnSky)
            BasicText(
                reading.spreadTitle, Modifier.padding(bottom = underHeading).semantics { heading() }, Type.titleOnSky,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.fillMaxWidth()) {
                SpreadCanvas(
                    core,
                    reading.positions,
                    scale,
                    Modifier.align(Alignment.TopCenter),
                    reading.cards,
                    openNumber,
                    onOpen = {
                        openNumber = it
                        changing = false
                    },
                ) {
                    if (open != null && toRead == null) {
                        val choices = CardChoices(
                            onChosen = { cardId, orientation ->
                                reading = core.placeCard(id, open.number, cardId, orientation)
                                openNumber = null
                            },
                            onOrientation = { reading = core.placeCard(id, open.number, reading.cards.getValue(open.number).cardId, it) },
                            onCleared = {
                                reading = core.clearPosition(id, open.number)
                                openNumber = null
                            },
                        )
                        key(open.number) {
                            CardPicker(core, open, reading.cards, scale, tallest = visibleHeight, choices, onClosed = { openNumber = null })
                        }
                    }
                }
                if (open != null && toRead != null) {
                    key(open.number) {
                        PlacedCardSheet(core, open, toRead, scale, width, visibleHeight, onChange = { changing = true }, onClosed = { openNumber = null })
                    }
                }
            }
        }
    }
}

/**
 * The sheet of a Card in its Position. It may lie on the sky beside the canvas, which is in the middle of this [width],
 * and so hides fewer of the other Cards, but it never leaves the width or reaches below the canvas.
 */
@Composable
private fun PlacedCardSheet(
    core: Core, position: Position, placed: PlacedCard, scale: CanvasScale, width: Dp, visibleHeight: Dp, onChange: () -> Unit, onClosed: () -> Unit,
) {
    val sheet = remember { BringIntoViewRequester() }
    // In a low window, the page may have to scroll.
    LaunchedEffect(Unit) { sheet.bringIntoView() }

    val density = LocalDensity.current
    val besideCanvas = with(density) { ((width - scale.width) / 2).toPx() }
    CardSheet(
        core,
        remember { core.getCard(placed.cardId) },
        over = scale.bounds(position, density).translate(besideCanvas, 0f),
        within = DpSize(width, scale.height),
        tallest = min(visibleHeight, scale.height),
        Modifier.bringIntoViewRequester(sheet),
        CardInReading(position, placed.orientation, onChange),
        onClosed,
    )
}
