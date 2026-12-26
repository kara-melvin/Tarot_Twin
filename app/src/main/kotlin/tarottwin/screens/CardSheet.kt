package tarottwin.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tarottwin.core.Card
import tarottwin.core.Core

private val margin = 32.dp

private val growing = tween<Float>(280, easing = CubicBezierEasing(0.16f, 0.9f, 0.25f, 1f))
private val shrinking = tween<Float>(190, easing = CubicBezierEasing(0.5f, 0f, 0.9f, 0.4f))

/**
 * A Card's paper sheet. It lies [over] its Card, as far as it can within the width [within]
 * which it must stay, and is at most [tallest] high; longer Lenses scroll. It grows out of the
 * Card and shrinks back into it. Only the × closes it.
 */
@Composable
fun CardSheet(core: Core, card: Card, over: Rect, within: Dp, tallest: Dp, onClosed: () -> Unit) {
    val scope = rememberCoroutineScope()
    val grow = motion(growing)
    val shrink = motion(shrinking)
    // Without motion it starts open, so that no small sheet flashes by.
    val still = LocalReduceMotion.current
    val opened = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { opened.animateTo(1f, grow) }

    val gap = 8.dp
    val width = 480.dp.coerceAtMost(within - gap * 2)
    val density = LocalDensity.current
    val left = with(density) { over.center.x.toDp() - width / 2 }.coerceAtMost(within - gap - width).coerceAtLeast(gap)
    val top = with(density) { over.top.toDp() } + 16.dp

    Box(
        Modifier
            // Padding and not an offset, so that the sky can be scrolled to the end of the sheet.
            .absolutePadding(left = left, top = top)
            .graphicsLayer {
                val scale = 0.03f + 0.97f * opened.value
                scaleX = scale
                scaleY = scale
                alpha = 0.2f + 0.8f * opened.value
                transformOrigin = TransformOrigin(
                    (over.center.x - left.toPx()) / size.width,
                    (over.center.y - top.toPx()) / size.height,
                )
            }
            .width(width)
            .heightIn(max = tallest)
            .paper()
            // Clicks on the paper stop here and do not reach the Cards underneath.
            .pointerInput(Unit) { }
            .semantics {
                contentDescription = card.name
                isTraversalGroup = true
            },
    ) {
        Column(Modifier.padding(top = 26.dp, bottom = 28.dp)) {
            BasicText(card.name, Modifier.padding(start = margin, end = margin + 24.dp).semantics { heading() }, Type.sheetTitle)
            PaperRule(Modifier.padding(start = margin, top = 14.dp, end = margin))
            Lenses(core, card.lenses, margin, Modifier.weight(1f, fill = false)) {
                Artwork(
                    core,
                    card.id,
                    width = 300.dp,
                    Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp, bottom = 8.dp).clip(RoundedCornerShape(8.dp)),
                    description = "The artwork of ${card.name}",
                )
            }
        }
        CloseButton(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
            scope.launch {
                opened.animateTo(0f, shrink)
                onClosed()
            }
        }
    }
}

@Composable
private fun CloseButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(44.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Close" },
        contentAlignment = Alignment.Center,
    ) {
        BasicText("×", style = Type.close)
    }
}
