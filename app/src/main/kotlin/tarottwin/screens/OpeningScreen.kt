package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** What the app opens on. It shows nothing personal, so that a glance at the screen reveals no Reading. */
@Composable
fun OpeningScreen(modifier: Modifier = Modifier, onNewReading: () -> Unit) {
    Column(modifier, Arrangement.spacedBy(32.dp), Alignment.CenterHorizontally) {
        BasicText("Tarot Twin", Modifier.semantics { heading() }, Type.appName)
        GoldButton("New Reading", onNewReading)
    }
}
