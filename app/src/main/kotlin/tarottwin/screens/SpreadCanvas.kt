package tarottwin.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import tarottwin.core.Canvas
import tarottwin.core.Core
import tarottwin.core.Orientation
import tarottwin.core.PlacedCard
import tarottwin.core.Position

/** Any narrower, and the names of the Positions could not be read. */
val narrowestCanvas = 700.dp

/** How large the canvas is drawn: [unit] is the size of one of its units. */
class CanvasScale private constructor(val unit: Dp) {
    val width get() = unit * Canvas.WIDTH
    val height get() = unit * Canvas.HEIGHT

    /** Where a place on the canvas is drawn, from the canvas's upper left corner. */
    fun pixels(x: Int, y: Int, density: Density) = with(density) { IntOffset((unit * x).roundToPx(), (unit * y).roundToPx()) }

    /** The upper left corner of the upright box around a Position. */
    fun corner(position: Position, density: Density) = pixels(position.middleX - position.reachAcross, position.middleY - position.reachDown, density)

    /** How large the upright box around a Position is. */
    fun size(position: Position) = DpSize(unit * position.reachAcross * 2, unit * position.reachDown * 2)

    /** The upright box around a Position, from the canvas's upper left corner. */
    fun bounds(position: Position, density: Density): Rect = with(density) { Rect(corner(position, this).toOffset(), size(position).toSize()) }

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
 * The Positions of a Spread or a Reading, lying on the sky where they are on the canvas. A later one lies over an earlier
 * one, as the Cards do on a table. [cards] are the Cards in them, by the numbers of their Positions. [slip] is what lies
 * over them all. They can be clicked only if [onOpen] is given, and dragged only if [onMoved] is.
 */
@Composable
fun SpreadCanvas(
    core: Core,
    positions: List<Position>,
    scale: CanvasScale,
    modifier: Modifier = Modifier,
    cards: Map<Int, PlacedCard> = emptyMap(),
    openNumber: Int? = null,
    onOpen: ((number: Int) -> Unit)? = null,
    onMoved: ((number: Int, x: Int, y: Int, snap: Boolean) -> Unit)? = null,
    slip: @Composable () -> Unit = {},
) {
    var dragging by remember { mutableStateOf(false) }
    Box(
        modifier.size(scale.width, scale.height)
            // Where the canvas ends, only while that matters.
            .drawBehind { if (dragging) dashedOutline(Colors.onSkyRule, 0f) },
    ) {
        for (position in positions) {
            key(position.number) {
                val drag = if (onMoved == null) Modifier else Modifier.dragPosition(
                    position, scale, onDragging = { dragging = it }, onMoved = { x, y, snap -> onMoved(position.number, x, y, snap) },
                )
                PositionOnSky(
                    core, position, cards[position.number], scale, open = position.number == openNumber,
                    onClick = onOpen?.let { { it(position.number) } }, drag,
                )
            }
        }
        slip()
    }
}

/** What a Position is called on the screen. */
val Position.label get() = "Position $number" + if (name.isBlank()) "" else ", $name"

private val positionCorner = 12.dp

@Composable
private fun PositionOnSky(core: Core, position: Position, placed: PlacedCard?, scale: CanvasScale, open: Boolean, onClick: (() -> Unit)?, drag: Modifier) {
    val interactions = remember { MutableInteractionSource() }
    val label = position.label + if (placed == null) "" else ". ${core.getCard(placed.cardId).name}, ${placed.orientation.title.lowercase()}"
    val click = if (onClick == null) Modifier.semantics { contentDescription = label } else Modifier.button(label, interactions, onClick).semantics { selected = open }
    val pointedAt = interactions.isPointedAt()

    Box(
        Modifier
            .offset { scale.corner(position, this) }
            // A screen reader is told of the upright box around the Position. Of a rotated one, Compose would tell it the wrong place.
            .semantics(mergeDescendants = true) { }
            .size(scale.size(position))
            .requiredSize(scale.unit * Canvas.CARD_WIDTH, scale.unit * Canvas.CARD_HEIGHT)
            .rotate(position.rotation.toFloat())
            .then(click)
            .then(drag),
    ) {
        if (placed == null) {
            EmptyPosition(position, highlighted = open || pointedAt)
        } else {
            key(placed.cardId) { CardInPosition(core, placed, scale, glowStrength(open, pointedAt)) }
        }
    }
}

@Composable
private fun EmptyPosition(position: Position, highlighted: Boolean) {
    val outline = if (highlighted) Colors.onSky else Colors.onSkySecondary
    Column(
        Modifier
            .fillMaxSize()
            .background(Colors.emptyPosition, RoundedCornerShape(positionCorner))
            .drawBehind { dashedOutline(outline, positionCorner.toPx()) }
            // Its number and name are never upside down, and those of a crossing Position begin at the left.
            .rotate(if (position.rotation in 90..269) 180f else 0f)
            .padding(horizontal = 3.dp, vertical = 10.dp)
            // The Position already says its number and name.
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText("${position.number}", style = Type.positionNumber)
        BasicText(position.name, style = Type.positionName, overflow = TextOverflow.Ellipsis)
    }
}

/** A Card's edge around its picture, in units of the canvas. */
private const val CARD_EDGE = 6

/** A Card lying in its Position, as large as the Position, with a gold light of this [strength]. It fades in when it is placed. */
@Composable
private fun CardInPosition(core: Core, placed: PlacedCard, scale: CanvasScale, strength: Float) {
    val fade = motion(tween<Float>(250))
    // Without motion it starts whole, so that no faint Card flashes by.
    val still = LocalReduceMotion.current
    val visible = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { visible.animateTo(1f, fade) }
    val glow by animateFloatAsState(strength, motion(tween(250)))

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = visible.value
                // Any other way cuts off the shadow while the Card fades in.
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .cardFace { glow }
            .padding(scale.unit * CARD_EDGE)
            .rotate(if (placed.orientation == Orientation.REVERSED) 180f else 0f)
            .clip(pictureShape),
    ) {
        // As wide as the picture is at the height of the Card. The little that is too much is cut off at its sides.
        Artwork(core, placed.cardId, width = scale.unit * Canvas.CARD_WIDTH, Modifier.fillMaxSize())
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
