package tarottwin.core

/** Between the edges of two Cards that lie side by side. */
private const val GAP = 44
private const val BESIDE = Canvas.CARD_WIDTH + GAP

private const val CENTER_X = Canvas.WIDTH / 2
private const val CENTER_Y = Canvas.HEIGHT / 2

/**
 * The Spreads that ship with the app. They are never saved, so a new version of the app may change them:
 * a Reading and a copy each have a layout of their own. Like every text of the app, they invite and never predict (ADR-0003).
 */
internal val starterSpreads: List<Spread> = listOf(
    starter(
        "one-card", "One Card", "A single Card, for one question or a quiet moment.",
        Position(1, "Focus", "What is asking for your attention now.", CENTER_X, CENTER_Y),
    ),
    starter(
        "three-card", "Three Card", "Three Cards in a row, for seeing where you are as part of a longer story.",
        Position(1, "Past", "What led here, and what you still carry from it.", CENTER_X - BESIDE, CENTER_Y),
        Position(2, "Present", "Where you stand now, and what it is like to be there.", CENTER_X, CENTER_Y),
        Position(3, "Future", "What you are turning toward, and how you want to meet it.", CENTER_X + BESIDE, CENTER_Y),
    ),
    celticCross(),
)

/** A cross of six Cards, and beside it a staff of four that is laid from the bottom up. This is the order in which Waite lays them. */
private fun celticCross(): Spread {
    val cross = 555
    // The crossing Card reaches further to the sides than an upright one.
    val besideCross = (Canvas.CARD_HEIGHT + Canvas.CARD_WIDTH) / 2 + GAP
    val staff = 1125
    // Four Cards one above the other only just fit on the canvas.
    val onStaff = Canvas.CARD_HEIGHT + 16
    val lowest = CENTER_Y + onStaff * 3 / 2
    val aboveCross = Canvas.CARD_HEIGHT + 26
    return starter(
        "celtic-cross", "Celtic Cross", "Ten Cards, for looking at one situation from many sides.",
        Position(1, "The heart", "What this is about for you, as it is now.", cross, CENTER_Y),
        Position(2, "The crossing", "What stands in the way, or asks to be weighed against it.", cross, CENTER_Y, rotation = 90),
        Position(3, "The aim", "What you hope for here, or the best you can imagine.", cross, CENTER_Y - aboveCross),
        Position(4, "The root", "What lies underneath, and what all this grew from.", cross, CENTER_Y + aboveCross),
        Position(5, "Behind you", "What is passing, and what you could let go of.", cross - besideCross, CENTER_Y),
        Position(6, "Before you", "What is coming closer, and how you want to meet it.", cross + besideCross, CENTER_Y),
        Position(7, "Yourself", "How you see yourself in this, and the stance you take.", staff, lowest),
        Position(8, "Around you", "The people and places around you, and what they bring to this.", staff, lowest - onStaff),
        Position(9, "Hopes and fears", "What you wish for, what you dread, and where the two meet.", staff, lowest - onStaff * 2),
        Position(10, "Where this points", "The direction all of this has now, and what you think of it.", staff, lowest - onStaff * 3),
    )
}

private fun starter(id: String, name: String, description: String, vararg positions: Position) =
    Spread("starter-$id", name, description, positions.toList(), isStarter = true)
