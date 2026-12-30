package tarottwin.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** What the gear leads to. [version] is null in an app that was not installed. */
@Composable
fun Settings(version: String?, starsStopped: Boolean, onStarsStopped: (Boolean) -> Unit) {
    Ledger("Settings") {
        SettingsPart("The sky") {
            TickBox("Stop the stars", starsStopped, onStarsStopped)
            if (LocalReduceMotion.current) {
                BasicText("Your computer is set to reduce motion, so the stars stand still either way.", style = Type.bodySecondary)
            }
        }
        SettingsPart("The artwork") {
            BasicText(
                "The pictures are the original Rider-Waite-Smith tarot deck of 1909, drawn by Pamela Colman Smith for Arthur Edward Waite. " +
                    "Holly Voley scanned them from an early printing for the Internet Sacred Text Archive, sacred-texts.com.",
                style = Type.body,
            )
        }
        SettingsPart("The app") {
            BasicText(if (version == null) "Not installed, but run from its source code" else "Version $version", style = Type.body)
        }
    }
}

@Composable
private fun SettingsPart(name: String, content: @Composable () -> Unit) {
    PaperRule()
    Column(Modifier.padding(top = 12.dp, bottom = 18.dp)) {
        BasicText(name, Modifier.semantics { heading() }, Type.fieldName)
        content()
    }
}
