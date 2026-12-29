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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import tarottwin.core.CardSummary
import tarottwin.core.Core

/** Every Card in rows on the sky, with the open one's sheet, at most [tallestSheet] high, lying over it. */
@Composable
fun Cards(core: Core, tallestSheet: Dp, modifier: Modifier = Modifier) {
    val cards = remember { core.listCards() }
    var openId by remember { mutableStateOf<String?>(null) }
    val places = remember { mutableStateMapOf<String, Rect>() }

    BoxWithConstraints(modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(44.dp), verticalArrangement = Arrangement.spacedBy(44.dp)) {
            for (card in cards) {
                CardOnSky(
                    core,
                    card,
                    open = card.id == openId,
                    Modifier.onGloballyPositioned { places[card.id] = it.boundsInParent() },
                ) { openId = card.id }
            }
        }
        openId?.let { id ->
            key(id) {
                CardSheet(core, remember { core.getCard(id) }, over = places.getValue(id), within = DpSize(maxWidth, Dp.Infinity), tallest = tallestSheet) { openId = null }
            }
        }
    }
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
