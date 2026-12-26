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

/** How much a Position is turned at a time, in degrees. */
private const val LITTLE_TURN = 15
private const val QUARTER_TURN = 90

/** What the person can change on a [PositionSlip]. */
class PositionChanges(
    val name: (String) -> Unit,
    val meaning: (String) -> Unit,
    val rotate: (degrees: Int) -> Unit,
    val renumber: (to: Int) -> Unit,
    val remove: () -> Unit,
)

/**
 * The small ruled slip on which the person writes a Position's name and meaning, and turns, renumbers or removes it.
 * It lies over one half of its Position, so that the other half shows how it is turned. Only the × closes it.
 */
@Composable
fun PositionSlip(position: Position, isLast: Boolean, scale: CanvasScale, changes: PositionChanges, onClosed: () -> Unit) {
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (position.name.isEmpty()) nameField.requestFocus() }

    val heading = with(LocalDensity.current) { Type.fieldName.lineHeight.toDp() }

    Box(
        Modifier
            .overHalfOf(position, scale)
            .width(360.dp)
            // Clicks on the paper stop here and do not reach the Positions underneath.
            .pointerInput(Unit) { }
            .semantics { isTraversalGroup = true },
    ) {
        RuledPaper {
            RuledField(
                "Name of Position ${position.number}",
                position.name,
                changes.name,
                Modifier.padding(bottom = 14.dp).focusRequester(nameField),
                singleLine = true,
            )
            // A long meaning scrolls, so that the slip still fits on the canvas. This is the height of its heading and seven lines.
            Box(Modifier.heightIn(max = heading + ruledLine * 7).verticalScroll(rememberScrollState())) {
                Column { RuledField("Meaning", position.meaning, changes.meaning, lines = 4) }
            }
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(6.dp)) {
                PaperButton("Turn left") { changes.rotate(-LITTLE_TURN) }
                PaperButton("Turn right") { changes.rotate(LITTLE_TURN) }
                PaperButton("Quarter turn") { changes.rotate(QUARTER_TURN) }
            }
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
                PaperButton("Lay earlier", enabled = position.number > 1) { changes.renumber(position.number - 1) }
                PaperButton("Lay later", enabled = !isLast) { changes.renumber(position.number + 1) }
                Spacer(Modifier.weight(1f))
                PaperButton("Remove") { changes.remove() }
            }
        }
        CloseButton(Modifier.align(Alignment.TopEnd).padding(4.dp), onClosed)
    }
}

/**
 * To the right of the Position's middle, or to the left if the canvas ends too soon. Its middle stays in sight, and with
 * it the number of an upright Position.
 */
private fun Modifier.overHalfOf(position: Position, scale: CanvasScale) = layout { measurable, constraints ->
    val slip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    // The same however the Position is rotated, so that the slip stays still under the mouse while its buttons turn it.
    val (middle, top) = scale.pixels(position.x, position.y - Canvas.CARD_HEIGHT / 2, this)
    val beside = 18.dp.roundToPx()
    val furthest = (constraints.maxWidth - slip.width).coerceAtLeast(0)
    val x = if (middle + beside <= furthest) middle + beside else middle - beside - slip.width
    val y = top.coerceIn(0, (constraints.maxHeight - slip.height).coerceAtLeast(0))
    layout(constraints.maxWidth, constraints.maxHeight) { slip.place(x.coerceIn(0, furthest), y) }
}
