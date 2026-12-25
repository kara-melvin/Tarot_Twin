package tarottwin.core

/**
 * One of the deck's Cards. Its [id] is permanent, because saved Readings will refer to Cards by it.
 * Court Cards have no [number]. Its [lenses] are only those that apply to it, in the order they are read.
 */
data class Card(val id: String, val name: String, val arcana: Arcana, val number: Int?, val lenses: List<Lens>)

enum class Arcana { MAJOR, MINOR }

/** One kind of meaning through which a Card is read. */
sealed interface Lens {
    val name: String

    data class CoreMeaning(val upright: OrientationMeaning, val reversed: OrientationMeaning) : Lens {
        override val name get() = "Core Meaning"
    }

    /** Suit & Element, Numerology, Colors, Symbols or Astrology: what the Card shares with other Cards. */
    data class OfCorrespondences(override val name: String, val links: List<Link>) : Lens

    data class FoolsJourney(val text: String) : Lens {
        override val name get() = "Fool's Journey"
    }

    data class ReflectionQuestions(val questions: List<String>) : Lens {
        override val name get() = "Reflection Questions"
    }
}

/** A Card's traditional meaning in one Orientation. */
data class OrientationMeaning(val keywords: List<String>, val text: String)

/** A Card's link to a Correspondence, with the Card's own line on how it shows up there. */
data class Link(val correspondence: Correspondence, val onThisCard: String)

/** A meaning written once and shared by every Card that links to it. Its [id] is its kind and file name: "color/blue". */
data class Correspondence(val id: String, val kind: Kind, val name: String, val interpretation: String)

enum class Kind { NUMBER, COLOR, SYMBOL, SUIT, ELEMENT, PLANET, SIGN }
