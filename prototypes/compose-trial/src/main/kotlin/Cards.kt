import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import kotlinx.coroutines.launch

class CoreMeaning(val keywords: String, val text: String)
class Card(val name: String, val upright: CoreMeaning, val reversed: CoreMeaning)

/** Reads the Electron version's Card files unchanged. Just enough parsing for three samples. */
fun loadCards(): List<Card> = listOf("eight-of-cups", "queen-of-wands", "the-star").map { id ->
    val source = Card::class.java.getResource("/cards/$id.md")!!.readText()
    fun keywords(orientation: String) =
        Regex("$orientation: \\[(.*)]").find(source)!!.groupValues[1].split(",").joinToString(" · ") { it.trim() }
    fun text(orientation: String) =
        source.substringAfter("## $orientation\n").substringBefore("##").trim().replace(Regex("\\s+"), " ")
    Card(
        name = Regex("name: (.*)").find(source)!!.groupValues[1],
        upright = CoreMeaning(keywords("upright"), text("Upright")),
        reversed = CoreMeaning(keywords("reversed"), text("Reversed")),
    )
}

/** The Cards on the sky, and the sheet of the open one lying over it. */
@Composable
fun Stage(cards: List<Card>, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf<Card?>(null) }
    val places = remember { mutableStateMapOf<Card, Rect>() }
    var stage by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier.onSizeChanged { stage = it }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalArrangement = Arrangement.spacedBy(44.dp)) {
            for (card in cards) {
                CardFace(card, open == card, Modifier.onGloballyPositioned { places[card] = it.boundsInParent() }) { open = card }
            }
        }
        val card = open
        val place = places[card]
        if (card != null && place != null) key(card) { CardSheet(card, place, stage.width) { open = null } }
    }
}

@Composable
private fun CardFace(card: Card, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val strength = if (selected) 1f else if (hovered || focused) 0.76f else 0f
    val glow by animateFloatAsState(strength, tween(if (reduceMotion) 0 else 250))
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier.size(168.dp, 290.dp)
            .dropShadow(shape, Shadows.card)
            .dropShadow(shape) {
                radius = Shadows.glowRadius.toPx()
                color = Colors.gold
                alpha = 0.42f * glow
            }
            .dropShadow(shape) {
                spread = 1.dp.toPx()
                color = Colors.gold
                alpha = 0.7f * glow
            }
            .background(Colors.card, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = 9.dp, top = 9.dp, end = 9.dp),
    ) {
        // Stands in for the artwork until its public-domain status is verified (issue #17).
        Box(Modifier.fillMaxWidth().weight(1f).background(Colors.cardPicture, RoundedCornerShape(5.dp)))
        BasicText(
            card.name.uppercase(),
            Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 6.dp),
            reading(13f).copy(letterSpacing = 0.06.em, textAlign = TextAlign.Center),
        )
    }
}

private val growing = CubicBezierEasing(0.16f, 0.9f, 0.25f, 1f)
private val shrinking = CubicBezierEasing(0.5f, 0f, 0.9f, 0.4f)

/** A Card's paper sheet, growing out of the Card and shrinking back into it. */
@Composable
private fun CardSheet(card: Card, over: Rect, stageWidth: Int, onClosed: () -> Unit) = with(LocalDensity.current) {
    val shown = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(280, easing = growing)) }
    fun close() {
        scope.launch {
            if (!reduceMotion) shown.animateTo(0f, tween(190, easing = shrinking))
            onClosed()
        }
    }

    val width = min(480.dp, stageWidth.toDp() - 16.dp)
    val left = (over.center.x - width.toPx() / 2).coerceAtMost(stageWidth - width.toPx() - 8.dp.toPx()).coerceAtLeast(8.dp.toPx())
    val top = over.top + 16.dp.toPx()

    Box(
        Modifier.offset { IntOffset(left.toInt(), top.toInt()) }
            .graphicsLayer {
                val scale = 0.03f + 0.97f * shown.value
                scaleX = scale
                scaleY = scale
                alpha = 0.2f + 0.8f * shown.value
                transformOrigin = TransformOrigin((over.center.x - left) / size.width, (over.center.y - top) / size.height)
            }
            .width(width)
            .dropShadow(paperShape, Shadows.paper[0])
            .dropShadow(paperShape, Shadows.paper[1])
            .background(Colors.paper, paperShape)
            .innerShadow(paperShape, Shadows.paperInside)
            .paperGrain()
            .semantics { paneTitle = card.name },
    ) {
        Column(Modifier.padding(start = 32.dp, top = 26.dp, end = 32.dp, bottom = 28.dp)) {
            BasicText(card.name, Modifier.padding(end = 24.dp).semantics { heading() }, reading(32f, 38.4f))
            Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(1.dp).background(Colors.paperRule))
            BasicText(
                "Core Meaning", Modifier.padding(top = 10.dp, bottom = 6.dp),
                reading(17f).copy(fontWeight = FontWeight.SemiBold).smallCaps(),
            )
            Meaning("Upright", card.upright)
            Meaning("Reversed", card.reversed)
        }
        CloseButton(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp), ::close)
    }
}

@Composable
private fun Meaning(orientation: String, meaning: CoreMeaning) {
    BasicText(orientation, style = reading(color = Colors.inkSecondary).smallCaps())
    BasicText(meaning.keywords, Modifier.padding(bottom = 6.dp), reading(color = Colors.inkKeywords).copy(fontStyle = FontStyle.Italic))
    BasicText(meaning.text, Modifier.padding(bottom = 14.dp), reading())
}

@Composable
private fun CloseButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(44.dp).pointerHoverIcon(PointerIcon.Hand)
            .clickable(null, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Close" },
        contentAlignment = Alignment.Center,
    ) {
        BasicText("×", style = reading(28f, 28f))
    }
}
