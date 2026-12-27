package tarottwin.core

import java.time.LocalDateTime

/**
 * One sitting with the cards. Its [id] is permanent. [spreadName] and [positions] are its own copy of what the
 * Spread was when the Reading was started, so nothing that happens to the Spread afterwards changes them.
 * [started] is by the clock on the person's wall.
 */
data class Reading(val id: String, val started: LocalDateTime, val spreadName: String, val positions: List<Position>) {
    /** What to call the Spread it was started from, which the person may not have named. */
    val spreadTitle: String get() = spreadTitle(spreadName)
}
