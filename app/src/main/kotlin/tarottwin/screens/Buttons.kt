package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import tarottwin.core.Correspondence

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
 * One of several to choose from says whether it is the [chosen] one, which has a dark edge. It shows its [face], and a screen reader calls it [name].
 */
@Composable
fun PaperButton(face: String, enabled: Boolean = true, chosen: Boolean? = null, name: String = face, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .background(if (enabled && interactions.isPointedAt()) Colors.paperHover else Color.Transparent, paperShape)
            .border(1.dp, if (chosen == true) Colors.ink else if (enabled) Colors.paperEdge else Colors.paperRule, paperShape)
            .button(name, interactions, onClick, enabled)
            .semantics { if (chosen != null) selected = chosen }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        BasicText(face, style = if (enabled) Type.paperButton else Type.paperButtonDisabled)
    }
}

/** The × that closes a sheet of paper. */
@Composable
fun CloseButton(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(44.dp).button("Close", remember { MutableInteractionSource() }, onClick), Alignment.Center) {
        BasicText("×", style = Type.close)
    }
}

/** Something on a sheet of paper that is so while it is [ticked]. */
@Composable
fun TickBox(name: String, ticked: Boolean, onTicked: (Boolean) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Row(
        Modifier
            .background(if (interactions.isPointedAt()) Colors.paperHover else Color.Transparent, paperShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .toggleable(ticked, interactions, indication = null, role = Role.Checkbox, onValueChange = onTicked)
            .semantics { contentDescription = name }
            .padding(vertical = 6.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Spacer(
            Modifier.size(20.dp).border(1.dp, Colors.inkSecondary, paperShape).drawBehind {
                if (!ticked) return@drawBehind
                val tick = Path().apply {
                    moveTo(size.width * 0.22f, size.height * 0.52f)
                    lineTo(size.width * 0.43f, size.height * 0.74f)
                    lineTo(size.width * 0.8f, size.height * 0.26f)
                }
                drawPath(tick, Colors.ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            },
        )
        // The box already says its name.
        BasicText(name, Modifier.clearAndSetSemantics { }, Type.body)
    }
}

/** The name of a Correspondence, which leads to its page. A screen reader is told its kind too, because Water is both a Symbol and an Element. */
@Composable
fun CorrespondenceLink(correspondence: Correspondence, style: TextStyle, modifier: Modifier = Modifier, onClick: (id: String) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    BasicText(
        correspondence.name,
        modifier.button("${correspondence.name}, ${correspondence.kind.title.lowercase()}", interactions, { onClick(correspondence.id) }),
        if (interactions.isPointedAt()) style.copy(textDecoration = TextDecoration.Underline) else style,
    )
}
