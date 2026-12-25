package tarottwin.screens

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Lens
import tarottwin.core.Link
import tarottwin.core.OrientationMeaning

/**
 * A Card's Lenses, stacked and scrolling together. Each can be collapsed, which the app remembers.
 * The text keeps [margin] free on both sides; the scrollbar is in the right one.
 */
@Composable
fun Lenses(core: Core, lenses: List<Lens>, margin: Dp) {
    var collapsed by remember { mutableStateOf(core.collapsedLenses) }
    val scroll = rememberScrollState()

    Box(Modifier.heightIn(max = 380.dp)) {
        Column(Modifier.verticalScroll(scroll).padding(horizontal = margin)) {
            lenses.forEachIndexed { index, lens ->
                if (index > 0) PaperRule()
                val expanded = lens.type !in collapsed
                LensName(lens.type.title, expanded) {
                    core.setCollapsed(lens.type, collapsed = expanded)
                    collapsed = core.collapsedLenses
                }
                if (expanded) LensContent(lens)
            }
        }
        // It takes the height of the Lenses beside it, and does not add to it.
        Box(Modifier.matchParentSize().padding(end = 10.dp), Alignment.CenterEnd) {
            VerticalScrollbar(rememberScrollbarAdapter(scroll), Modifier.fillMaxHeight(), style = paperScrollbar)
        }
    }
}

/** A thin line across the paper. */
@Composable
fun PaperRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Colors.paperRule))
}

@Composable
private fun LensName(name: String, expanded: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onToggle)
            .semantics {
                heading()
                if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
            }
            .padding(top = 10.dp, bottom = 6.dp),
    ) {
        BasicText(name, Modifier.weight(1f), Type.lensName)
        // Only for the eye: a screen reader is told whether the Lens is expanded.
        BasicText(if (expanded) "–" else "+", Modifier.clearAndSetSemantics { }, Type.lensToggle)
    }
}

@Composable
private fun LensContent(lens: Lens) = Column(Modifier.padding(bottom = 14.dp)) {
    when (lens) {
        is Lens.CoreMeaning -> {
            OrientationSection("Upright", lens.upright)
            OrientationSection("Reversed", lens.reversed, Modifier.padding(top = 14.dp))
        }
        is Lens.OfCorrespondences -> lens.links.forEachIndexed { index, link ->
            LinkSection(link, Modifier.padding(top = if (index > 0) 14.dp else 0.dp))
        }
        is Lens.FoolsJourney -> BasicText(lens.text, style = Type.body)
        is Lens.ReflectionQuestions -> lens.questions.forEachIndexed { index, question ->
            BasicText(question, Modifier.padding(top = if (index > 0) 10.dp else 0.dp), Type.body)
        }
    }
}

@Composable
private fun OrientationSection(orientation: String, meaning: OrientationMeaning, modifier: Modifier = Modifier) = Column(modifier) {
    BasicText(orientation, Modifier.semantics { heading() }, Type.lensPart)
    BasicText(meaning.keywords.joinToString(" · "), Modifier.padding(bottom = 6.dp), Type.keywords)
    BasicText(meaning.text, style = Type.body)
}

/** What a Correspondence means on any Card and, set in from it, how it shows up on this one. */
@Composable
private fun LinkSection(link: Link, modifier: Modifier) = Column(modifier) {
    BasicText(link.correspondence.name, Modifier.semantics { heading() }, Type.lensPart)
    BasicText(link.correspondence.interpretation, style = Type.body)
    BasicText(
        link.onThisCard,
        Modifier
            .padding(top = 6.dp)
            .drawBehind { drawRect(Colors.paperRule, size = Size(2.dp.toPx(), size.height)) }
            .padding(start = 14.dp),
        Type.body,
    )
}
