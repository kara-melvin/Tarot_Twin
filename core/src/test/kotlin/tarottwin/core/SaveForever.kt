package tarottwin.core

import kotlin.io.path.Path
import kotlin.time.Duration.Companion.milliseconds

/** Long enough that saving it takes a while. */
const val LONG = 4_000_000

/** An app of its own, for a test to kill: saves the Spread with the given id over and over, with a different long description each time. */
fun main(arguments: Array<String>) {
    val (data, id) = arguments
    val core = Core(Path(data), Content(emptyList()), saveDelay = 1.milliseconds)
    core.describeSpread(id, "a".repeat(LONG))
    core.save()
    println("saving")
    while (true) {
        for (letter in 'a'..'z') {
            core.describeSpread(id, "$letter".repeat(LONG))
            Thread.sleep(5)
        }
    }
}
