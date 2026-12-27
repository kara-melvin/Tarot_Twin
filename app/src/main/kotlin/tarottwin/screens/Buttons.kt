package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Makes something a button that a screen reader calls [name]. How it looks when pointed at is left to the caller. */
fun Modifier.button(name: String, interactions: MutableInteractionSource, onClick: () -> Unit, enabled: Boolean = true): Modifier = this
    .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
    .clickable(interactions, indication = null, enabled, role = Role.Button, onClick = onClick)
    .semantics { contentDescription = name }

/** Whether the mouse is over it or the keyboard has reached it. */
@Composable
fun InteractionSource.isPointedAt(): Boolean {
    val hovered by collectIsHoveredAsState()
    val focused by collectIsFocusedAsState()
    return hovered || focused
}

/** The one main button on a screen. */
@Composable
fun GoldButton(name: String, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .dropShadow(paperShape, Shadows.button)
            .background(if (interactions.isPointedAt()) Colors.goldHover else Colors.gold, paperShape)
            .button(name, interactions, onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        BasicText(name, style = Type.button)
    }
}

/**
 * A small button on a sheet of paper, for something done to what the sheet is about. It is faint while it is not [enabled].
 * One of several to choose from says whether it is the [chosen] one, which has a dark edge.
 */
@Composable
fun PaperButton(name: String, enabled: Boolean = true, chosen: Boolean? = null, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .background(if (enabled && interactions.isPointedAt()) Colors.paperHover else Color.Transparent, paperShape)
            .border(1.dp, if (chosen == true) Colors.ink else if (enabled) Colors.paperEdge else Colors.paperRule, paperShape)
            .button(name, interactions, onClick, enabled)
            .semantics { if (chosen != null) selected = chosen }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        BasicText(name, style = if (enabled) Type.paperButton else Type.paperButtonDisabled)
    }
}

/** The × that closes a sheet of paper. */
@Composable
fun CloseButton(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(44.dp).button("Close", remember { MutableInteractionSource() }, onClick), Alignment.Center) {
        BasicText("×", style = Type.close)
    }
}
