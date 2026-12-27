package tarottwin.core

/**
 * One of the deck's Cards. Its [id] is permanent, because saved Readings will refer to Cards by it.
 * Court Cards have no [number]. Its [lenses] are only those that apply to it, in the order they are read.
 */
data class Card(val id: String, val name: String, val arcana: Arcana, val number: Int?, val lenses: List<Lens>)

enum class Arcana { MAJOR, MINOR }

/** The eight Lenses, in the order they are read. The constants' names are permanent, because the collapsed Lenses are saved by them. */
enum class LensType(val title: String) {
    CORE_MEANING("Core Meaning"),
    SUIT_AND_ELEMENT("Suit & Element"),
    NUMEROLOGY("Numerology"),
    COLORS("Colors"),
    SYMBOLS("Symbols"),
    ASTROLOGY("Astrology"),
    FOOLS_JOURNEY("Fool's Journey"),
    REFLECTION_QUESTIONS("Reflection Questions"),
}

/** What a Card shows through one of the eight Lenses. */
sealed interface Lens {
    val type: LensType

    data class CoreMeaning(val upright: OrientationMeaning, val reversed: OrientationMeaning) : Lens {
        override val type get() = LensType.CORE_MEANING
    }

    /** Suit & Element, Numerology, Colors, Symbols or Astrology: what the Card shares with other Cards. */
    data class OfCorrespondences(override val type: LensType, val links: List<Link>) : Lens

    data class FoolsJourney(val text: String) : Lens {
        override val type get() = LensType.FOOLS_JOURNEY
    }

    data class ReflectionQuestions(val questions: List<String>) : Lens {
        override val type get() = LensType.REFLECTION_QUESTIONS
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

enum class CorrespondenceKind { NUMBER, COLOR, SYMBOL, SUIT, ELEMENT, PLANET, SIGN }
