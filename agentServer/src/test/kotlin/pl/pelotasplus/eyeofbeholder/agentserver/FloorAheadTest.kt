package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What `step_when_clear` watches: the floor of the square straight ahead. */
class FloorAheadTest {

    private fun seen(json: String): JsonObject = Games.json.parseToJsonElement(json).jsonObject

    @Test
    fun `the floor straight ahead is read, not the one beyond or beside it`() {
        val pits = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":-1,"floor":"picture 7"},
                {"ahead":1,"across":0,"floor":"picture 15"},
                {"ahead":2,"across":0,"floor":"picture 13"}
            ]}""",
        )

        assertEquals("picture 15", floorAhead(pits))
    }

    @Test
    fun `a walk stops before a picture on the floor unless told it is safe to walk over`() {
        val cutWeb = seen("""{"inSight":[{"ahead":1,"across":0,"floor":"picture 8"}]}""")
        val plate = seen("""{"inSight":[{"ahead":1,"across":0,"floor":"picture 9"}]}""")

        assertEquals("picture 8", floorToStopBefore(cutWeb, emptySet()))
        assertNull(floorToStopBefore(cutWeb, setOf("picture 8")))
        assertEquals("picture 9", floorToStopBefore(plate, setOf("picture 8")))
    }

    @Test
    fun `a step forward that went nowhere says what stands ahead`() {
        val web = seen("""{"inSight":[{"ahead":1,"across":0,"near":"wall with picture 7"}]}""")
        val open = seen("""{"inSight":[{"ahead":1,"across":0}]}""")

        assertEquals("\"forward\" went nowhere; ahead: wall with picture 7", wentNowhere("forward", web))
        assertEquals("\"forward\" went nowhere", wentNowhere("forward", open))
        assertEquals("\"strafe_left\" went nowhere", wentNowhere("strafe_left", web))
        assertEquals("\"Forward\" went nowhere; ahead: wall with picture 7", wentNowhere("Forward", web))
    }

    @Test
    fun `a step that went nowhere names a doorway with something in it, not an open door`() {
        fun ahead(near: String) = seen("""{"inSight":[{"ahead":1,"across":0,"near":"$near"}]}""")

        assertEquals(
            "\"forward\" went nowhere; ahead: doorway with picture 21",
            wentNowhere("forward", ahead("doorway with picture 21")),
        )
        assertEquals("\"forward\" went nowhere", wentNowhere("forward", ahead("open door")))
    }

    @Test
    fun `only a picture named exactly is walked over`() {
        val pit = seen("""{"inSight":[{"ahead":1,"across":0,"floor":"picture 15"}]}""")
        val bare = seen("""{"inSight":[{"ahead":1,"across":0}]}""")

        assertEquals("picture 15", floorToStopBefore(pit, setOf("picture 1")))
        assertNull(floorToStopBefore(bare, setOf("picture 8")))
    }

    @Test
    fun `a bare floor ahead is none`() {
        val bare = seen("""{"inSight":[{"ahead":1,"across":0},{"ahead":2,"across":0,"floor":"picture 15"}]}""")

        assertNull(floorAhead(bare))
    }

    @Test
    fun `a wall or a shut door ahead closes the way, an open door or a doorway does not`() {
        fun ahead(near: String) = seen("""{"inSight":[{"ahead":1,"across":0,"near":"$near"}]}""")

        assertEquals("wall", faceAhead(ahead("wall")))
        assertEquals("shut door with a button", faceAhead(ahead("shut door with a button")))
        assertNull(faceAhead(ahead("open door")))
        assertNull(faceAhead(ahead("doorway with picture 8")))
        assertNull(faceAhead(seen("""{"inSight":[{"ahead":1,"across":0}]}""")))
    }

    @Test
    fun `only a half-open door straight ahead is one still moving`() {
        fun seenAhead(near: String, across: Int = 0) = seen("""{"inSight":[{"ahead":1,"across":$across,"near":"$near"}]}""")

        assertTrue(doorMovingAhead(seenAhead("half-open door")))
        assertTrue(doorMovingAhead(seenAhead("half-open door with a button")))
        assertFalse(doorMovingAhead(seenAhead("open door")))
        assertFalse(doorMovingAhead(seenAhead("shut door with a button")))
        assertFalse(doorMovingAhead(seenAhead("stuck door")))
        assertFalse(doorMovingAhead(seen("""{"inSight":[{"ahead":2,"across":0,"near":"half-open door"}]}""")))
        assertFalse(doorMovingAhead(seen("""{"inSight":[{"ahead":1,"across":0}]}""")))
    }

    @Test
    fun `the square ahead is counted the way the party face`() {
        val party = seen("""{"at":{"x":2,"y":6},"facing":"SOUTH"}""")

        assertEquals(TheMap.Square(2, 6), squareOf(party))
        assertEquals(TheMap.Square(2, 7), aheadOf(party))
    }
}
