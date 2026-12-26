package tarottwin.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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

/**
 * The small ruled slip on which the person writes a Position's name and meaning. It lies over its
 * Position, as far as it can while staying on the canvas. Only the × closes it.
 */
@Composable
fun PositionSlip(position: Position, scale: CanvasScale, onNamed: (String) -> Unit, onMeaning: (String) -> Unit, onClosed: () -> Unit) {
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (position.name.isEmpty()) nameField.requestFocus() }

    val heading = with(LocalDensity.current) { Type.fieldName.lineHeight.toDp() }

    Box(
        Modifier
            .overPosition(position, scale)
            .width(310.dp)
            // Clicks on the paper stop here and do not reach the Positions underneath.
            .pointerInput(Unit) { }
            .semantics { isTraversalGroup = true },
    ) {
        RuledPaper {
            RuledField(
                "Name of Position ${position.number}",
                position.name,
                onNamed,
                Modifier.padding(bottom = 14.dp).focusRequester(nameField),
                singleLine = true,
            )
            // A long meaning scrolls, so that the slip still fits on the canvas. This is the height of its heading and seven lines.
            Box(Modifier.heightIn(max = heading + ruledLine * 7).verticalScroll(rememberScrollState())) {
                Column { RuledField("Meaning", position.meaning, onMeaning, lines = 4) }
            }
        }
        CloseButton(Modifier.align(Alignment.TopEnd).padding(4.dp), onClosed)
    }
}

/** Below the Position's number, which stays in sight, unless the canvas ends too soon. */
private fun Modifier.overPosition(position: Position, scale: CanvasScale) = layout { measurable, constraints ->
    val slip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val corner = scale.corner(position, this)
    val middle = corner.x + (scale.unit * Canvas.CARD_WIDTH).roundToPx() / 2
    val x = (middle - slip.width / 2).coerceIn(0, (constraints.maxWidth - slip.width).coerceAtLeast(0))
    val y = (corner.y + 44.dp.roundToPx()).coerceIn(0, (constraints.maxHeight - slip.height).coerceAtLeast(0))
    layout(constraints.maxWidth, constraints.maxHeight) { slip.place(x, y) }
}
