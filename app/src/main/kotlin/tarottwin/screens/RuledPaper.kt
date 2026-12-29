package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How far a ruled line lies under the feet of the letters. */
private val underWriting = 4.dp

/** How wide ruled paper is beside a canvas, and how far from it. What lies over the canvas may reach a little into that space. */
val paperBesideCanvas = 380.dp
val besideCanvas = 44.dp

/** The height of a line of writing. It is a whole number of pixels, or Compose rounds each line and the writing drifts off the rules. */
fun Density.ruledLinePixels() = ruledLine.toPx().roundToInt()

/** Paper that the person writes on, with a second sheet showing underneath at a slight angle. It is as high as what is on it, unless [modifier] says how high. */
@Composable
fun RuledPaper(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier, propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().rotate(-1.4f).dropShadow(paperShape, Shadows.paperUnder).background(Colors.paperUnder, paperShape))
        Column(Modifier.fillMaxWidth().paper().padding(start = 30.dp, top = 22.dp, end = 30.dp, bottom = 30.dp), content = content)
    }
}

/** Something the person can write, on ruled lines and under its [name]. It grows with what is written in it. */
@Composable
fun RuledField(
    name: String,
    written: String,
    onWritten: (String) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.writing,
    singleLine: Boolean = false,
    lines: Int = 1,
) {
    val density = LocalDensity.current
    val line = density.ruledLinePixels()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    // The field says its name itself.
    BasicText(name, Modifier.clearAndSetSemantics { }, Type.fieldName)
    BasicTextField(
        value = written,
        onValueChange = onWritten,
        modifier = modifier
            .fillMaxWidth()
            // Compose makes an empty single line slightly taller than a written one.
            .then(if (singleLine) Modifier.height(with(density) { line.toDp() }) else Modifier)
            .semantics { contentDescription = name }
            .drawBehind { layout?.let { rules(it, line) } },
        textStyle = style.copy(lineHeight = with(density) { line.toSp() }),
        singleLine = singleLine,
        minLines = lines,
        onTextLayout = { layout = it },
        cursorBrush = SolidColor(Colors.ink),
    )
}

/** Draws a rule under every [line] of a field, also below its writing, which may be [scrolled]. */
fun DrawScope.rules(layout: TextLayoutResult, line: Int, scrolled: Int = 0) {
    var y = layout.getLineBaseline(0).roundToInt() + underWriting.roundToPx() - scrolled % line
    if (y < 0) y += line
    while (y < size.height) {
        drawRect(Colors.writingRule, Offset(0f, y.toFloat()), Size(size.width, 1.dp.toPx()))
        y += line
    }
}
