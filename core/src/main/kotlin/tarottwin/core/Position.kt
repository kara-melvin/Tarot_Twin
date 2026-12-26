package tarottwin.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * What a Spread is laid out on. Its measures are in units of its own, which a screen may draw at any size:
 * a Card, and so a [Position] that is not rotated, is [CARD_WIDTH] by [CARD_HEIGHT].
 */
object Canvas {
    const val WIDTH = 1400
    const val HEIGHT = 1300
    const val CARD_WIDTH = 168
    const val CARD_HEIGHT = 304
}

/** How near a place must be to a line for snapping to pull it there. Small, so that it helps without getting in the way. */
private const val SNAPPING = 10

/** The nearest of the [lines] if [place] is almost on it, or else [place] itself. */
internal fun snapped(place: Int, lines: List<Int>): Int = lines.minByOrNull { abs(it - place) }?.takeIf { abs(it - place) <= SNAPPING } ?: place

/**
 * One slot in a [Spread]. The person lays the Cards in the order of the [number]s, so a later one lies over an earlier one.
 * Its middle is at [x], [y] on the [Canvas], and it is rotated about that by [rotation] degrees clockwise, from 0 to 359.
 */
data class Position(val number: Int, val name: String, val meaning: String, val x: Int, val y: Int, val rotation: Int = 0) {
    /** How far it reaches to the left and right of its middle, as it is rotated. */
    val reachAcross get() = reach(Canvas.CARD_WIDTH, Canvas.CARD_HEIGHT)

    /** How far it reaches above and below its middle, as it is rotated. */
    val reachDown get() = reach(Canvas.CARD_HEIGHT, Canvas.CARD_WIDTH)

    private fun reach(along: Int, across: Int): Int {
        val angle = Math.toRadians(rotation.toDouble())
        return ((along * abs(cos(angle)) + across * abs(sin(angle))) / 2).roundToInt()
    }

    /** Moved to [x], [y], or as near to it as all of the Position still lies on the canvas. */
    internal fun movedTo(x: Int, y: Int) = copy(
        x = x.coerceIn(reachAcross, Canvas.WIDTH - reachAcross),
        y = y.coerceIn(reachDown, Canvas.HEIGHT - reachDown),
    )

    /** Rotated to [degrees], which may be any number, and moved if it would otherwise reach over the edge of the canvas. */
    internal fun rotatedTo(degrees: Int) = copy(rotation = degrees.mod(360)).run { movedTo(x, y) }

    private fun covers(other: Position) =
        abs(x - other.x) < reachAcross + other.reachAcross && abs(y - other.y) < reachDown + other.reachDown

    internal companion object {
        /** The space between new Positions, and between them and the edge of the canvas. */
        private const val GAP = 44

        /** How far a new Position is shifted when it would otherwise hide another completely. */
        private const val SHIFT = 22

        /** The Position after [others], without a name yet, where it covers as few of them as possible and hides none completely. */
        fun after(others: List<Position>): Position {
            val rows = GAP + Canvas.CARD_HEIGHT / 2..Canvas.HEIGHT - Canvas.CARD_HEIGHT / 2 step Canvas.CARD_HEIGHT + GAP
            val columns = GAP + Canvas.CARD_WIDTH / 2..Canvas.WIDTH - Canvas.CARD_WIDTH / 2 step Canvas.CARD_WIDTH + GAP
            val candidates = (0..5).flatMap { shifts ->
                rows.flatMap { y -> columns.map { x -> Position(others.size + 1, name = "", meaning = "", x + shifts * SHIFT, y + shifts * SHIFT) } }
            }
            val hidingNone = candidates.filter { new -> others.none { it.x == new.x && it.y == new.y } }
            return hidingNone.ifEmpty { candidates }.minBy { new -> others.count(new::covers) }
        }
    }
}
