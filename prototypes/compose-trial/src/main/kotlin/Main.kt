import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import notes.NotesBox
import notes.NotesState
import notes.load
import notes.notesStyles
import notes.save
import java.awt.Dimension
import java.io.File


fun main() = notesApp()

@OptIn(FlowPreview::class)
fun notesApp() {
    val file = File(System.getProperty("tarot.notes") ?: "trial-data/notes.txt")
    val notes = NotesState(load(file), notesStyles)
    application {
        Window(
            onCloseRequest = { save(file, notes.writing); exitApplication() },
            state = rememberWindowState(size = DpSize(1360.dp, 900.dp)),
            title = "Tarot Twin (Compose trial)",
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(800, 600)
                window.background = java.awt.Color(0x17120F)
                snapshotFlow { notes.writing }.drop(1).debounce(500).collect { save(file, it) }
            }
            Screen(notes, withNotes = System.getProperty("tarot.cards-only") == null)
        }
    }
}

@Composable
fun Screen(notes: NotesState, withNotes: Boolean) {
    val cards = remember { loadCards() }
    Box(Modifier.fillMaxSize()) {
        Sky()
        Column {
            Menu()
            Row(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 1400.dp).fillMaxWidth()) {
                if (withNotes) {
                    NotesBox(
                        notes,
                        Modifier.weight(0.36f, fill = false).widthIn(max = 460.dp).fillMaxHeight().padding(start = 40.dp, top = 36.dp, bottom = 56.dp),
                    )
                }
                // The space around the Cards scrolls with them, so that their glow is not cut off.
                Box(Modifier.weight(0.64f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Stage(cards, Modifier.fillMaxWidth().padding(start = if (withNotes) 44.dp else 40.dp, top = 36.dp, end = 40.dp, bottom = 56.dp))
                }
            }
        }
    }
}

@Composable
private fun Menu() {
    BasicText(
        "Tarot Twin",
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        TextStyle(color = Colors.onSkySecondary, fontFamily = pixelify, fontSize = 14.sp, lineHeight = 22.4.sp, lineHeightStyle = reading().lineHeightStyle, letterSpacing = 0.02.em),
    )
    Box(Modifier.fillMaxWidth().height(1.dp).background(Colors.onSkyRule))
}
