package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import tarottwin.core.Canvas
import tarottwin.core.Position
import kotlin.math.roundToInt

/** Any narrower, and the names of the Positions could not be read. */
val narrowestCanvas = 700.dp

/** How large the canvas is drawn: [unit] is the size of one of its units. */
class CanvasScale private constructor(val unit: Dp) {
    val width get() = unit * Canvas.WIDTH
    val height get() = unit * Canvas.HEIGHT

    /** The upper left corner of a Position. */
    fun corner(position: Position, density: Density) = with(density) {
        IntOffset(
            (unit * (position.x - Canvas.CARD_WIDTH / 2)).roundToPx(),
            (unit * (position.y - Canvas.CARD_HEIGHT / 2)).roundToPx(),
        )
    }

    companion object {
        /**
         * As large as fits, and never larger than life. In a window too low for it, the canvas is taller
         * than [height], and the page scrolls.
         */
        fun toFit(width: Dp, height: Dp): CanvasScale {
            val fitting = min(width / Canvas.WIDTH, (height / Canvas.HEIGHT).coerceAtLeast(narrowestCanvas / Canvas.WIDTH))
            return CanvasScale(min(fitting, 1.dp))
        }
    }
}

/**
 * The Positions of a Spread, lying on the sky where the person dragged them. A later one lies over an
 * earlier one, as the Cards do on a table. [slip] is what lies over them all.
 */
@Composable
fun SpreadCanvas(
    positions: List<Position>,
    scale: CanvasScale,
    openNumber: Int?,
    onOpen: (number: Int) -> Unit,
    onMoved: (number: Int, x: Int, y: Int) -> Unit,
    slip: @Composable () -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    Box(
        Modifier.size(scale.width, scale.height)
            // Where the canvas ends, only while that matters.
            .drawBehind { if (dragging) dashedOutline(Colors.onSkyRule, 0f) },
    ) {
        for (position in positions) {
            key(position.number) {
                PositionOnSky(
                    position,
                    scale,
                    open = position.number == openNumber,
                    onDragging = { dragging = it },
                    onMoved = { x, y -> onMoved(position.number, x, y) },
                    onClick = { onOpen(position.number) },
                )
            }
        }
        slip()
    }
}

private val positionCorner = 12.dp

@Composable
private fun PositionOnSky(
    position: Position,
    scale: CanvasScale,
    open: Boolean,
    onDragging: (Boolean) -> Unit,
    onMoved: (x: Int, y: Int) -> Unit,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val outline = if (open || interactions.isPointedAt()) Colors.onSky else Colors.onSkySecondary
    val now by rememberUpdatedState(position)
    val moved by rememberUpdatedState(onMoved)
    val label = "Position ${position.number}" + if (position.name.isBlank()) "" else ", ${position.name}"

    Column(
        Modifier
            .offset { scale.corner(position, this) }
            .size(scale.unit * Canvas.CARD_WIDTH, scale.unit * Canvas.CARD_HEIGHT)
            .background(Colors.emptyPosition, RoundedCornerShape(positionCorner))
            .drawBehind { dashedOutline(outline, positionCorner.toPx()) }
            .button(label, interactions, onClick)
            .semantics { selected = open }
            .pointerInput(scale.unit) {
                // Where the mouse has taken the Position, also past the edge of the canvas, where the Position itself stops.
                var place = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        place = Offset(now.x.toFloat(), now.y.toFloat())
                        onDragging(true)
                    },
                    onDragEnd = { onDragging(false) },
                    onDragCancel = { onDragging(false) },
                ) { change, distance ->
                    change.consume()
                    place += distance / scale.unit.toPx()
                    moved(place.x.roundToInt(), place.y.roundToInt())
                }
            }
            .padding(horizontal = 3.dp, vertical = 10.dp)
            // The Position already says its number and name.
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText("${position.number}", style = Type.positionNumber)
        BasicText(position.name, style = Type.positionName, overflow = TextOverflow.Ellipsis)
    }
}

private fun DrawScope.dashedOutline(color: Color, corner: Float) {
    val thickness = 1.5.dp.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(thickness / 2, thickness / 2),
        size = Size(size.width - thickness, size.height - thickness),
        cornerRadius = CornerRadius(corner),
        style = Stroke(thickness, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
    )
}

/**
 * The small ruled slip on which the person writes a Position's name and meaning. It lies over its
 * Position, as far as it can while staying on the canvas. Only the × closes it.
 */
@Composable
fun PositionSlip(position: Position, scale: CanvasScale, onNamed: (String) -> Unit, onExplained: (String) -> Unit, onClosed: () -> Unit) {
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (position.name.isEmpty()) nameField.requestFocus() }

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
            Box(Modifier.heightIn(max = 29.dp + ruledLine * 7).verticalScroll(rememberScrollState())) {
                Column { RuledField("Meaning", position.meaning, onExplained, lines = 4) }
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
