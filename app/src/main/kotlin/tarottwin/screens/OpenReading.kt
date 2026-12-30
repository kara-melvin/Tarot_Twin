package tarottwin.screens

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import tarottwin.core.Core
import tarottwin.core.PlacedCard
import tarottwin.core.Position
import tarottwin.core.Reading
import tarottwin.core.inWords
import java.time.LocalDate

private val underTitle = 2.dp
private val underHeading = 28.dp

private val narrowestNotes = 280.dp

/**
 * One Reading: its Notes, and beside them what lies on the sky. Only the sky scrolls, so the Notes stay where they are and
 * nothing can cover them. In a narrow window they are narrower, and in a very narrow one the sky scrolls sideways too.
 * The Card in the [opened] Position, if there is one, is open from the start.
 */
@Composable
fun OpenReading(
    core: Core, id: String, opened: Int?, visibleHeight: Dp, margins: PaddingValues, modifier: Modifier = Modifier,
    onCorrespondence: (id: String, leaving: Int?) -> Unit,
) = BoxWithConstraints(modifier) {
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
                    core, id, opened, skyWidth, visibleHeight,
                    Modifier.padding(start = besideCanvas, top = top, end = end, bottom = margins.calculateBottomPadding()),
                    onCorrespondence,
                )
            }
            HorizontalScrollbar(
                rememberScrollbarAdapter(sideways), Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth(), style = skyScrollbar,
            )
        }
    }
}

/**
 * The date of a Reading, its name and the Reading Question, and under them its layout, which is made to fit in [visibleHeight] if it can.
 * A Reading Question of more than one line moves the layout down and does not make it smaller, so that the Cards keep their size while it is written.
 * Clicking an empty Position opens the card picker over it, and clicking a Card opens its sheet, which has a way to the picker.
 * The sheet stays within the [width] of all this; the picker may reach a little beside it. Every change goes straight to the Core, which saves it.
 */
@Composable
private fun ReadingOnSky(
    core: Core, id: String, opened: Int?, width: Dp, visibleHeight: Dp, modifier: Modifier, onCorrespondence: (id: String, leaving: Int?) -> Unit,
) {
    var reading by remember { mutableStateOf(core.getReading(id)) }
    var openNumber by remember { mutableStateOf(opened) }
    // Whether the Card in the open Position is being changed in the card picker, and not read.
    var changing by remember { mutableStateOf(false) }
    var calendarOpen by remember { mutableStateOf(false) }
    val headingLines = with(LocalDensity.current) { Type.dayOnSky.lineHeight.toDp() + Type.titleOnSky.lineHeight.toDp() + Type.questionOnSky.lineHeight.toDp() }
    val headingHeight = headingLines + underTitle + underHeading

    val scale = CanvasScale.toFit(width, visibleHeight - headingHeight)
    val openPosition = reading.positions.find { it.number == openNumber }
    val toRead = if (changing) null else reading.cards[openNumber]

    Column(modifier.width(width)) {
        ReadingDate(reading.date, calendarOpen, onOpen = { calendarOpen = true }, onClosed = { calendarOpen = false }) {
            reading = core.setReadingDate(id, it)
            calendarOpen = false
        }
        ReadingName(reading, Modifier.padding(bottom = underTitle)) { reading = core.renameReading(id, it) }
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
                    calendarOpen = false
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
                    PlacedCardSheet(
                        core, id, openPosition, toRead, scale, width, visibleHeight,
                        onChange = { changing = true }, onCorrespondence = { onCorrespondence(it, openNumber) }, onClosed = { openNumber = null },
                    )
                }
            }
        }
    }
}

/** The date of a Reading, which opens a calendar to change it. The calendar lies over what is below and moves none of it. */
@Composable
private fun ReadingDate(date: LocalDate, open: Boolean, onOpen: () -> Unit, onClosed: () -> Unit, onChosen: (LocalDate) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(Modifier.zIndex(1f)) {
        BasicText(
            date.inWords,
            Modifier.button("Date, ${date.inWords}", interactions, onOpen).skyRule(interactions.isPointedAt()),
            Type.dayOnSky,
        )
        if (open) DateSheet(date, Modifier.under(Type.dayOnSky.lineHeight), onChosen, onClosed)
    }
}

/** Puts something this far down without taking any room for it. */
private fun Modifier.under(line: TextUnit) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(0, (line.toDp() + 6.dp).roundToPx()) }
}

/**
 * The name of a Reading, written on the sky itself. Until the person gives it one, its default name stands there.
 * That grows fainter while they are about to write, because the first letter takes its place.
 */
@Composable
private fun ReadingName(reading: Reading, modifier: Modifier, onNamed: (String) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val writing by interactions.collectIsFocusedAsState()
    Box(modifier) {
        // Beside the field and not in it, or a screen reader would not be told what it says.
        if (reading.name.isBlank()) {
            BasicText(reading.title, style = if (writing) Type.titleHint else Type.titleOnSky, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SkyField(
            "Name of the Reading", reading.name, onNamed, Modifier.semantics { heading() },
            Type.titleOnSky, interactions, singleLine = true,
        )
    }
}

/** What the person asks the cards, written on the sky itself. While it is empty, it says what it is for. It grows with what is written. */
@Composable
private fun ReadingQuestion(question: String, modifier: Modifier, onWritten: (String) -> Unit) =
    SkyField("Reading Question", question, onWritten, modifier, Type.questionOnSky, remember { MutableInteractionSource() }) {
        // The field says its name itself.
        BasicText("What are you asking the cards?", Modifier.clearAndSetSemantics { }, Type.questionHint)
    }

/** Something the person can write on the sky, which a screen reader calls [name]. While nothing is written, [hint] stands there, which a screen reader does not read. */
@Composable
private fun SkyField(
    name: String, written: String, onWritten: (String) -> Unit, modifier: Modifier, style: TextStyle, interactions: MutableInteractionSource,
    singleLine: Boolean = false, hint: @Composable () -> Unit = {},
) {
    BasicTextField(
        value = written,
        onValueChange = onWritten,
        modifier = modifier
            .fillMaxWidth()
            // Compose makes an empty single line slightly taller than a written one.
            .then(if (singleLine) Modifier.height(with(LocalDensity.current) { style.lineHeight.toDp() }) else Modifier)
            .hoverable(interactions)
            .semantics { contentDescription = name }
            .skyRule(interactions.isPointedAt()),
        textStyle = style,
        singleLine = singleLine,
        interactionSource = interactions,
        cursorBrush = SolidColor(Colors.onSky),
    ) { field ->
        Box {
            if (written.isEmpty()) hint()
            field()
        }
    }
}

/** A thin line under what can be changed on the sky, only while it is [shown]. */
private fun Modifier.skyRule(shown: Boolean) = drawBehind {
    if (shown) drawRect(Colors.onSkyRule, Offset(0f, size.height), Size(size.width, 1.dp.toPx()))
}

/**
 * The sheet of a Card in its Position. It may lie on the sky beside the canvas, which is in the middle of this [width],
 * and so hides fewer of the other Cards, but it never leaves the width or reaches below the canvas.
 */
@Composable
private fun PlacedCardSheet(
    core: Core, readingId: String, position: Position, placed: PlacedCard, scale: CanvasScale, width: Dp, visibleHeight: Dp,
    onChange: () -> Unit, onCorrespondence: (id: String) -> Unit, onClosed: () -> Unit,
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
        onCorrespondence = onCorrespondence,
        onClosed = onClosed,
    )
}
