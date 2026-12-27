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
internal class Autosave(delay: Duration) {
    private val soon = CompletableFuture.delayedExecutor(delay.inWholeMilliseconds, MILLISECONDS)

    /** How to save each thing that changed, by its id. */
    private val waiting = mutableMapOf<String, () -> Unit>()
    private var planned = false

    /** Plans to save the thing with this [id] by calling [write], instead of whatever was still planned for it. */
    fun add(id: String, write: () -> Unit) = synchronized(waiting) {
        waiting[id] = write
        plan()
    }

    /** Saves now whatever is waiting. What cannot be saved goes on waiting, and does not keep the rest from being saved. */
    @Synchronized
    fun save() {
        var failure: IOException? = null
        for ((id, write) in synchronized(waiting) { waiting.toMap() }) {
            try {
                write()
            } catch (problem: IOException) {
                failure = failure ?: problem
                continue
            }
            // Unless it changed again in the meantime.
            synchronized(waiting) { waiting.remove(id, write) }
        }
        failure?.let { throw it }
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
