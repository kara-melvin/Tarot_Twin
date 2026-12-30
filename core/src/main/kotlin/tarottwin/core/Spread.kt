package tarottwin.core

/**
 * A layout that the person designs once and reads with many times. Its [id] is permanent.
 * Its [positions] are in the order of their numbers, which run from 1 without gaps.
 * One that [isStarter] ships with the app: it can be copied, but not changed or deleted.
 */
data class Spread(
    val id: String,
    val name: String,
    val description: String,
    val positions: List<Position> = emptyList(),
    val isStarter: Boolean = false,
) {
    init {
        require(positions.map { it.number } == (1..positions.size).toList()) { "The Positions are not numbered from 1 without gaps" }
    }

    /** What to call it in a list. The person may not have named it yet. */
    val title: String get() = spreadTitle(name)

    /** Whether it has any Position to lay a Card in. */
    val canStartReading: Boolean get() = positions.isNotEmpty()
}

internal fun spreadTitle(name: String) = name.ifBlank { "Unnamed Spread" }
