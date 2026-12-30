package tarottwin.core

/**
 * One of the deck's Cards. Its [id] is permanent, because saved Readings will refer to Cards by it.
 * Court Cards have no [number]. Its [lenses] are only those that apply to it, in the order they are read.
 */
data class Card(val id: String, val name: String, val arcana: Arcana, val number: Int?, val lenses: List<Lens>) {
    /** Those of both Orientations. */
    internal val keywords: List<String>
        get() = lenses.filterIsInstance<Lens.CoreMeaning>().flatMap { it.upright.keywords + it.reversed.keywords }

    /** Those it links to, in the order they are read. One that is in two Lenses is there twice. */
    internal val correspondences: List<Correspondence>
        get() = lenses.filterIsInstance<Lens.OfCorrespondences>().flatMap { lens -> lens.links.map { it.correspondence } }
}

enum class Arcana { MAJOR, MINOR }

/** The seven Lenses, in the order they are read. The constants' names are permanent, because the collapsed Lenses are saved by them. */
enum class LensType(val title: String) {
    CORE_MEANING("Core Meaning"),
    SUIT_AND_ELEMENT("Suit & Element"),
    NUMEROLOGY("Numerology"),
    COLORS("Colors"),
    SYMBOLS("Symbols"),
    ASTROLOGY("Astrology"),
    FOOLS_JOURNEY("Fool's Journey"),
}

/** What a Card shows through one of the seven Lenses. */
sealed interface Lens {
    val type: LensType

    data class CoreMeaning(val upright: OrientationMeaning, val reversed: OrientationMeaning) : Lens {
        override val type get() = LensType.CORE_MEANING

        fun of(orientation: Orientation) = if (orientation == Orientation.UPRIGHT) upright else reversed
    }

    /** Suit & Element, Numerology, Colors, Symbols or Astrology: what the Card shares with other Cards. */
    data class OfCorrespondences(override val type: LensType, val links: List<Link>) : Lens

    data class FoolsJourney(val text: String) : Lens {
        override val type get() = LensType.FOOLS_JOURNEY
    }
}

/** Which way up a Card was pulled. The constants' names are permanent, because Readings are saved with them. */
enum class Orientation(val title: String) { UPRIGHT("Upright"), REVERSED("Reversed") }

/** A Card's traditional meaning in one Orientation. */
data class OrientationMeaning(val keywords: List<String>, val text: String)

/** A Card's link to a Correspondence, with the Card's own line on how it shows up there. */
data class Link(val correspondence: Correspondence, val onThisCard: String)

/** A meaning written once and shared by every Card that links to it. Its [id] is its kind and file name: "color/blue". */
data class Correspondence(val id: String, val kind: CorrespondenceKind, val name: String, val interpretation: String)

/** The kinds of Correspondence. Those of one kind are listed by name or, if it is [inDeckOrder], as they are first met in the deck. */
enum class CorrespondenceKind(val title: String, internal val inDeckOrder: Boolean = false) {
    NUMBER("Number", inDeckOrder = true),
    COLOR("Color"),
    SYMBOL("Symbol"),
    SUIT("Suit", inDeckOrder = true),
    ELEMENT("Element"),
    PLANET("Planet"),
    SIGN("Sign", inDeckOrder = true),
    ;

    /** What several of them are called. */
    val plural get() = "${title}s"
}
