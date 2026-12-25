package tarottwin.core

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.MILLISECONDS
import kotlin.time.Duration

/**
 * Saves what changes in the background, so that typing never waits for the disk. All that changes within
 * [delay] is saved together. The delay runs from the first change and not from the last, so that a person
 * who never pauses is saved too.
 */
internal class Autosave(delay: Duration, private val write: (Spread) -> Unit) {
    private val soon = CompletableFuture.delayedExecutor(delay.inWholeMilliseconds, MILLISECONDS)
    private val waiting = mutableMapOf<String, Spread>()
    private var planned = false

    fun add(spread: Spread) = synchronized(waiting) {
        waiting[spread.id] = spread
        plan()
    }

    /** Saves now whatever is waiting. What cannot be saved goes on waiting. */
    @Synchronized
    fun save() {
        for (spread in synchronized(waiting) { waiting.values.toList() }) {
            write(spread)
            // Unless it changed again in the meantime.
            synchronized(waiting) { waiting.remove(spread.id, spread) }
        }
    }

    private fun plan() {
        if (planned) return
        planned = true
        soon.execute {
            synchronized(waiting) { planned = false }
            try {
                save()
            } catch (_: IOException) {
                // The disk may be full, or another program may be holding the file. Try again.
                synchronized(waiting) { plan() }
            }
        }
    }
}
