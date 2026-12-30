package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tarottwin.core.inWords
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

private const val DAYS = 7
private val daySize = 40.dp

/** Narrower than a day, so that the longest month fits between them. */
private val turnWidth = 30.dp
private val monthAndYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** A small paper calendar that opens at the [chosen] date. It stays open until a day or the × is clicked. */
@Composable
fun DateSheet(chosen: LocalDate, modifier: Modifier = Modifier, onChosen: (LocalDate) -> Unit, onClosed: () -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(chosen)) }
    // Sunday in Canada and Monday in France, for example.
    val firstDay = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }

    // Clicks on the paper stop here and do not reach what lies underneath.
    Box(modifier.paper().pointerInput(Unit) { }.semantics { isTraversalGroup = true }) {
        Column(Modifier.padding(start = 24.dp, top = 18.dp, end = 24.dp, bottom = 24.dp)) {
            BasicText("Date", Modifier.padding(bottom = 10.dp), Type.fieldName)
            Row(Modifier.width(daySize * DAYS), verticalAlignment = Alignment.CenterVertically) {
                TurnButton("«", "Previous year") { month = month.minusYears(1) }
                TurnButton("‹", "Previous month") { month = month.minusMonths(1) }
                BasicText(monthAndYear.format(month), Modifier.weight(1f).semantics { heading() }, Type.body.copy(textAlign = TextAlign.Center), maxLines = 1)
                TurnButton("›", "Next month") { month = month.plusMonths(1) }
                TurnButton("»", "Next year") { month = month.plusYears(1) }
            }
            // The days say what they are themselves.
            Row(Modifier.clearAndSetSemantics { }) {
                for (day in 0L until DAYS) Box(Modifier.size(daySize), Alignment.Center) {
                    BasicText(firstDay.plus(day).getDisplayName(TextStyle.SHORT, Locale.ENGLISH), style = Type.calendarWeekday)
                }
            }
            val firstOfMonth = month.atDay(1)
            val firstShown = firstOfMonth.minusDays(((firstOfMonth.dayOfWeek.value - firstDay.value + DAYS) % DAYS).toLong())
            val weeks = (ChronoUnit.DAYS.between(firstShown, month.atEndOfMonth()) / DAYS + 1)
            for (week in 0 until weeks) Row {
                for (day in 0 until DAYS) {
                    val date = firstShown.plusDays(week * DAYS + day)
                    if (YearMonth.from(date) == month) Day(date, date == chosen) { onChosen(date) } else Spacer(Modifier.size(daySize))
                }
            }
        }
        CloseButton(Modifier.align(Alignment.TopEnd).padding(4.dp), onClosed)
    }
}

@Composable
private fun Day(date: LocalDate, chosen: Boolean, onClick: () -> Unit) =
    CalendarButton("${date.dayOfMonth}", date.inWords, Modifier.size(daySize).semantics { selected = chosen }, if (chosen) Colors.ink else Color.Transparent, onClick)

@Composable
private fun TurnButton(face: String, name: String, onClick: () -> Unit) = CalendarButton(face, name, Modifier.size(turnWidth, daySize), Color.Transparent, onClick)

/** A place in the calendar that shows its [face], and that a screen reader calls [name]. */
@Composable
private fun CalendarButton(face: String, name: String, modifier: Modifier, edge: Color, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier
            .background(if (interactions.isPointedAt()) Colors.paperHover else Color.Transparent, paperShape)
            .border(1.dp, edge, paperShape)
            .button(name, interactions, onClick),
        Alignment.Center,
    ) {
        BasicText(face, Modifier.clearAndSetSemantics { }, Type.button)
    }
}
