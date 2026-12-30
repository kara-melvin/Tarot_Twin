package tarottwin.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import tarottwin.core.CardSummary
import tarottwin.core.Core
import tarottwin.core.DeckPart

/** The Card whose sheet is open. The sheet lies [over] the Card that the person clicked, and stays there while they step to others. */
data class OpenCard(val id: String, val over: String = id)

private val betweenCards = 44.dp

/**
 * Cards in rows on the sky, under the name of the [parts] of the deck they are in. Small parts lie beside each other.
 * The sheet of the [open] one, at most [tallestSheet] high, lies over them, and leads to the Cards before and after it.
 * When it closes after such a step, the page scrolls to the Card that was read last.
 */
@Composable
fun Cards(
    core: Core, parts: List<DeckPart>, open: OpenCard?, tallestSheet: Dp, onOpen: (OpenCard?) -> Unit, onCorrespondence: (id: String) -> Unit,
) {
    val places = remember { CardPlaces() }
    var readLast by remember { mutableStateOf<String?>(null) }
    val readLastInSight = remember { BringIntoViewRequester() }
    LaunchedEffect(readLast) {
        if (readLast != null) readLastInSight.bringIntoView()
        readLast = null
    }

    BoxWithConstraints(Modifier.fillMaxWidth().onPlaced { places.around = it }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(betweenCards), verticalArrangement = Arrangement.spacedBy(betweenCards)) {
            for (part in parts) key(part.name) {
                Column {
                    BasicText(part.name, Modifier.padding(bottom = 14.dp).semantics { heading() }, Type.deckPartOnSky)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(betweenCards), verticalArrangement = Arrangement.spacedBy(betweenCards)) {
                        for (card in part.cards) key(card.id) {
                            CardOnSky(
                                core,
                                card,
                                open = card.id == open?.id,
                                Modifier
                                    .onGloballyPositioned { places.keep(card.id, it) }
                                    .then(if (card.id == readLast) Modifier.bringIntoViewRequester(readLastInSight) else Modifier),
                            ) { onOpen(OpenCard(card.id)) }
                        }
                    }
                }
            }
        }
        val over = places[open?.over]
        val into = places[open?.id]
        // They have no places yet if a sheet is open from the start.
        if (open != null && over != null && into != null) key(open.over) {
            val ids = parts.flatMap { part -> part.cards.map { it.id } }
            fun stepTo(index: Int) = ids.getOrNull(index)?.let { id -> { onOpen(OpenCard(id, open.over)) } }
            val index = ids.indexOf(open.id)
            CardSheet(
                core,
                remember(open.id) { core.getCard(open.id) },
                over,
                within = DpSize(maxWidth, Dp.Infinity),
                tallest = tallestSheet,
                // With some sky under it, or it would end exactly where the window does.
                Modifier.keptInSight(tallestSheet).padding(bottom = betweenCards),
                steps = CardSteps(onPrevious = stepTo(index - 1), onNext = stepTo(index + 1)),
                into = into,
                onCorrespondence = onCorrespondence,
            ) {
                if (open.id != open.over) readLast = open.id
                onOpen(null)
            }
        }
    }
}

/** Where each Card lies within what is [around] them all, which has its own place before they have theirs. */
private class CardPlaces {
    lateinit var around: LayoutCoordinates
    private val places = mutableStateMapOf<String, Rect>()

    fun keep(cardId: String, card: LayoutCoordinates) {
        places[cardId] = around.localBoundingBoxOf(card, clipBounds = false)
    }

    operator fun get(cardId: String?): Rect? = places[cardId]
}

private val cardShape = RoundedCornerShape(12.dp)
val pictureShape = RoundedCornerShape(5.dp)
private val cardEdge = 9.dp

/** As wide as the Core's thumbnails. Any wider, and every Card would load its large picture. */
private val pictureWidth = 150.dp

@Composable
private fun CardOnSky(core: Core, card: CardSummary, open: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()
    val glow by animateFloatAsState(glowStrength(open, hovered || focused), motion(tween(250)))

    Column(
        modifier
            // High enough that the artwork, whose height differs a little from Card to Card, loses next to nothing.
            .size(pictureWidth + cardEdge * 2, 304.dp)
            .cardFace { glow }
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = card.name
                selected = open
            }
            .padding(start = cardEdge, top = cardEdge, end = cardEdge),
    ) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(pictureShape).background(Colors.cardPicture)) {
            Artwork(core, card.id, width = pictureWidth, Modifier.fillMaxHeight())
        }
        BasicText(
            card.name.uppercase(),
            // The Card already says its name; in capitals, a screen reader may spell it out.
            Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 6.dp).clearAndSetSemantics { },
            Type.cardName,
        )
    }
}

/** A Card lying on the sky, without its picture: its shadow, its gold light and its pale edge. */
fun Modifier.cardFace(glow: () -> Float) = dropShadow(cardShape, Shadows.card).goldGlow(cardShape, glow).background(Colors.card, cardShape)

/** How strong the gold light on a Card is. */
fun glowStrength(open: Boolean, pointedAt: Boolean) = if (open) 1f else if (pointedAt) 0.76f else 0f

/** The gold light around a Card of this [shape], from none at 0 to full at 1. */
fun Modifier.goldGlow(shape: Shape, strength: () -> Float) = glow(shape, Shadows.glow, strength).glow(shape, Shadows.glowEdge, strength)

private fun Modifier.glow(shape: Shape, shadow: Shadow, strength: () -> Float) = dropShadow(shape) {
    color = shadow.color
    radius = shadow.radius.toPx()
    spread = shadow.spread.toPx()
    alpha = shadow.alpha * strength()
}
