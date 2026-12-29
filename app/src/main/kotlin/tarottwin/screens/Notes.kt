package tarottwin.screens

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.FormattedText
import tarottwin.core.Ink
import tarottwin.core.LetterSize
import tarottwin.core.ParagraphKind

/** The Notes of a Reading on ruled paper, with the formatting buttons on it. What the person writes goes straight to the Core, which saves it. */
@Composable
fun Notes(core: Core, readingId: String, modifier: Modifier = Modifier) {
    val state = remember { FormattedFieldState(core.getReading(readingId).notes) { core.writeNotes(readingId, it) } }
    val scroll = rememberScrollState()

    RuledPaper(modifier) {
        WritingTools("Notes", state)
        Box(Modifier.weight(1f)) {
            FormattedField("Notes", state, scroll, Modifier.fillMaxSize())
            VerticalScrollbar(
                rememberScrollbarAdapter(scroll),
                Modifier.align(Alignment.CenterEnd).offset(x = 20.dp).fillMaxHeight(),
                style = paperScrollbar,
            )
        }
    }
}

private const val POSITION_NOTE = "Position note"

/**
 * The person's short note on the Position with this [number], on ruled lines, with formatting buttons of its own. It grows with
 * what is written, up to [mostLines]. What the person writes goes straight to the Core, which saves it.
 */
@Composable
fun PositionNote(
    core: Core, readingId: String, number: Int, modifier: Modifier = Modifier, fieldModifier: Modifier = Modifier, mostLines: Int = Int.MAX_VALUE,
) {
    val state = remember {
        FormattedFieldState(core.getReading(readingId).positionNotes[number] ?: FormattedText()) { core.writePositionNote(readingId, number, it) }
    }

    Column(modifier) {
        WritingTools(POSITION_NOTE, state, ", $POSITION_NOTE")
        FormattedField(POSITION_NOTE, state, rememberScrollState(), fieldModifier.fillMaxWidth(), TextFieldLineLimits.MultiLine(2, mostLines))
    }
}

/** What is written, and the formatting buttons. Their names end with [suffix], which tells them from those of other writing on the screen. */
@Composable
private fun WritingTools(name: String, state: FormattedFieldState, suffix: String = "") =
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
        ToolRow {
            // The field says its name itself.
            BasicText(name, Modifier.clearAndSetSemantics { }, Type.fieldName)
            FormattingButtons(state, suffix)
        }
        ToolRow {
            Inks(state, suffix)
            LetterSizes(state, suffix)
        }
    }

/** Two things at both ends of a row, or one under the other where the paper is narrow. */
@Composable
private fun ToolRow(content: @Composable () -> Unit) = FlowRow(
    Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically,
) { content() }

@Composable
private fun FormattingButtons(state: FormattedFieldState, suffix: String) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    val draft = state.draft
    FormattingButton("Bold$suffix", draft.isBold, state::toggleBold) { BasicText("B", style = Type.boldButton) }
    FormattingButton("Italic$suffix", draft.isItalic, state::toggleItalic) { BasicText("I", style = Type.italicButton) }
    FormattingButton("Underline$suffix", draft.isUnderlined, state::toggleUnderline) { BasicText("U", style = Type.underlineButton) }
    FormattingButton("Heading$suffix", draft.kind == ParagraphKind.HEADING, { state.toggleKind(ParagraphKind.HEADING) }) { BasicText("H", style = Type.button) }
    FormattingButton("Bullets$suffix", draft.kind == ParagraphKind.BULLET, { state.toggleKind(ParagraphKind.BULLET) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).background(Colors.ink, CircleShape))
            Box(Modifier.size(9.dp, 1.5.dp).background(Colors.ink))
        }
    }
}

/** A drop of each ink, with a ring around the one that is in use. */
@Composable
private fun Inks(state: FormattedFieldState, suffix: String) = Row {
    for (ink in Ink.entries) {
        val on = state.draft.ink == ink
        val interactions = remember { MutableInteractionSource() }
        val hovered by interactions.collectIsHoveredAsState()
        Box(
            Modifier
                .size(24.dp, 34.dp)
                .formattingButton("${ink.label} ink$suffix", on, interactions) { state.setInk(ink) },
            Alignment.Center,
        ) {
            if (on || hovered) Box(Modifier.size(22.dp).border(1.5.dp, if (on) Colors.ink else Colors.paperEdge, CircleShape))
            Box(Modifier.size(14.dp).background(Colors.of(ink), CircleShape))
        }
    }
}

@Composable
private fun LetterSizes(state: FormattedFieldState, suffix: String) = Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
    for (size in LetterSize.entries) {
        FormattingButton("${size.label} letters$suffix", state.draft.letterSize == size, { state.setLetterSize(size) }, width = 26.dp) {
            BasicText("A", style = Type.sizeButtons.getValue(size))
        }
    }
}

private val Ink.label get() = if (this == Ink.BLACK_BROWN) "Black-brown" else words

private val LetterSize.label get() = words

/** The name of a constant as a person reads it. */
private val Enum<*>.words get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

/** A small button with an edge that shows whether its formatting is [on] where the cursor is. */
@Composable
private fun FormattingButton(name: String, on: Boolean, onClick: () -> Unit, width: Dp = 34.dp, face: @Composable () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    Box(
        Modifier
            .size(width, 34.dp)
            .background(if (on) Colors.paperPressed else if (hovered) Colors.paperHover else Color.Transparent, paperShape)
            .border(1.dp, if (on) Colors.inkSecondary else Colors.paperEdge, paperShape)
            .formattingButton(name, on, interactions, onClick),
        Alignment.Center,
    ) {
        // The button already says its name.
        Box(Modifier.clearAndSetSemantics { }) { face() }
    }
}

/** Makes something a button that says whether it is [on], and leaves the cursor in the writing. */
private fun Modifier.formattingButton(name: String, on: Boolean, interactions: MutableInteractionSource, onClick: () -> Unit) = this
    .focusProperties { canFocus = false }
    .button(name, interactions, onClick)
    .semantics { selected = on }
