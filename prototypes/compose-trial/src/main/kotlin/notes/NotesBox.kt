@file:OptIn(ExperimentalFoundationApi::class)

package notes

import Colors
import Shadows
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.ContextMenuState
import androidx.compose.foundation.DefaultContextMenuRepresentation
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.LocalTextContextMenu
import androidx.compose.foundation.text.TextContextMenu
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import literata
import paperGrain
import paperShape
import reading
import smallCaps
import kotlin.math.roundToInt

private const val LINE = 30
private const val HEADING_SIZE = 24f

/** How far the ruled line lies under the feet of the letters. */
private val underWriting = 4.dp

/** Where the page's writing starts; bullets hang in this margin so that wrapped lines stay aligned. */
private val margin = 22.dp

val notesStyles = NotesStyles(
    heading = SpanStyle(fontSize = HEADING_SIZE.sp, fontFamily = literata(HEADING_SIZE), fontWeight = FontWeight.SemiBold),
    bold = SpanStyle(fontWeight = FontWeight.Bold),
    inks = mapOf(Ink.Oxblood to SpanStyle(color = Colors.inkOxblood)),
)

/** The Notes page: ruled paper with a second sheet underneath, and the formatting buttons on it. */
@Composable
fun NotesBox(state: NotesState, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(Modifier.matchParentSize().rotate(-1.4f).dropShadow(paperShape, Shadows.notesUnder).background(Colors.paperUnder, paperShape))
        Column(
            Modifier.fillMaxSize()
                .dropShadow(paperShape, Shadows.notes)
                .background(Colors.paper, paperShape)
                .innerShadow(paperShape, Shadows.notesInside)
                .paperGrain()
                .padding(start = 8.dp, top = 22.dp, end = 30.dp, bottom = 30.dp),
        ) {
            Toolbar(state, Modifier.padding(start = margin, bottom = 12.dp))
            Page(state, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Toolbar(state: NotesState, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BasicText("Notes", Modifier.weight(1f), reading().copy(fontWeight = FontWeight.SemiBold).smallCaps())
        val label = reading(16f, 20f)
        ToolButton("Bold", state.isBold, state::toggleBold) { BasicText("B", style = label.copy(fontWeight = FontWeight.Bold)) }
        ToolButton("Heading", state.currentKind == Kind.Heading, { state.toggleLines(Kind.Heading) }) { BasicText("H", style = label) }
        ToolButton("Bullets", state.currentKind == Kind.Bullet, { state.toggleLines(Kind.Bullet) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).background(Colors.ink, RoundedCornerShape(3.dp)))
                Box(Modifier.size(9.dp, 1.5.dp).background(Colors.ink))
            }
        }
        for ((ink, color) in listOf(Ink.BlackBrown to Colors.ink, Ink.Oxblood to Colors.inkOxblood)) {
            ToolButton("$ink ink", state.currentMark.ink == ink, { state.useInk(ink) }) {
                Box(Modifier.size(14.dp).background(color, RoundedCornerShape(7.dp)))
            }
        }
    }
}

@Composable
private fun ToolButton(name: String, on: Boolean, onClick: () -> Unit, face: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(2.dp)
    Box(
        Modifier.size(36.dp)
            .background(if (on) Color(0xFFD3C39E) else if (hovered) Color(0xFFE0D4B8) else Color.Transparent, shape)
            .border(1.dp, if (on) Colors.inkSecondary else Colors.paperEdge, shape)
            // The cursor has to stay in the writing.
            .focusProperties { canFocus = false }
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name; selected = on },
        contentAlignment = Alignment.Center,
    ) { face() }
}

@Composable
private fun Page(state: NotesState, modifier: Modifier) {
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val shortcuts = remember(state) { Shortcuts(state) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // A whole number of pixels, or Compose rounds each line and the writing drifts off the rules.
    val line = with(density) { (LINE.dp.toPx().roundToInt() / fontScale / this.density).sp }
    val style = TextStyle(
        color = Colors.ink,
        fontFamily = literata(18f),
        fontSize = 18.sp,
        lineHeight = line,
        // Proportional is the one alignment that keeps every line the same height around a heading.
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None),
    )

    CompositionLocalProvider(
        LocalTextSelectionColors provides TextSelectionColors(Colors.ink, Color(0x66B08A4A)),
        LocalTextContextMenu provides remember(state) { FormattedMenu(state) },
        LocalContextMenuRepresentation provides DefaultContextMenuRepresentation(
            backgroundColor = Colors.paper, textColor = Colors.ink, itemHoverColor = Color(0xFFE0D4B8), disabledTextColor = Colors.inkSecondary,
        ),
    ) {
        BasicTextField(
            state = state.field,
            modifier = modifier.fillMaxSize()
                .semantics { contentDescription = "Notes" }
                .clipToBounds()
                .drawBehind { rules(layout, scroll.value); bullets(state.writing, layout, scroll.value) }
                .onPreviewKeyEvent(shortcuts::handle),
            inputTransformation = state.onInput,
            textStyle = style,
            lineLimits = TextFieldLineLimits.MultiLine(),
            onTextLayout = { layout = it() },
            cursorBrush = SolidColor(Colors.ink),
            scrollState = scroll,
            decorator = { field -> Box(Modifier.padding(start = margin)) { field() } },
        )
    }
}

private fun DrawScope.rules(layout: TextLayoutResult?, scrolled: Int) {
    drawRect(Colors.writingTopRule, Offset(margin.toPx(), 0f), Size(size.width - margin.toPx(), density))
    val line = LINE.dp.toPx().roundToInt()
    val first = (layout?.getLineBaseline(0) ?: 0f).roundToInt() + underWriting.roundToPx()
    var y = first - scrolled % line
    while (y < size.height) {
        drawRect(Colors.writingRule, Offset(margin.toPx(), y.toFloat()), Size(size.width - margin.toPx(), density))
        y += line
    }
}

private fun DrawScope.bullets(writing: Writing, layout: TextLayoutResult?, scrolled: Int) {
    if (layout == null || layout.layoutInput.text.text != writing.text) return
    var start = 0
    while (start < writing.text.length) {
        if (writing.kindAt(start) == Kind.Bullet) {
            val baseline = layout.getLineBaseline(layout.getLineForOffset(start)) - scrolled
            drawCircle(Colors.ink, 2.6.dp.toPx(), Offset(margin.toPx() - 11.dp.toPx(), baseline - 5.dp.toPx()))
        }
        start = writing.lineEnd(start) + 1
    }
}

/** Takes the keys that Compose would handle without formatting, and adds the formatting ones. */
private class Shortcuts(private val state: NotesState) {
    /** Java follows a key press with a "typed" event, so Ctrl+Shift+8 would also write an asterisk. */
    private var ignoreTyped = false

    fun handle(event: KeyEvent): Boolean {
        if (event.type == KeyEventType.Unknown) return ignoreTyped
        val action = actionFor(event)
        if (event.type == KeyEventType.KeyDown) {
            ignoreTyped = action != null
            action?.invoke()
        }
        return action != null
    }

    private fun actionFor(event: KeyEvent): (() -> Unit)? {
        val ctrl = event.isCtrlPressed || event.isMetaPressed
        return when {
            // Windows reports AltGr, which types characters on many keyboards, as Ctrl+Alt.
            ctrl && event.isAltPressed -> null
            ctrl && event.isShiftPressed -> when (event.key) {
                Key.Z -> state::redo
                Key.V -> { { state.paste(formatted = false) } }
                Key.One -> { { state.toggleLines(Kind.Heading) } }
                Key.Eight -> { { state.toggleLines(Kind.Bullet) } }
                else -> null
            }
            ctrl -> when (event.key) {
                Key.B -> state::toggleBold
                Key.Z -> state::undo
                Key.Y -> state::redo
                Key.C, Key.Insert -> state::copy
                Key.X -> state::cut
                Key.V -> { { state.paste() } }
                else -> null
            }
            event.isShiftPressed && event.key == Key.Insert -> { { state.paste() } }
            event.isShiftPressed && event.key == Key.Delete -> state::cut
            else -> null
        }
    }
}

/** The right-click menu, with our own copy and paste in place of the plain-text ones. */
private class FormattedMenu(private val state: NotesState) : TextContextMenu {
    @Composable
    override fun Area(textManager: TextContextMenu.TextManager, state: ContextMenuState, content: @Composable () -> Unit) {
        val notes = this.state
        ContextMenuArea({
            val chosen = !notes.writing.selection.collapsed
            listOfNotNull(
                ContextMenuItem("Cut", notes::cut).takeIf { chosen },
                ContextMenuItem("Copy", notes::copy).takeIf { chosen },
                ContextMenuItem("Paste") { notes.paste() },
                ContextMenuItem("Paste without formatting") { notes.paste(formatted = false) },
                ContextMenuItem("Select all", notes::selectAll),
            )
        }, state, content = content)
    }
}
