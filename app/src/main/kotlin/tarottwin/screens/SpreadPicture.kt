package tarottwin.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import tarottwin.core.Canvas
import tarottwin.core.Position

val spreadPictureHeight = 64.dp

/** A small drawing on paper of how the [positions] lie, as large as fits, wherever on the canvas they are. It is blank if there are none. */
@Composable
fun SpreadPicture(positions: List<Position>) = Spacer(Modifier.size(72.dp, spreadPictureHeight).drawBehind { if (positions.isNotEmpty()) drawLayout(positions) })

private fun DrawScope.drawLayout(positions: List<Position>) {
    val left = positions.minOf { it.middleX - it.reachAcross }
    val right = positions.maxOf { it.middleX + it.reachAcross }
    val top = positions.minOf { it.middleY - it.reachDown }
    val bottom = positions.maxOf { it.middleY + it.reachDown }
    // One Card alone is not drawn as high as the whole picture.
    val scale = minOf(size.width / (right - left), size.height / (bottom - top), size.height * 0.6f / Canvas.CARD_HEIGHT)
    val card = Size(Canvas.CARD_WIDTH * scale, Canvas.CARD_HEIGHT * scale)
    val corner = CornerRadius(1.5.dp.toPx())
    for (position in positions) {
        val middle = center + Offset(position.middleX - (left + right) / 2f, position.middleY - (top + bottom) / 2f) * scale
        rotate(position.rotation.toFloat(), middle) {
            val place = middle - Offset(card.width / 2, card.height / 2)
            // Filled, because a later Card lies over an earlier one.
            drawRoundRect(Colors.card, place, card, corner)
            drawRoundRect(Colors.inkSecondary, place, card, corner, Stroke(1.dp.toPx()))
        }
    }
}
