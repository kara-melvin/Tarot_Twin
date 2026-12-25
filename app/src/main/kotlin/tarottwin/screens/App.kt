package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import tarottwin.core.Core

/** Everything inside the window. */
@Composable
fun App(core: Core, reduceMotion: Boolean) = CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
    Sky()
    Column {
        Menu()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // What the first row of Cards leaves above and below their sheets when nothing is scrolled.
            val tallestSheet = (maxHeight - 88.dp).coerceAtLeast(240.dp)
            // The margins are inside what scrolls. Outside it, they would cut off the light around the Cards.
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
                Cards(
                    core,
                    tallestSheet,
                    Modifier.widthIn(max = 1400.dp).fillMaxWidth().padding(start = 40.dp, top = 36.dp, end = 40.dp, bottom = 56.dp),
                )
            }
        }
    }
}

@Composable
private fun Menu() {
    BasicText("Tarot Twin", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), Type.menu)
    Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.onSkyRule))
}
