package tarottwin.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tarottwin.core.Core
import tarottwin.core.Reading
import java.time.format.DateTimeFormatter
import java.util.Locale

private val wholeDate = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** The day of a Reading, such as "27 December 2026". */
val Reading.day: String get() = wholeDate.format(started)

/** Every past Reading, a line each, the newest first. */
@Composable
fun Journal(core: Core, onOpen: (id: String) -> Unit, onNew: () -> Unit) {
    val readings = remember { core.listReadings() }
    Ledger("Journal", button = { GoldButton("New Reading", onNew) }) {
        if (readings.isEmpty() && core.unopenedReadings.isEmpty()) LedgerNote("You have no Readings yet.")
        for (reading in readings) {
            LedgerLine(reading.spreadTitle, reading.day, name = "${reading.spreadTitle}, ${reading.day}") { onOpen(reading.id) }
        }
        for (problem in core.unopenedReadings) LedgerNote(problem)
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
