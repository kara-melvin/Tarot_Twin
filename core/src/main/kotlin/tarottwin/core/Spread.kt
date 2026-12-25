package tarottwin.core

/** A layout that the person designs once and reads with many times. Its [id] is permanent. */
data class Spread(val id: String, val name: String, val description: String) {
    /** What to call it in a list. The person may not have named it yet. */
    val title: String get() = name.ifBlank { "Unnamed Spread" }
}
