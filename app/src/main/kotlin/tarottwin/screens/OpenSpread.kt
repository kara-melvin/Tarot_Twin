package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Spread

private val paperWidth = 380.dp
private val gap = 44.dp

/**
 * One Spread, open to be changed: its name and description on paper, and beside it, or below it in a narrow
 * window, its canvas, which is made to fit in [visibleHeight] if it can. Every change goes straight to the Core, which saves it.
 */
@Composable
fun OpenSpread(core: Core, id: String, visibleHeight: Dp, modifier: Modifier = Modifier) {
    var spread by remember { mutableStateOf(core.getSpread(id)) }
    var openNumber by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(modifier) {
        val width = maxWidth
        val beside = width - paperWidth - gap
        val canvasWidth = if (beside >= narrowestCanvas) beside else width
        val scale = CanvasScale.toFit(canvasWidth - 1.dp, visibleHeight)

        // The canvas moves below the paper by itself when it no longer fits beside it, so whoever is writing can write on.
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Arrangement.spacedBy(gap)) {
            Column(Modifier.width(paperWidth), Arrangement.spacedBy(28.dp)) {
                SpreadPaper(spread, onNamed = { spread = core.renameSpread(id, it) }, onDescribed = { spread = core.describeSpread(id, it) })
                GoldButton("Add Position") {
                    spread = core.addPosition(id)
                    openNumber = spread.positions.last().number
                }
            }
            // A little less than there is, or rounding to whole pixels could move it below too soon.
            Box(Modifier.width(canvasWidth - 1.dp), Alignment.TopCenter) {
                SpreadCanvas(
                    spread.positions,
                    scale,
                    openNumber,
                    onOpen = { openNumber = it },
                    onMoved = { number, x, y -> spread = core.movePosition(id, number, x, y) },
                ) {
                    spread.positions.find { it.number == openNumber }?.let { position ->
                        key(position.number) {
                            PositionSlip(
                                position,
                                scale,
                                onNamed = { spread = core.renamePosition(id, position.number, it) },
                                onMeaning = { spread = core.setPositionMeaning(id, position.number, it) },
                                onClosed = { openNumber = null },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpreadPaper(spread: Spread, onNamed: (String) -> Unit, onDescribed: (String) -> Unit) {
    val nameField = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (spread.name.isEmpty()) nameField.requestFocus() }

    RuledPaper {
        RuledField("Name", spread.name, onNamed, Modifier.padding(bottom = 18.dp).focusRequester(nameField), Type.writingLarge, singleLine = true)
        RuledField("Description", spread.description, onDescribed, lines = 5)
    }
}
