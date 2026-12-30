package tarottwin.screens

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Lens
import tarottwin.core.Link
import tarottwin.core.Orientation
import tarottwin.core.OrientationMeaning

/**
 * A Card's Lenses, stacked and scrolling together. Each can be collapsed, which the app remembers.
 * What is [above] them scrolls with them. The Core Meaning is the one for the [orientation] the Card was pulled in, with
 * the other one a click away; without an [orientation], it is both. The name of a Correspondence leads to its page.
 * The text keeps [margin] free on both sides; the scrollbar is in the right one.
 */
@Composable
fun Lenses(
    core: Core,
    lenses: List<Lens>,
    margin: Dp,
    modifier: Modifier = Modifier,
    orientation: Orientation? = null,
    onCorrespondence: (id: String) -> Unit,
    above: @Composable ColumnScope.() -> Unit,
) {
    var collapsed by remember { mutableStateOf(core.collapsedLenses) }
    val scroll = rememberScrollState()

    Box(modifier) {
        Column(Modifier.verticalScroll(scroll).padding(horizontal = margin)) {
            above()
            lenses.forEachIndexed { index, lens ->
                if (index > 0) PaperRule()
                val expanded = lens.type !in collapsed
                Collapsible(lens.type.title, Type.lensName, expanded, Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                    core.setCollapsed(lens.type, collapsed = expanded)
                    collapsed = core.collapsedLenses
                }
                if (expanded) LensContent(lens, orientation, onCorrespondence)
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

/** The name of something that a click on it shows or hides. */
@Composable
private fun Collapsible(name: String, style: TextStyle, expanded: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onToggle)
            .semantics {
                heading()
                if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
            }
            .then(modifier),
    ) {
        BasicText(name, Modifier.weight(1f), style)
        // Only for the eye: a screen reader is told whether it is expanded.
        BasicText(if (expanded) "–" else "+", Modifier.clearAndSetSemantics { }, Type.lensToggle)
    }
}

@Composable
private fun LensContent(lens: Lens, orientation: Orientation?, onCorrespondence: (id: String) -> Unit) = Column(
    Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(14.dp),
) {
    when (lens) {
        is Lens.CoreMeaning -> if (orientation == null) {
            for (each in Orientation.entries) OrientationSection(each, lens.of(each))
        } else {
            OrientationSection(orientation, lens.of(orientation))
            for (other in Orientation.entries - orientation) OtherOrientation(other, lens.of(other))
        }
        is Lens.OfCorrespondences -> for (link in lens.links) LinkSection(link, onCorrespondence)
        is Lens.FoolsJourney -> BasicText(lens.text, style = Type.body)
    }
}

@Composable
private fun OrientationSection(orientation: Orientation, meaning: OrientationMeaning) = Column {
    BasicText(orientation.title, Modifier.semantics { heading() }, Type.lensPart)
    Meaning(meaning)
}

/** The meaning in the Orientation that the Card was not pulled in. It is hidden again whenever a Card is opened. */
@Composable
private fun OtherOrientation(orientation: Orientation, meaning: OrientationMeaning) = Column {
    var shown by remember { mutableStateOf(false) }
    Collapsible(orientation.title, Type.lensPart, shown) { shown = !shown }
    if (shown) Meaning(meaning)
}

@Composable
private fun Meaning(meaning: OrientationMeaning) {
    BasicText(meaning.keywords.joinToString(" · "), Modifier.padding(bottom = 6.dp), Type.keywords)
    BasicText(meaning.text, style = Type.body)
}

/** What a Correspondence means on any Card and, set in from it, how it shows up on this one. */
@Composable
private fun LinkSection(link: Link, onCorrespondence: (id: String) -> Unit) = Column {
    CorrespondenceLink(link.correspondence, Type.lensLink, Modifier.semantics { heading() }, onCorrespondence)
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
