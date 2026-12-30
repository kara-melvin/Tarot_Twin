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
    val isEmpty = remember(readings) { core.listReadings().isEmpty() }

    Ledger("Journal", widest = 960.dp, button = { GoldButton("New Reading", onNew) }) {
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
        for (reading in readings) key(reading.id) {
            if (reading.id == deleting) {
                DeletingLine(reading, onKept = { deleting = null }) {
                    core.deleteReading(reading.id)
                    readings = core.findReadings(search)
                    deleting = null
                }
            } else {
                ReadingLine(reading, onOpen = { onOpen(reading.id) }, onDelete = { deleting = reading.id })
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
        PaperButton("Delete", spoken = "Delete ${reading.title}", onClick = onDelete)
    }
}

/** What stands in place of a Reading's line until the person says whether to delete it. */
@Composable
private fun DeletingLine(reading: Reading, onKept: () -> Unit, onDeleted: () -> Unit) {
    PaperRule()
    Row(Modifier.padding(start = 8.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BasicText("Delete “${reading.title}”? This cannot be undone.", Modifier.weight(1f), Type.body)
        PaperButton("Delete it", onClick = onDeleted)
        // This one is where the Delete button was, so that a double click deletes nothing.
        PaperButton("Keep it", onClick = onKept)
    }
}

/** Where the person chooses the Spread for a new Reading, which begins at once. */
@Composable
fun NewReading(core: Core, onStarted: (id: String) -> Unit) {
    val spreads = remember { core.listSpreads() }
    Ledger("Choose a Spread") {
        if (spreads.isEmpty() && core.unopenedSpreads.isEmpty()) LedgerNote("You have no Spreads yet. Make one under Spreads, and then come back.")
        for (spread in spreads) {
            if (spread.canStartReading) {
                LedgerLine(spread.title, spread.description) { onStarted(core.startReading(spread.id).id) }
            } else {
                val reason = "It has no Positions yet."
                LedgerLine(spread.title, reason, name = "${spread.title}. $reason", enabled = false) { }
            }
        }
        for (problem in core.unopenedSpreads) LedgerNote(problem)
    }
}
