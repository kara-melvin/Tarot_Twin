package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.clearAndSetSemantics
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

/** How far the mouse may move during a click. Compose allows a mouse next to nothing, and would take most clicks for drags. */
private val unsteadiness = 4.dp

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
    val dragged by rememberUpdatedState(onDragging)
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
                awaitEachGesture {
                    val press = awaitFirstDown(requireUnconsumed = false)
                    val start = Offset(now.x.toFloat(), now.y.toFloat())
                    // How far the mouse has gone, also past the edge of the canvas, where the Position itself stops.
                    var gone = Offset.Zero
                    var isDrag = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.find { it.id == press.id }
                            if (change == null || !change.pressed) break
                            gone += change.positionChange()
                            if (!isDrag && gone.getDistance() >= unsteadiness.toPx()) {
                                isDrag = true
                                dragged(true)
                            }
                            if (isDrag) {
                                // So that letting go is not a click.
                                change.consume()
                                val place = start + gone / scale.unit.toPx()
                                moved(place.x.roundToInt(), place.y.roundToInt())
                            }
                        }
                    } finally {
                        if (isDrag) dragged(false)
                    }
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
