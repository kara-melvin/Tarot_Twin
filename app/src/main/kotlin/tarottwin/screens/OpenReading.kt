package tarottwin.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tarottwin.core.Core

private val underHeading = 28.dp

/** One Reading: its day and its Spread's name, and under them its layout, which is made to fit in [visibleHeight] if it can. */
@Composable
fun OpenReading(core: Core, id: String, visibleHeight: Dp, modifier: Modifier = Modifier) {
    val reading = remember { core.getReading(id) }
    val headingHeight = with(LocalDensity.current) { Type.dayOnSky.lineHeight.toDp() + Type.titleOnSky.lineHeight.toDp() } + underHeading

    BoxWithConstraints(modifier) {
        val scale = CanvasScale.toFit(maxWidth, visibleHeight - headingHeight)
        Column(Modifier.fillMaxWidth()) {
            BasicText(reading.day, style = Type.dayOnSky)
            BasicText(
                reading.spreadTitle, Modifier.padding(bottom = underHeading).semantics { heading() }, Type.titleOnSky,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            SpreadCanvas(reading.positions, scale, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
