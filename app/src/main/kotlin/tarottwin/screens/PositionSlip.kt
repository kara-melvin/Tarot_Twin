package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tarottwin.core.Canvas
import tarottwin.core.Position

private val slipWidth = 360.dp

/** How far from the middle of its Position the slip begins. */
private val besideMiddle = 18.dp

/** How much a Position is turned at a time, in degrees. */
private const val LITTLE_TURN = 15
private const val QUARTER_TURN = 90

/** What the person can change on a [PositionSlip]. */
class PositionChanges(
    val onNamed: (String) -> Unit,
    val onMeaning: (String) -> Unit,
    val onRotated: (degrees: Int) -> Unit,
    val onRenumbered: (to: Int) -> Unit,
    val onRemoved: () -> Unit,
)

/**
 * The small ruled slip on which the person writes a Position's name and meaning, and turns, renumbers or removes it.
 * It lies over one half of its Position, so that the other half shows how it is turned.
 * It stays open until the × or Remove is clicked, or another Position is opened.
 */
@Composable
fun PositionSlip(position: Position, isLast: Boolean, scale: CanvasScale, changes: PositionChanges, onClosed: () -> Unit) {
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (position.name.isEmpty()) nameField.requestFocus() }

    val heading = with(LocalDensity.current) { Type.fieldName.lineHeight.toDp() }

    OverHalfOf(position, scale, onClosed = onClosed) {
        RuledPaper {
            RuledField(
                "Name of Position ${position.number}",
                position.name,
                changes.onNamed,
                Modifier.padding(bottom = 14.dp).focusRequester(nameField),
                singleLine = true,
            )
            // A long meaning scrolls, so that the slip still fits on the canvas. This is the height of its heading and seven lines.
            Box(Modifier.heightIn(max = heading + ruledLine * 7).verticalScroll(rememberScrollState())) {
                Column { RuledField("Meaning", position.meaning, changes.onMeaning, lines = 4) }
            }
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
                PaperButton("Turn left") { changes.onRotated(-LITTLE_TURN) }
                PaperButton("Turn right") { changes.onRotated(LITTLE_TURN) }
                PaperButton("Quarter turn") { changes.onRotated(QUARTER_TURN) }
            }
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
                PaperButton("Lay earlier", enabled = position.number > 1) { changes.onRenumbered(position.number - 1) }
                PaperButton("Lay later", enabled = !isLast) { changes.onRenumbered(position.number + 1) }
                Spacer(Modifier.weight(1f))
                PaperButton("Remove") { changes.onRemoved() }
            }
        }
    }
}

/** Paper that lies over one half of a [position], so that the other half can be seen, with an × that closes it. */
@Composable
fun OverHalfOf(position: Position, scale: CanvasScale, modifier: Modifier = Modifier, onClosed: () -> Unit, paper: @Composable () -> Unit) {
    Box(
        Modifier
            .overHalfOf(position, scale)
            .width(slipWidth)
            .then(modifier)
            // Clicks on the paper stop here and do not reach the Positions underneath.
            .pointerInput(Unit) { }
            .semantics { isTraversalGroup = true },
    ) {
        paper()
        CloseButton(Modifier.align(Alignment.TopEnd).padding(4.dp), onClosed)
    }
}

/**
 * To the right of the Position's middle, or to the left if the canvas ends too soon. The narrowest canvas has room on neither
 * side of its own middle. There the slip reaches a little over the canvas's edge, into the margin of the page.
 */
private fun Modifier.overHalfOf(position: Position, scale: CanvasScale) = layout { measurable, constraints ->
    val slip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    // Where the person put it, which is the same however the Position is rotated, so that the slip stays still under the mouse while its buttons turn it.
    val (middle, top) = scale.pixels(position.x, position.y - Canvas.CARD_HEIGHT / 2, this)
    val beside = besideMiddle.roundToPx()
    val overEdge = (slipWidth + besideMiddle - narrowestCanvas / 2).roundToPx()
    val right = middle + beside
    val x = if (right + slip.width <= constraints.maxWidth + overEdge) right else (middle - beside - slip.width).coerceAtLeast(-overEdge)
    val y = top.coerceIn(0, (constraints.maxHeight - slip.height).coerceAtLeast(0))
    layout(constraints.maxWidth, constraints.maxHeight) { slip.place(x, y) }
}
