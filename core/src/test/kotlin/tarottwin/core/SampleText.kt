package tarottwin.core

// Whole, valid content files. A test about broken content changes one part of one of them.

val theStar = """
    ---
    name: The Star
    arcana: major
    number: 17
    keywords:
      upright: [hope, renewal, quiet trust]
      reversed: [doubt, dimmed hope, guardedness]
    ---

    ## Upright

    This card invites you to notice where calm has returned.

    ## Reversed

    Reversed, this card invites you to ask
    what has made hope feel far away.

    ## Numerology

    - number/8: One and seven make eight.

    ## Colors

    - color/blue: The clear night sky
      gives the scene its stillness.
    - color/yellow: The great star is golden.

    ## Symbols

    - symbol/water: She pours it out on land and pool alike.

    ## Astrology

    - sign/aquarius: The water bearer kneels at the pool.

    ## Fool's Journey

    After the Tower falls, the Fool
    rests under an open sky.

    ## Reflection Questions

    - What are you ready to pour yourself
      into again?
    - Where has calm returned?
""".trimIndent()

val eightOfCups = """
    ---
    name: Eight of Cups
    arcana: minor
    number: 8
    keywords:
      upright: [leaving, searching, honest endings]
      reversed: [lingering, returning, unfinished leaving]
    ---

    ## Upright

    This card invites you to consider what you have outgrown.

    ## Reversed

    This card invites you to ask what a clean goodbye would need.

    ## Suit & Element

    - suit/cups: Eight cups stand stacked, and none is broken.
    - element/water: A stream runs beside the path.

    ## Numerology

    - number/8: The stack is nearly whole.

    ## Astrology

    - planet/saturn: Saturn asks what is worth the effort.

    ## Reflection Questions

    - What are you walking away from?
""".trimIndent()

val queenOfWands = """
    ---
    name: Queen of Wands
    arcana: minor
    keywords:
      upright: [warmth, confidence, wholeheartedness]
      reversed: [self-doubt, burnout, hidden spark]
    ---

    ## Upright

    This card invites you to notice where you feel most yourself.

    ## Reversed

    This card invites you to ask where you have dimmed yourself.

    ## Suit & Element

    - suit/wands: Her wand is in leaf.
    - element/fire: Hers is the fire of a hearth.

    ## Reflection Questions

    - Who feels your warmth?
""".trimIndent()

/** Every Correspondence that the Cards above link to, by its id. */
val correspondences = mapOf(
    "number/8" to correspondence("Eight", "Eight asks where your strength goes."),
    "color/blue" to correspondence("Blue", "Blue asks what lies\nbeneath the surface."),
    "color/yellow" to correspondence("Yellow", "Yellow asks what is coming to light."),
    "symbol/water" to correspondence("Water", "Water stands for what moves in you."),
    "suit/cups" to correspondence("Cups", "Cups ask what you feel."),
    "suit/wands" to correspondence("Wands", "Wands ask what you want to begin."),
    "element/fire" to correspondence("Fire", "Fire asks what needs tending."),
    "element/water" to correspondence("Water", "Water takes the shape of what holds it."),
    "planet/saturn" to correspondence("Saturn", "Saturn asks what you can carry."),
    "sign/aquarius" to correspondence("Aquarius", "Aquarius asks what you give to everyone."),
)

fun correspondence(name: String, interpretation: String) = "---\nname: $name\n---\n\n$interpretation\n"
