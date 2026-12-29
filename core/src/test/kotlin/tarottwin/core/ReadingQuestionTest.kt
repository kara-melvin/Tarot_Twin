package tarottwin.core

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingQuestionTest : AuthoredContent() {
    private val question = "What am I ready to set down?\nAnd \"when\"?"

    @Test
    fun `a Reading has no Reading Question until the person writes one`() {
        val core = openCore()
        val reading = core.reading()
        assertEquals("", core.getReading(reading).question)

        val asked = core.writeQuestion(reading, question)

        assertEquals(question, asked.question)
        assertEquals(asked, core.getReading(reading))
    }

    @Test
    fun `the Reading Question is saved by itself shortly after it is written`() {
        val core = openCore()
        val reading = core.reading()

        core.writeQuestion(reading, question)

        waitUntil("the Reading Question is saved") { openCore().listReadings().any { it.question == question } }
    }

    private fun Core.reading(): String {
        val spread = createSpread().id
        addPosition(spread)
        return startReading(spread).id
    }
}
