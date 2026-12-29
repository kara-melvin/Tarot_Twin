package tarottwin.screens

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import tarottwin.core.CardSummary
import tarottwin.core.Core
import tarottwin.core.Orientation
import tarottwin.core.PlacedCard
import tarottwin.core.Position

private val margin = 20.dp

/** Four in a row, with [betweenCards] between them, almost fill the picker. At some display scalings each is rounded up to a whole pixel. */
private val thumbnailWidth = 72.dp
private val betweenCards = 9.dp
private val thumbnailShape = RoundedCornerShape(4.dp)

/** What the person can do in a [CardPicker]. */
class CardChoices(
    val onChosen: (cardId: String, Orientation) -> Unit,
    /** Changes the Orientation of the Card that is already in the Position. */
    val onOrientation: (Orientation) -> Unit,
    val onCleared: () -> Unit,
)

/**
 * The paper sheet on which the person finds the Card they pulled for a [position], and says which way up it was.
 * [placed] are the Cards in the Reading so far, by the numbers of their Positions. Like a [PositionSlip], it lies over
 * one half of its Position, and stays open until the × is clicked, a choice is made or another Position is opened.
 * The person can write a note on an empty Position here, which a button opens, so that it takes no room from the Cards until then.
 * With a Card in the Position, the note is on the Card's sheet.
 */
@Composable
fun CardPicker(
    core: Core, readingId: String, position: Position, placed: Map<Int, PlacedCard>, scale: CanvasScale, tallest: Dp, choices: CardChoices, onClosed: () -> Unit,
) {
    val here = placed[position.number]
    val elsewhere = (placed - position.number).values.map { it.cardId }
    var partOfName by remember { mutableStateOf("") }
    var nextOrientation by remember { mutableStateOf(Orientation.UPRIGHT) }
    val orientation = here?.orientation ?: nextOrientation
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { nameField.requestFocus() }
    val hadNote = remember { position.number in core.getReading(readingId).positionNotes }
    var noteOpen by remember { mutableStateOf(false) }
    val noteField = remember { FocusRequester() }

    // Always as high, so that it stays still while the person types.
    OverHalfOf(position, scale, Modifier.height(min(tallest, scale.height)).keptInSight(tallest).paper(), onClosed) {
        Column(Modifier.padding(top = 18.dp)) {
            Column(Modifier.padding(horizontal = margin)) {
                BasicText(
                    position.label, Modifier.padding(end = 28.dp, bottom = 10.dp).semantics { heading() }, Type.pickerTitle,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                RuledField("Find a Card by name", partOfName, { partOfName = it }, Modifier.focusRequester(nameField), singleLine = true)
                Row(Modifier.padding(top = 14.dp, bottom = 14.dp), Arrangement.spacedBy(6.dp)) {
                    for (choice in Orientation.entries) {
                        PaperButton(choice.title, chosen = choice == orientation) {
                            if (here == null) nextOrientation = choice else choices.onOrientation(choice)
                            // So that the person can go on typing.
                            nameField.requestFocus()
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (here != null) {
                        PaperButton("Clear Position") { choices.onCleared() }
                    } else if (!noteOpen) {
                        PaperButton(if (hadNote) "Open the note" else "Write a note") { noteOpen = true }
                    }
                }
                if (here == null && noteOpen) {
                    PositionNote(core, readingId, position.number, Modifier.padding(bottom = 14.dp), Modifier.focusRequester(noteField), mostLines = 4)
                    LaunchedEffect(Unit) { noteField.requestFocus() }
                }
                PaperRule()
            }
            FoundCards(core, partOfName, here?.cardId, elsewhere, Modifier.weight(1f)) { choices.onChosen(it, orientation) }
        }
    }
}

@Composable
private fun FoundCards(core: Core, partOfName: String, hereId: String?, elsewhere: List<String>, modifier: Modifier, onChosen: (cardId: String) -> Unit) {
    val found = remember(partOfName) { core.findCards(partOfName) }
    val scroll = rememberScrollState()

    Box(modifier) {
        Column(Modifier.fillMaxWidth().fillMaxHeight().verticalScroll(scroll).padding(start = margin, end = margin, bottom = 24.dp)) {
            if (found.isEmpty()) BasicText("No Card has this in its name.", Modifier.padding(top = 14.dp), Type.bodySecondary)
            for (part in found) {
                BasicText(part.name, Modifier.padding(top = 14.dp, bottom = 8.dp).semantics { heading() }, Type.lensPart)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(betweenCards), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (card in part.cards) {
                        key(card.id) { Thumbnail(core, card, chosen = card.id == hereId, isPlaced = card.id in elsewhere) { onChosen(card.id) } }
                    }
                }
            }
        }
        Box(Modifier.matchParentSize().padding(end = 6.dp, top = 6.dp, bottom = 6.dp), Alignment.CenterEnd) {
            VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.fillMaxHeight(), style = paperScrollbar)
        }
    }
}

/** A Card in the picker. One that [isPlaced] in another Position is grey and cannot be clicked. */
@Composable
private fun Thumbnail(core: Core, card: CardSummary, chosen: Boolean, isPlaced: Boolean, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val glow = glowStrength(open = chosen, pointedAt = !isPlaced && interactions.isPointedAt())

    Column(
        Modifier
            .width(thumbnailWidth)
            .button(if (isPlaced) "${card.name}. It is already placed." else card.name, interactions, onClick, enabled = !isPlaced)
            .semantics { selected = chosen },
    ) {
        Box(Modifier.goldGlow(thumbnailShape) { glow }.clip(thumbnailShape).background(Colors.cardPicture)) {
            Artwork(core, card.id, thumbnailWidth, if (isPlaced) Modifier.alpha(0.3f) else Modifier, gray = isPlaced)
        }
        BasicText(
            card.name,
            // A little wider than the picture, or "Hierophant" would be broken. The button already says its name.
            Modifier.requiredWidth(thumbnailWidth + betweenCards - 1.dp).padding(top = 4.dp).clearAndSetSemantics { },
            if (isPlaced) Type.thumbnailNamePlaced else Type.thumbnailName,
        )
    }
}
