package tarottwin.core

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class SpreadsTest : AuthoredContent() {
    @Test
    fun `a Spread is exactly as it was left when the app is opened again`() {
        val core = openCore()
        val id = core.createSpread().id
        core.renameSpread(id, "Été: \"What now?\" 🌙")
        core.describeSpread(id, "For the turn of a season.\n\n  Three Cards, \\ left to right. ")
        core.save()

        val reopened = openCore().getSpread(id)

        assertEquals("Été: \"What now?\" 🌙", reopened.name)
        assertEquals("For the turn of a season.\n\n  Three Cards, \\ left to right. ", reopened.description)
    }

    @Test
    fun `there are no Spreads at first`() {
        assertEquals(emptyList(), openCore().listSpreads())
    }

    @Test
    fun `Spreads are listed by name, whatever its capitals, before and after the app is opened again`() {
        val core = openCore()
        for (name in listOf("three Card", "One Card", "Year Ahead")) core.renameSpread(core.createSpread().id, name)
        assertEquals(listOf("One Card", "three Card", "Year Ahead"), core.listSpreads().map { it.title })

        core.save()

        assertEquals(listOf("One Card", "three Card", "Year Ahead"), savedSpreads())
    }

    @Test
    fun `a Spread without a name still has something to be listed by`() {
        val core = openCore()
        val id = core.createSpread().id
        assertEquals("Unnamed Spread", core.getSpread(id).title)

        core.renameSpread(id, "  ")

        assertEquals("Unnamed Spread", core.getSpread(id).title)
        assertEquals("  ", core.getSpread(id).name)
    }

    @Test
    fun `asking for a Spread that does not exist says which one`() {
        val failure = assertFailsWith<IllegalArgumentException> { openCore().getSpread("lost") }

        assertEquals("There is no Spread \"lost\"", failure.message)
    }

    @Test
    fun `a change is saved by itself shortly after it is made`() {
        val core = openCore()
        core.renameSpread(core.createSpread().id, "Year Ahead")

        waitUntil("the change is saved") { savedSpreads() == listOf("Year Ahead") }
    }

    @Test
    fun `changes do not wait for the disk, and closing the app saves those still waiting`() {
        val core = openCore(saveDelay = 1.hours)
        core.renameSpread(core.createSpread().id, "Year Ahead")
        assertEquals(emptyList(), savedSpreads())

        core.save()

        assertEquals(listOf("Year Ahead"), savedSpreads())
    }

    @Test
    fun `a change that cannot be saved is reported on closing, kept, and saved once that is possible again`() {
        val core = openCore()
        data.toFile().deleteRecursively()
        core.renameSpread(core.createSpread().id, "Year Ahead")

        assertFailsWith<IOException> { core.save() }
        assertEquals(listOf("Year Ahead"), core.listSpreads().map { it.title })

        data.resolve("spreads").createDirectories()
        waitUntil("the change is saved after all") { savedSpreads() == listOf("Year Ahead") }
    }

    @Test
    fun `a Spread that cannot be saved does not keep the others from being saved`() {
        val core = openCore()
        val stuck = core.createSpread().id
        core.save()
        // A folder in its place, which cannot be replaced by a file.
        savedDocument(stuck).deleteExisting()
        savedDocument(stuck).resolve("in the way").createDirectories()

        core.renameSpread(stuck, "One Card")
        core.renameSpread(core.createSpread().id, "Year Ahead")

        assertFailsWith<IOException> { core.save() }
        assertEquals(listOf("Year Ahead"), savedSpreads())
    }

    @Test
    fun `a name is kept on one line`() {
        val core = openCore()
        val id = core.createSpread().id

        core.renameSpread(id, "Year\nAhead\r\n2027")

        assertEquals("Year Ahead 2027", core.getSpread(id).name)
    }

    /** Saved Spreads must open for ever, so the texts in the next three tests may only be added to, never changed. */
    @Test
    fun `a Spread in format 1, which had no Positions, opens`() {
        savedDocument("year").writeText("""{"format":1,"name":"Year Ahead","description":"Twelve Cards.\nOne a month."}""")

        assertEquals(listOf(Spread("year", "Year Ahead", "Twelve Cards.\nOne a month.", emptyList())), openCore().listSpreads())
    }

    @Test
    fun `a Spread in format 2, whose Positions were all upright, opens`() {
        val saved = """{"format":2,"name":"Two Paths","description":"","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650},{"name":"","meaning":"","x":84,"y":1148}]}"""
        savedDocument("paths").writeText(saved)

        val positions = listOf(Position(1, "Stay", "What \"no\" asks.\nOf me.", 700, 650, rotation = 0), Position(2, "", "", 84, 1148, rotation = 0))
        assertEquals(listOf(Spread("paths", "Two Paths", "", positions)), openCore().listSpreads())
    }

    @Test
    fun `a Spread in format 3 opens, and is what the app writes`() {
        val saved = """{"format":3,"name":"Two Paths","description":"","positions":[{"name":"Stay","meaning":"What \"no\" asks.\nOf me.","x":700,"y":650,"rotation":0},{"name":"","meaning":"","x":152,"y":1216,"rotation":270}]}"""
        savedDocument("paths").writeText(saved)

        val core = openCore()
        val positions = listOf(Position(1, "Stay", "What \"no\" asks.\nOf me.", 700, 650, rotation = 0), Position(2, "", "", 152, 1216, rotation = 270))
        assertEquals(listOf(Spread("paths", "Two Paths", "", positions)), core.listSpreads())

        core.describeSpread("paths", "Where two roads part.")
        core.describeSpread("paths", "")
        core.save()
        assertEquals(saved, savedDocument("paths").readText())
    }

    @Test
    fun `a saved Position that lies off the canvas is brought back onto it`() {
        savedDocument("lost").writeText("""{"format":2,"name":"","description":"","positions":[{"name":"","meaning":"","x":-900,"y":99999}]}""")

        assertEquals(listOf(Position(1, "", "", 84, 1148)), openCore().getSpread("lost").positions)
    }

    @Test
    fun `a Spread from a newer version of the app is reported and left as it is, and the others open`() {
        val newer = """{"format":4,"title":{"text":"Year Ahead"}}"""
        savedDocument("newer").writeText(newer)
        savedDocument("one").writeText("""{"format":1,"name":"One Card","description":""}""")

        val core = openCore()

        assertEquals(listOf("One Card"), core.listSpreads().map { it.title })
        assertEquals(listOf("A Spread was saved by a newer version of Tarot Twin, so this version cannot open it. (newer.json)"), core.unopenedSpreads)
        core.save()
        assertEquals(newer, savedDocument("newer").readText())
    }

    @Test
    fun `a damaged Spread is reported and left as it is, and the others open`() {
        val damaged = listOf(
            "", "{\"format\":1,\"na", "[]", "{}", """{"format":1}""", """{"format":1,"name":["a"],"description":""}""", """{"format":1,"name":null,"description":""}""",
            """{"format":2,"name":"","description":""}""",
            """{"format":2,"name":"","description":"","positions":[7]}""",
            """{"format":2,"name":"","description":"","positions":[{"name":"","meaning":"","x":1}]}""",
            """{"format":2,"name":"","description":"","positions":[{"name":"","meaning":"","x":"1","y":1}]}""",
            """{"format":3,"name":"","description":"","positions":[{"name":"","meaning":"","x":1,"y":1}]}""",
        )
        savedDocument("one").writeText("""{"format":1,"name":"One Card","description":""}""")
        for (text in damaged) {
            savedDocument("damaged").writeText(text)

            val core = openCore()

            assertEquals(listOf("One Card"), core.listSpreads().map { it.title }, text)
            assertEquals(listOf("A saved Spread is damaged or cannot be read. (damaged.json)"), core.unopenedSpreads, text)
            assertEquals(text, savedDocument("damaged").readText())
        }
    }

    /** Kills an app that is saving over and over, at a different moment each time. */
    @Test
    fun `a crash during a save leaves the Spread as it was before or after that save`() {
        val id = openCore().run { createSpread().id.also { save() } }
        for (crash in 1..6) {
            val app = ProcessBuilder(
                "${System.getProperty("java.home")}/bin/java", "-cp", System.getProperty("java.class.path"),
                "tarottwin.core.SaveForeverKt", data.toString(), id,
            ).redirectError(ProcessBuilder.Redirect.INHERIT).start()
            assertEquals("saving", app.inputReader().readLine())
            Thread.sleep(100L + 37 * crash)
            app.destroyForcibly().waitFor(10, TimeUnit.SECONDS)

            val description = openCore().getSpread(id).description
            assertEquals(LONG, description.length, "crash $crash left half a Spread")
            assertEquals(1, description.toSet().size, "crash $crash mixed two saves")
            assertEquals(1, openCore().listSpreads().size)
        }
    }

    private fun savedDocument(id: String) = data.resolve("spreads").createDirectories().resolve("$id.json")

    /** What the app would show if it were opened now. */
    private fun savedSpreads() = openCore().listSpreads().map { it.title }

    private fun waitUntil(what: String, isSo: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!isSo()) {
            assertTrue(System.nanoTime() < end, "Waited 10 seconds, but not so: $what")
            Thread.sleep(20)
        }
    }
}
