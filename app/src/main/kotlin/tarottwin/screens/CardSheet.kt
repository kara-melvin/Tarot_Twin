package tarottwin.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tarottwin.core.Card
import tarottwin.core.Core
import tarottwin.core.Orientation
import tarottwin.core.Position

private val margin = 32.dp

private val growing = tween<Float>(280, easing = CubicBezierEasing(0.16f, 0.9f, 0.25f, 1f))
private val shrinking = tween<Float>(190, easing = CubicBezierEasing(0.5f, 0f, 0.9f, 0.4f))

/** What the sheet of a Card in a Reading says besides what it says of the Card. */
class CardInReading(val readingId: String, val position: Position, val orientation: Orientation, val onChange: () -> Unit)

/** What leads from a Card's sheet to the Cards before and after it, where there are any. */
class CardSteps(val onPrevious: (() -> Unit)?, val onNext: (() -> Unit)?)

/**
 * A Card's paper sheet. It lies [over] its Card, as far as it can in the space [within] which it must stay, and is
 * at most [tallest] high; longer Lenses scroll. If that space ends below, the sheet is always as high as it may be, so that it
 * stays still while Lenses are collapsed. It grows out of the Card and shrinks back [into] it, which is another place after the
 * person has stepped to another Card: the sheet does not move then, so that the buttons stay under the mouse. Nothing
 * on it closes it but the ×.
 */
@Composable
fun CardSheet(
    core: Core,
    card: Card,
    over: Rect,
    within: DpSize,
    tallest: Dp,
    modifier: Modifier = Modifier,
    inReading: CardInReading? = null,
    steps: CardSteps? = null,
    into: Rect = over,
    onCorrespondence: (id: String) -> Unit,
    onClosed: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val grow = motion(growing)
    val shrink = motion(shrinking)
    // Without motion it starts open, so that no small sheet flashes by.
    val still = LocalReduceMotion.current
    val opened = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { opened.animateTo(1f, grow) }

    val gap = 8.dp
    val width = 480.dp.coerceAtMost(within.width - gap * 2)
    val density = LocalDensity.current
    val left = with(density) { over.center.x.toDp() - width / 2 }.coerceAtMost(within.width - gap - width).coerceAtLeast(gap)
    val top = (with(density) { over.top.toDp() } + 16.dp).coerceAtMost(within.height - tallest).coerceAtLeast(0.dp)
    val shortest = if (within.height == Dp.Infinity) 0.dp else tallest

    Box(
        Modifier
            // Padding and not an offset, so that the sky can be scrolled to the end of the sheet.
            .absolutePadding(left = left, top = top)
            .then(modifier)
            .graphicsLayer {
                val scale = 0.03f + 0.97f * opened.value
                scaleX = scale
                scaleY = scale
                alpha = 0.2f + 0.8f * opened.value
                transformOrigin = TransformOrigin(
                    (into.center.x - left.toPx()) / size.width,
                    (into.center.y - top.toPx()) / size.height,
                )
            }
            .width(width)
            .heightIn(shortest, tallest)
            .paper()
            // Clicks on the paper stop here and do not reach the Cards underneath.
            .pointerInput(Unit) { }
            .semantics {
                contentDescription = card.name
                isTraversalGroup = true
            },
    ) {
        Column(Modifier.padding(top = 26.dp, bottom = 28.dp)) {
            SheetHeading(card, inReading, steps, Modifier.padding(start = margin, end = margin))
            PaperRule(Modifier.padding(start = margin, top = 14.dp, end = margin))
            // Everything under the heading is one part, so that a second tab, "Mine", can take its place in version 2.
            // The next Card is read from its beginning.
            key(card.id) {
                Lenses(core, card.lenses, margin, Modifier.weight(1f, fill = false), inReading?.orientation, onCorrespondence) {
                    inReading?.let { PositionNote(core, it.readingId, it.position.number, Modifier.padding(top = 14.dp, bottom = 8.dp)) }
                    Artwork(
                        core,
                        card.id,
                        width = 300.dp,
                        Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp, bottom = 8.dp).clip(RoundedCornerShape(8.dp)),
                        description = "The artwork of ${card.name}",
                    )
                }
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

/** Room for the × at the end of the sheet's first line. */
private val besideClose = 24.dp

/** The Card's name, under the Position it lies in if it is in a Reading. */
@Composable
private fun SheetHeading(card: Card, inReading: CardInReading?, steps: CardSteps?, modifier: Modifier) = Column(modifier) {
    if (inReading == null) {
        if (steps != null) Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(8.dp)) {
            StepButton("Previous", steps.onPrevious)
            StepButton("Next", steps.onNext)
        }
        BasicText(card.name, Modifier.padding(end = besideClose).semantics { heading() }, Type.sheetTitle)
        return@Column
    }
    val position = inReading.position
    Row(Modifier.padding(end = besideClose), Arrangement.spacedBy(8.dp)) {
        FewLines(position.label, Type.fieldName, Modifier.weight(1f))
        PaperButton("Change Card") { inReading.onChange() }
    }
    if (position.meaning.isNotBlank()) FewLines(position.meaning, Type.bodySecondary)
    BasicText(
        buildAnnotatedString {
            append(card.name)
            append(" ")
            withStyle(Type.sheetOrientation) { append(inReading.orientation.title.lowercase()) }
        },
        Modifier.padding(top = 2.dp).semantics { heading() },
        Type.sheetTitle,
    )
}

@Composable
private fun StepButton(face: String, onClick: (() -> Unit)?) = PaperButton(face, enabled = onClick != null, name = "$face Card") { onClick?.invoke() }

/** What the person wrote. If it is long it scrolls, so that it leaves room for the Lenses. The half of a line shows that there is more. */
@Composable
private fun FewLines(words: String, style: TextStyle, modifier: Modifier = Modifier) {
    val tallest = with(LocalDensity.current) { style.lineHeight.toDp() * 3.5f }
    Box(modifier.heightIn(max = tallest).verticalScroll(rememberScrollState())) { BasicText(words, style = style) }
}
