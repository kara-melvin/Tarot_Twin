@file:OptIn(ExperimentalFoundationApi::class)

package tarottwin.screens

import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.ContextMenuState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.LocalTextContextMenu
import androidx.compose.foundation.text.TextContextMenu
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.forEachChangeReversed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import tarottwin.core.Draft
import tarottwin.core.Format
import tarottwin.core.FormattedText
import tarottwin.core.Ink
import tarottwin.core.LetterSize
import tarottwin.core.ParagraphKind
import tarottwin.core.Selection

/** How far to the left of the writing the dot of a bullet is. */
private val besideWriting = 11.dp

/**
 * What is in a [FormattedField]. Compose's text field shows it and says what the person does; what comes of that is the
 * [draft]'s to decide, and so are undo, copy and paste, because Compose's own keep only plain text.
 */
class FormattedFieldState(written: FormattedText, private val onWritten: (FormattedText) -> Unit) {
    internal val field = TextFieldState()

    var draft by mutableStateOf(Draft(written))
        private set

    init {
        show()
    }

    fun toggleBold() = change(draft.toggleBold())

    fun toggleItalic() = change(draft.toggleItalic())

    fun toggleUnderline() = change(draft.toggleUnderline())

    fun setInk(ink: Ink) = change(draft.withInk(ink))

    fun setLetterSize(size: LetterSize) = change(draft.withLetterSize(size))

    fun toggleKind(kind: ParagraphKind) = change(draft.toggleKind(kind))

    fun undo() = change(draft.undo())

    fun redo() = change(draft.redo())

    fun selectAll() = change(draft.selectAll())

    /** Whether that was possible. */
    fun copy(): Boolean = !draft.selection.isEmpty && copyToClipboard(draft.chosen)

    fun cut() {
        if (copy()) change(draft.deleteChosen())
    }

    fun paste() = when (val copied = copiedText()) {
        is Copied.Formatted -> change(draft.paste(copied.text))
        is Copied.Plain -> change(draft.paste(copied.text))
        null -> {}
    }

    private fun change(next: Draft) {
        keep(next)
        show()
    }

    private fun keep(next: Draft) {
        val before = draft
        draft = next
        if (next.document != before.document) onWritten(next.document)
    }

    private fun show() = field.edit { show(draft) }

    /** Whether a Left key is down, so that it is what moves the cursor. */
    private var stepLeft = false

    /** Runs on everything the person does in the field, before it is seen. */
    internal val onInput = InputTransformation {
        val here = Selection(selection.start, selection.end)
        if (changes.changeCount == 0) {
            keep(draft.select(here, stepLeft))
        } else {
            val typed = asCharSequence().toString()
            var next = draft
            // From the end, so that the places of the others stay right.
            changes.forEachChangeReversed { range, original -> next = next.type(original.min, original.max, typed.substring(range.min, range.max)) }
            keep(if (next.text == typed) next.select(here) else next)
        }
        show(draft)
    }

    /** Takes the keys for formatting, and all those with which Compose would undo, copy, cut or paste plain text by itself. */
    internal fun onKey(event: KeyEvent): Boolean {
        val action = actionOf(event)
        val isDown = event.type == KeyEventType.KeyDown
        stepLeft = isDown && (event.key == Key.DirectionLeft || event.key == Key.NumPadDirectionLeft)
        if (isDown) action?.invoke()
        return action != null
    }

    private fun actionOf(event: KeyEvent): (() -> Unit)? {
        val control = event.isCtrlPressed || event.isMetaPressed
        return when {
            // Windows says so of AltGr, which types characters on many keyboards.
            control && event.isAltPressed -> null
            control && event.isShiftPressed -> if (event.key == Key.Z) ::redo else null
            control -> when (event.key) {
                Key.B -> ::toggleBold
                Key.I -> ::toggleItalic
                Key.U -> ::toggleUnderline
                Key.Z -> ::undo
                Key.Y -> ::redo
                Key.C, Key.Insert, Key.NumPadInsert -> ({ copy() })
                Key.X -> ::cut
                Key.V -> ::paste
                else -> null
            }
            event.isShiftPressed && (event.key == Key.Insert || event.key == Key.NumPadInsert) -> ::paste
            event.isShiftPressed && event.key == Key.Delete -> ::cut
            // On Windows, this is Undo in Compose.
            event.isAltPressed && event.key == Key.Backspace -> ::undo
            // Some keyboards have keys of their own for these.
            event.key == Key.Copy -> ({ copy() })
            event.key == Key.Cut -> ::cut
            event.key == Key.Paste -> ::paste
            else -> null
        }
    }
}

/** Makes the field show [draft], and changes only what is not so yet, which after most key presses is nothing. */
private fun TextFieldBuffer.show(draft: Draft) {
    if (asCharSequence().toString() != draft.text) replace(0, length, draft.text)
    val wanted = draft.styles()
    val present = getSpanStyles(TextRange(0, length))
    if (present.map { it.textRange to it.spanStyle } != wanted) {
        present.forEach { removeStyle(it) }
        for ((range, style) in wanted) addStyle(style, range.start, range.end)
    }
    val chosen = TextRange(draft.selection.start, draft.selection.end)
    if (selection != chosen) selection = chosen
}

/** How the parts of a Draft look that do not look like the rest. A heading comes first, so that what is bold in it is bolder. */
private fun Draft.styles(): List<Pair<TextRange, SpanStyle>> =
    lines.filter { it.kind == ParagraphKind.HEADING && it.start < it.end }.map { TextRange(it.start, it.end) to Type.writingHeading } +
        runs.filter { it.format != Format() }.map { TextRange(it.start, it.end) to Type.lettersIn(it.format, it.kind) }

/** Ruled lines on which the person writes with formatting. It is as high as [lines] let it be, unless [modifier] says how high, and longer writing scrolls in it. */
@Composable
fun FormattedField(
    name: String,
    state: FormattedFieldState,
    scroll: ScrollState,
    modifier: Modifier = Modifier,
    lines: TextFieldLineLimits.MultiLine = TextFieldLineLimits.MultiLine(),
) {
    val density = LocalDensity.current
    val line = density.ruledLinePixels()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    CompositionLocalProvider(LocalTextContextMenu provides remember(state) { FormattedMenu(state) }) {
        BasicTextField(
            state.field,
            modifier
                .semantics { contentDescription = name }
                .drawBehind {
                    val shown = layout ?: return@drawBehind
                    rules(shown, line, scroll.value)
                    bullets(state.draft, shown, scroll.value)
                }
                .onPreviewKeyEvent(state::onKey),
            inputTransformation = state.onInput,
            textStyle = Type.writing.copy(lineHeight = with(density) { line.toSp() }),
            lineLimits = lines,
            onTextLayout = { layout = it() },
            cursorBrush = SolidColor(Colors.ink),
            scrollState = scroll,
        )
    }
}

/** The dots of the bullets, in the margin of the paper. */
private fun DrawScope.bullets(draft: Draft, layout: TextLayoutResult, scrolled: Int) {
    // The layout can be one step behind.
    if (layout.layoutInput.text.text != draft.text) return
    clipRect(left = -besideWriting.toPx() * 2) {
        for (line in draft.lines.filter { it.kind == ParagraphKind.BULLET }) {
            val baseline = layout.getLineBaseline(layout.getLineForOffset(line.start)) - scrolled
            drawCircle(Colors.ink, 2.6.dp.toPx(), Offset(-besideWriting.toPx(), baseline - 5.dp.toPx()))
        }
    }
}

/** The right-click menu, which copies and pastes with the formatting. */
private class FormattedMenu(private val writing: FormattedFieldState) : TextContextMenu {
    @Composable
    override fun Area(textManager: TextContextMenu.TextManager, state: ContextMenuState, content: @Composable () -> Unit) = ContextMenuArea(
        {
            val forChosen = if (writing.draft.selection.isEmpty) emptyList() else listOf(ContextMenuItem("Cut", writing::cut), ContextMenuItem("Copy") { writing.copy() })
            forChosen + ContextMenuItem("Paste", writing::paste) + ContextMenuItem("Select All", writing::selectAll)
        },
        state,
        content = content,
    )
}
