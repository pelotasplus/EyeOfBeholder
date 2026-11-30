package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What `cast` reads to tell whether a book is open and a spell was spent. */
class CastingTest {

    private fun seen(json: String): JsonObject = Games.json.parseToJsonElement(json).jsonObject

    @Test
    fun `the open book is named by its owner`() {
        assertEquals(5, openBookOf(seen("""{"book":{"champion":5,"tab":4,"lines":[],"resting":true}}""")))
    }

    @Test
    fun `no book open is none`() {
        assertNull(openBookOf(seen("""{"party":[]}""")))
    }

    @Test
    fun `a casting is counted off the ready spells whatever their case`() {
        val wolfspirit = seen("""{"spells":["Hold Person","Slay Living","hold person"]}""")

        assertEquals(2, readyCopies(wolfspirit, "Hold Person"))
        assertEquals(1, readyCopies(wolfspirit, "slay living"))
        assertEquals(0, readyCopies(wolfspirit, "Fireball"))
    }
}
