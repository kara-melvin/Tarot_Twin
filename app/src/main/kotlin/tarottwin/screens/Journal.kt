package tarottwin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tarottwin.core.Core
import tarottwin.core.Reading

/** Wide enough for the longest date. */
private val dateWidth = 164.dp

/** Every past Reading, a line each, the newest first, or only those in which the person finds what they search for. */
@Composable
fun Journal(core: Core, onOpen: (id: String) -> Unit, onNew: () -> Unit) {
    var search by remember { mutableStateOf("") }
    var readings by remember { mutableStateOf(core.listReadings()) }
    // The Reading that the person may be about to delete.
    var deleting by remember { mutableStateOf<String?>(null) }
    val justDeleted = remember { JustDeleted() }
    val isEmpty = remember(readings) { core.listReadings().isEmpty() }

    Ledger("Journal", widest = wideLedger, button = { GoldButton("New Reading", onNew) }) {
        if (!isEmpty) {
            val onSearch = { text: String ->
                search = text
                readings = core.findReadings(text)
                deleting = null
            }
            RuledField("Find a Reading", search, onSearch, Modifier.padding(bottom = 28.dp), singleLine = true)
        }
        if (isEmpty && core.unopenedReadings.isEmpty()) LedgerNote("You have no Readings yet.")
        if (!isEmpty && readings.isEmpty()) LedgerNote("No Reading has this in its name, its Reading Question or its Notes.")
        DeletableLines(justDeleted) {
            for (reading in readings) key(reading.id) {
                if (reading.id == deleting) {
                    DeletingLine(reading.title, "This cannot be undone.", onKept = { deleting = null }) {
                        core.deleteReading(reading.id)
                        justDeleted.begin()
                        readings = core.findReadings(search)
                        deleting = null
                    }
                } else {
                    ReadingLine(reading, onOpen = { onOpen(reading.id) }, onDelete = { deleting = reading.id })
                }
            }
        }
        for (problem in core.unopenedReadings) LedgerNote(problem)
    }
}

/** The date, the name and the Spread of a Reading, and a small button to delete it. */
@Composable
private fun ReadingLine(reading: Reading, onOpen: () -> Unit, onDelete: () -> Unit) {
    // Its default name already says the rest.
    val name = if (reading.name.isBlank()) reading.title else "${reading.title}, ${reading.day}, ${reading.spreadTitle}"
    PaperRule()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).ledgerButton(name, onClick = onOpen), Arrangement.spacedBy(16.dp)) {
            BasicText(reading.day, Modifier.width(dateWidth), Type.bodySecondary, maxLines = 1)
            BasicText(reading.title, Modifier.weight(3f), Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(reading.spreadTitle, Modifier.weight(2f), Type.bodySecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        PaperButton("Delete", name = "Delete ${reading.title}", onClick = onDelete)
    }
}

/** Where the person chooses the Spread for a new Reading, which begins at once. */
@Composable
fun NewReading(core: Core, onStarted: (id: String) -> Unit) {
    val spreads = remember { core.listSpreads() }
    Ledger("Choose a Spread", widest = wideLedger) {
        for (spread in spreads) {
            SpreadLine(spread, problem = if (spread.canStartReading) null else "It has no Positions yet.", onClick = { onStarted(core.startReading(spread.id).id) })
        }
        for (problem in core.unopenedSpreads) LedgerNote(problem)
    }
}
