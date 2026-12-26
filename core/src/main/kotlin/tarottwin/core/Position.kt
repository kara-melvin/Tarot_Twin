package tarottwin.core

import kotlin.math.abs

/**
 * What a Spread is laid out on. Its measures are in units of its own, which a screen may draw at any size:
 * a Card, and so a [Position], is [CARD_WIDTH] by [CARD_HEIGHT].
 */
object Canvas {
    const val WIDTH = 1400
    const val HEIGHT = 1300
    const val CARD_WIDTH = 168
    const val CARD_HEIGHT = 304
}

/** One slot in a [Spread]. The person lays the Cards in the order of the [number]s. Its middle is at [x], [y] on the [Canvas]. */
data class Position(val number: Int, val name: String, val meaning: String, val x: Int, val y: Int) {
    /** Moved to [x], [y], or as near to it as all of the Position still lies on the canvas. */
    internal fun movedTo(x: Int, y: Int) = copy(
        x = x.coerceIn(Canvas.CARD_WIDTH / 2, Canvas.WIDTH - Canvas.CARD_WIDTH / 2),
        y = y.coerceIn(Canvas.CARD_HEIGHT / 2, Canvas.HEIGHT - Canvas.CARD_HEIGHT / 2),
    )

    private fun covers(other: Position) = abs(x - other.x) < Canvas.CARD_WIDTH && abs(y - other.y) < Canvas.CARD_HEIGHT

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
