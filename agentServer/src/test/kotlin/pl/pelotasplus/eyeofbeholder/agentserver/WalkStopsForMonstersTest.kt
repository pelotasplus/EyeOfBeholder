package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WalkStopsForMonstersTest {

    private fun seen(json: String): JsonObject = Games.json.parseToJsonElement(json).jsonObject

    private fun monster(looksLike: String) = """{"looksLike":"$looksLike","facing":"towards you","standing":"middle"}"""

    @Test
    fun `a look is matched whatever its case, and only whole`() {
        val dwarf = seen("""{"inSight":[{"ahead":1,"across":0,"monsters":[${monster("DWARF")}]}]}""")

        assertFalse(monsterToStopFor(dwarf, ahead = 2, past = setOf("dwarf")))
        assertTrue(monsterToStopFor(dwarf, ahead = 2, past = setOf("dwar")))
    }

    @Test
    fun `one at the party's shoulder, or another sharing a friendly one's square, stops a walk`() {
        val shoulder = seen("""{"inSight":[{"ahead":0,"across":1,"monsters":[${monster("spider")}]}]}""")
        val sharing = seen("""{"inSight":[{"ahead":1,"across":0,"monsters":[${monster("dwarf")},${monster("spider")}]}]}""")

        assertTrue(monsterToStopFor(shoulder, ahead = 2, past = emptySet()))
        assertTrue(monsterToStopFor(sharing, ahead = 2, past = setOf("dwarf")))
    }

    @Test
    fun `a monster within reach stops a walk`() {
        val near = seen("""{"inSight":[{"ahead":2,"across":1,"monsters":[${monster("spider")}]}]}""")

        assertTrue(monsterToStopFor(near, ahead = 2, past = emptySet()))
    }

    @Test
    fun `one further off than that does not`() {
        val far = seen("""{"inSight":[{"ahead":3,"across":0,"monsters":[${monster("spider")}]}]}""")

        assertFalse(monsterToStopFor(far, ahead = 2, past = emptySet()))
    }

    @Test
    fun `a look named as friendly is walked past, anything else beside it still stops the walk`() {
        val dwarves = seen("""{"inSight":[{"ahead":1,"across":0,"monsters":[${monster("dwarf")}]}]}""")
        val dwarfAndSpider = seen(
            """{"inSight":[
                {"ahead":1,"across":0,"monsters":[${monster("dwarf")}]},
                {"ahead":2,"across":-1,"monsters":[${monster("spider")}]}
            ]}""",
        )

        assertFalse(monsterToStopFor(dwarves, ahead = 2, past = setOf("dwarf")))
        assertTrue(monsterToStopFor(dwarfAndSpider, ahead = 2, past = setOf("dwarf")))
    }
}
