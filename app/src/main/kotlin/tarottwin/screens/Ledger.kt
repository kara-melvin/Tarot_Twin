package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** One sheet of paper that lists things, a line each. [button] is beside its [title]. */
@Composable
fun Ledger(title: String, button: @Composable RowScope.() -> Unit = {}, lines: @Composable () -> Unit) {
    Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().paper().padding(start = 32.dp, top = 26.dp, end = 32.dp, bottom = 32.dp)) {
        Row(Modifier.padding(bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(title, Modifier.weight(1f).semantics { heading() }, Type.sheetTitle)
            button()
        }
        lines()
    }
}

/** A line to click, which a screen reader calls [name]. It is faint while it is not [enabled]. */
@Composable
fun LedgerLine(title: String, more: String, name: String = title, enabled: Boolean = true, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    PaperRule()
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (enabled && interactions.isPointedAt()) Modifier.background(Colors.paperHover) else Modifier)
            .button(name, interactions, onClick, enabled)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        BasicText(title, style = if (enabled) Type.body else Type.bodySecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (more.isNotBlank()) BasicText(more.trim(), style = Type.bodySecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A line that only tells the person something. */
@Composable
fun LedgerNote(words: String) {
    PaperRule()
    BasicText(words, Modifier.padding(vertical = 14.dp), Type.bodySecondary)
}

@Composable
private fun PaperRule() = Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.paperRule))
