package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
 * window, its canvas, which is made to fit in [height] if it can. Every change goes straight to the Core, which saves it.
 */
@Composable
fun OpenSpread(core: Core, id: String, height: Dp, modifier: Modifier = Modifier) {
    var spread by remember { mutableStateOf(core.getSpread(id)) }
    var openNumber by remember { mutableStateOf<Int?>(null) }

    val paper = @Composable {
        Column(Modifier.width(paperWidth), Arrangement.spacedBy(28.dp)) {
            SpreadPaper(spread, onNamed = { spread = core.renameSpread(id, it) }, onDescribed = { spread = core.describeSpread(id, it) })
            GoldButton("Add Position") {
                spread = core.addPosition(id)
                openNumber = spread.positions.last().number
            }
        }
    }
    val canvas = @Composable { scale: CanvasScale ->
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
                        onExplained = { spread = core.explainPosition(id, position.number, it) },
                        onClosed = { openNumber = null },
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier) {
        val width = maxWidth
        val beside = width - paperWidth - gap
        if (beside >= narrowestCanvas) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                paper()
                Box(Modifier.weight(1f), Alignment.TopCenter) { canvas(CanvasScale.toFit(beside, height)) }
            }
        } else {
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap), Alignment.CenterHorizontally) {
                paper()
                canvas(CanvasScale.toFit(width, height))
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
