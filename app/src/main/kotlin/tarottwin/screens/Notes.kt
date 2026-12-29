package tarottwin.screens

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.ParagraphKind

/** The Notes of a Reading on ruled paper, with the formatting buttons on it. What the person writes goes straight to the Core, which saves it. */
@Composable
fun Notes(core: Core, readingId: String, modifier: Modifier = Modifier) {
    val state = remember { FormattedFieldState(core.getReading(readingId).notes) { core.writeNotes(readingId, it) } }
    val scroll = rememberScrollState()

    RuledPaper(modifier) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // The field says its name itself.
            BasicText("Notes", Modifier.weight(1f).clearAndSetSemantics { }, Type.fieldName)
            FormattingButtons(state)
        }
        Box(Modifier.weight(1f)) {
            FormattedField("Notes", state, scroll)
            VerticalScrollbar(
                rememberScrollbarAdapter(scroll),
                Modifier.align(Alignment.CenterEnd).offset(x = 20.dp).fillMaxHeight(),
                style = paperScrollbar,
            )
        }
    }
}

@Composable
private fun FormattingButtons(state: FormattedFieldState) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    val draft = state.draft
    FormattingButton("Bold", draft.isBold, state::toggleBold) { BasicText("B", style = Type.boldButton) }
    FormattingButton("Heading", draft.kind == ParagraphKind.HEADING, { state.toggleKind(ParagraphKind.HEADING) }) { BasicText("H", style = Type.button) }
    FormattingButton("Bullets", draft.kind == ParagraphKind.BULLET, { state.toggleKind(ParagraphKind.BULLET) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).background(Colors.ink, CircleShape))
            Box(Modifier.size(9.dp, 1.5.dp).background(Colors.ink))
        }
    }
}

/** A small square button that shows whether its formatting is [on] where the cursor is. */
@Composable
private fun FormattingButton(name: String, on: Boolean, onClick: () -> Unit, face: @Composable () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    Box(
        Modifier
            .size(34.dp)
            .background(if (on) Colors.paperPressed else if (hovered) Colors.paperHover else Color.Transparent, paperShape)
            .border(1.dp, if (on) Colors.inkSecondary else Colors.paperEdge, paperShape)
            // The cursor has to stay in the writing.
            .focusProperties { canFocus = false }
            .button(name, interactions, onClick)
            .semantics { selected = on },
        Alignment.Center,
    ) {
        // The button already says its name.
        Box(Modifier.clearAndSetSemantics { }) { face() }
    }
}
