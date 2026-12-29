package tarottwin.screens

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import tarottwin.core.Core
import tarottwin.core.PlacedCard
import tarottwin.core.Position

private val underTitle = 8.dp
private val underHeading = 28.dp

private val narrowestNotes = 280.dp

/**
 * One Reading: its Notes, and beside them what lies on the sky. Only the sky scrolls, so the Notes stay where they are and
 * nothing can cover them. In a narrow window they are narrower, and in a very narrow one the sky scrolls sideways too.
 */
@Composable
fun OpenReading(core: Core, id: String, visibleHeight: Dp, margins: PaddingValues, modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    val start = margins.calculateStartPadding(LocalLayoutDirection.current)
    val end = margins.calculateEndPadding(LocalLayoutDirection.current)
    val top = margins.calculateTopPadding()
    val margin = start + besideCanvas + end
    val notesWidth = (maxWidth - margin - narrowestCanvas).coerceIn(narrowestNotes, paperBesideCanvas)
    val skyWidth = (maxWidth - margin - notesWidth).coerceAtLeast(narrowestCanvas)

    Row {
        Notes(core, id, Modifier.padding(start = start, top = top).size(notesWidth, visibleHeight))
        Box(Modifier.weight(1f).fillMaxHeight()) {
            val sideways = rememberScrollState()
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(sideways)) {
                // The margins are inside what scrolls. Outside it, they would cut off the card picker and the light around the Cards.
                ReadingOnSky(
                    core, id, skyWidth, visibleHeight,
                    Modifier.padding(start = besideCanvas, top = top, end = end, bottom = margins.calculateBottomPadding()),
                )
            }
            HorizontalScrollbar(
                rememberScrollbarAdapter(sideways), Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth(), style = skyScrollbar,
            )
        }
    }
}

/**
 * The day of a Reading, its Spread's name and the Reading Question, and under them its layout, which is made to fit in [visibleHeight] if it can.
 * A Reading Question of more than one line moves the layout down and does not make it smaller, so that the Cards keep their size while it is written.
 * Clicking an empty Position opens the card picker over it, and clicking a Card opens its sheet, which has a way to the picker.
 * The sheet stays within the [width] of all this; the picker may reach a little beside it. Every change goes straight to the Core, which saves it.
 */
@Composable
private fun ReadingOnSky(core: Core, id: String, width: Dp, visibleHeight: Dp, modifier: Modifier) {
    var reading by remember { mutableStateOf(core.getReading(id)) }
    var openNumber by remember { mutableStateOf<Int?>(null) }
    // Whether the Card in the open Position is being changed in the card picker, and not read.
    var changing by remember { mutableStateOf(false) }
    val headingLines = with(LocalDensity.current) { Type.dayOnSky.lineHeight.toDp() + Type.titleOnSky.lineHeight.toDp() + Type.questionOnSky.lineHeight.toDp() }
    val headingHeight = headingLines + underTitle + underHeading

    val scale = CanvasScale.toFit(width, visibleHeight - headingHeight)
    val openPosition = reading.positions.find { it.number == openNumber }
    val toRead = if (changing) null else reading.cards[openNumber]

    Column(modifier.width(width)) {
        BasicText(reading.day, style = Type.dayOnSky)
        BasicText(
            reading.spreadTitle, Modifier.padding(bottom = underTitle).semantics { heading() }, Type.titleOnSky,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        ReadingQuestion(reading.question, Modifier.padding(bottom = underHeading)) { reading = core.writeQuestion(id, it) }
        Box(Modifier.fillMaxWidth()) {
            SpreadCanvas(
                core,
                reading.positions,
                scale,
                Modifier.align(Alignment.TopCenter),
                reading.cards,
                openNumber,
                onOpen = {
                    openNumber = it
                    changing = false
                },
            ) {
                if (openPosition != null && toRead == null) {
                    val choices = CardChoices(
                        onChosen = { cardId, orientation ->
                            reading = core.placeCard(id, openPosition.number, cardId, orientation)
                            openNumber = null
                        },
                        onOrientation = { reading = core.placeCard(id, openPosition.number, reading.cards.getValue(openPosition.number).cardId, it) },
                        onCleared = {
                            reading = core.clearPosition(id, openPosition.number)
                            openNumber = null
                        },
                    )
                    key(openPosition.number) {
                        CardPicker(core, id, openPosition, reading.cards, scale, tallest = visibleHeight, choices, onClosed = { openNumber = null })
                    }
                }
            }
            if (openPosition != null && toRead != null) {
                key(openPosition.number) {
                    PlacedCardSheet(core, id, openPosition, toRead, scale, width, visibleHeight, onChange = { changing = true }, onClosed = { openNumber = null })
                }
            }
        }
    }
}

/** What the person asks the cards, written on the sky itself. While it is empty, it says what it is for. It grows with what is written. */
@Composable
private fun ReadingQuestion(question: String, modifier: Modifier, onWritten: (String) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val rule = if (interactions.isPointedAt()) Colors.onSkyRule else Color.Transparent
    BasicTextField(
        value = question,
        onValueChange = onWritten,
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactions)
            .semantics { contentDescription = "Reading Question" }
            .drawBehind { drawRect(rule, Offset(0f, size.height), Size(size.width, 1.dp.toPx())) },
        textStyle = Type.questionOnSky,
        interactionSource = interactions,
        cursorBrush = SolidColor(Colors.onSky),
    ) { field ->
        // The field says its name itself.
        Box {
            if (question.isEmpty()) BasicText("What are you asking the cards?", Modifier.clearAndSetSemantics { }, Type.questionHint)
            field()
        }
    }
}

/**
 * The sheet of a Card in its Position. It may lie on the sky beside the canvas, which is in the middle of this [width],
 * and so hides fewer of the other Cards, but it never leaves the width or reaches below the canvas.
 */
@Composable
private fun PlacedCardSheet(
    core: Core, readingId: String, position: Position, placed: PlacedCard, scale: CanvasScale, width: Dp, visibleHeight: Dp,
    onChange: () -> Unit, onClosed: () -> Unit,
) {
    val density = LocalDensity.current
    val left = with(density) { ((width - scale.width) / 2).toPx() }
    CardSheet(
        core,
        remember { core.getCard(placed.cardId) },
        over = scale.bounds(position, density).translate(left, 0f),
        within = DpSize(width, scale.height),
        tallest = min(visibleHeight, scale.height),
        Modifier.keptInSight(visibleHeight),
        CardInReading(readingId, position, placed.orientation, onChange),
        onClosed,
    )
}
