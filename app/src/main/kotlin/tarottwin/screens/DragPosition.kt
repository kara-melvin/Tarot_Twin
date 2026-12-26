package tarottwin.screens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import tarottwin.core.Position
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** How far the mouse may move during a click. Compose allows a mouse next to nothing, and would take most clicks for drags. */
private val unsteadiness = 4.dp

/**
 * Lets the person drag a [position], which lies rotated on a canvas of this [scale]. It asks to be [onMoved] to where
 * the mouse takes it, snapping into line with the others unless Ctrl is held down.
 */
@Composable
fun Modifier.dragPosition(
    position: Position,
    scale: CanvasScale,
    onDragging: (Boolean) -> Unit,
    onMoved: (x: Int, y: Int, snap: Boolean) -> Unit,
): Modifier {
    val now by rememberUpdatedState(position)
    val moved by rememberUpdatedState(onMoved)
    val dragged by rememberUpdatedState(onDragging)
    return pointerInput(scale.unit) {
        awaitEachGesture {
            val press = awaitFirstDown(requireUnconsumed = false)
            val start = Offset(now.middleX.toFloat(), now.middleY.toFloat())
            // How far the mouse has gone, also past the edge of the canvas, where the Position itself stops.
            var gone = Offset.Zero
            var isDrag = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.find { it.id == press.id }
                    if (change == null || !change.pressed) break
                    // Compose measures along the sides of the rotated Position.
                    gone += change.positionChange().rotatedBy(now.rotation)
                    if (!isDrag && gone.getDistance() >= unsteadiness.toPx()) {
                        isDrag = true
                        dragged(true)
                    }
                    if (isDrag) {
                        // So that letting go is not a click.
                        change.consume()
                        val place = start + gone / scale.unit.toPx()
                        moved(place.x.roundToInt(), place.y.roundToInt(), !event.keyboardModifiers.isCtrlPressed)
                    }
                }
            } finally {
                if (isDrag) dragged(false)
            }
        }
    }
}

private fun Offset.rotatedBy(degrees: Int): Offset {
    val angle = Math.toRadians(degrees.toDouble()).toFloat()
    return Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
}
