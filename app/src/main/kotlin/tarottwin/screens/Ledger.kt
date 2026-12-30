package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One sheet of paper that lists things, a line each. [button] is beside its [title]. */
@Composable
fun Ledger(title: String, widest: Dp = 760.dp, button: @Composable RowScope.() -> Unit = {}, lines: @Composable () -> Unit) {
    Column(Modifier.widthIn(max = widest).fillMaxWidth().paper().padding(start = 32.dp, top = 26.dp, end = 32.dp, bottom = 32.dp)) {
        Row(Modifier.padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(title, Modifier.weight(1f).semantics { heading() }, Type.sheetTitle)
            button()
        }
        lines()
    }
}

/** What stands in place of the line of [title] until the person says whether to delete it. [consequence] says what that would do. It is at least [height] high, as the line was, so that nothing moves. */
@Composable
fun DeletingLine(title: String, consequence: String, height: Dp = 0.dp, onKept: () -> Unit, onDeleted: () -> Unit) {
    PaperRule()
    Row(Modifier.heightIn(min = height).padding(start = 8.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BasicText("Delete “$title”? $consequence", Modifier.weight(1f), Type.body)
        PaperButton("Delete it", onClick = onDeleted)
        // This one is where the Delete button was, so that a double click deletes nothing.
        PaperButton("Keep it", onClick = onKept)
    }
}

/** Makes a button of a line, or of a part of one, which a screen reader calls [name]. */
@Composable
fun Modifier.ledgerButton(name: String, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interactions = remember { MutableInteractionSource() }
    return this
        .then(if (enabled && interactions.isPointedAt()) Modifier.background(Colors.paperHover) else Modifier)
        .button(name, interactions, onClick, enabled)
        .padding(horizontal = 8.dp, vertical = 12.dp)
}

/** A line that only tells the person something. */
@Composable
fun LedgerNote(words: String) {
    PaperRule()
    BasicText(words, Modifier.padding(vertical = 14.dp), Type.bodySecondary)
}
