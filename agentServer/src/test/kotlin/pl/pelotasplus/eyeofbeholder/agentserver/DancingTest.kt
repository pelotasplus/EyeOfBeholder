package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

/** What `dance` does next, from observations shaped like the ones Dran's room gave. */
class DancingTest {

    private fun seen(json: String): JsonObject = Games.json.parseToJsonElement(json).jsonObject

    private val ready = """"party":[
        {"name":"STUMPY","hands":["Short sword","+1 Shield"],"conditions":[]},
        {"name":"PERICLES","hands":["talon","Shield"],"conditions":[]}
    ]"""

    @Test
    fun `one in front facing elsewhere is struck`() {
        val inFront = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":0,"monsters":[{"looksLike":"dran","facing":"to your left"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Strike, danceMove(inFront))
    }

    @Test
    fun `one in front facing the party is stepped away from, to a side with no wall`() {
        val facing = seen(
            """{"inSight":[
                {"ahead":0,"across":0,"left":"wall"},
                {"ahead":1,"across":0,"monsters":[{"looksLike":"dran","facing":"towards you"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Step("RIGHT"), danceMove(facing))
    }

    @Test
    fun `one at the shoulder is turned to`() {
        val shoulder = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":0,"across":-1,"monsters":[{"looksLike":"dran","facing":"to your right"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Turn("LEFT"), danceMove(shoulder))
    }

    @Test
    fun `one waiting on a diagonal is approached from the side it does not face`() {
        // Ahead-right, facing back down the party's own axis: stepping right
        // would put the party straight in front of it, stepping forward puts
        // it at the party's shoulder, facing past them.
        val diagonal = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":0},
                {"ahead":1,"across":1,"monsters":[{"looksLike":"dran","facing":"towards you"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Step("FORWARD"), danceMove(diagonal))
    }

    @Test
    fun `one with the party in line two squares off is stepped out of line`() {
        val inLine = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":0},
                {"ahead":2,"across":0,"monsters":[{"looksLike":"dran","facing":"towards you"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Step("LEFT"), danceMove(inLine))
    }

    @Test
    fun `an open doorway is not a way out of the line`() {
        val inLine = seen(
            """{"inSight":[
                {"ahead":0,"across":0,"left":"open door","right":"wall"},
                {"ahead":1,"across":0},
                {"ahead":2,"across":0,"monsters":[{"looksLike":"dran","facing":"towards you"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Hold,danceMove(inLine))
        assertEquals(DanceMove.Step("LEFT"), danceMove(inLine, throughDoors = true))
    }

    @Test
    fun `a step never lands outside the squares it is kept within`() {
        val inLine = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":0},
                {"ahead":2,"across":0,"monsters":[{"looksLike":"dran","facing":"towards you"}]}
            ],$ready}""",
        )

        assertEquals(DanceMove.Step("RIGHT"), danceMove(inLine) { _, across -> across >= 0 })
    }

    @Test
    fun `a front rank still recovering holds rather than wasting the opening`() {
        val recovering = seen(
            """{"inSight":[
                {"ahead":0,"across":0},
                {"ahead":1,"across":0,"monsters":[{"looksLike":"dran","facing":"away"}]}
            ],"party":[
                {"name":"STUMPY","hands":["Short sword (recovering, last: MISS)","+1 Shield"],"conditions":[]},
                {"name":"PERICLES","hands":["talon (recovering, last: 11)","Shield"],"conditions":[]}
            ]}""",
        )

        assertEquals(DanceMove.Hold, danceMove(recovering))
    }

    @Test
    fun `only this swing's numbers are reported`() {
        val after = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Short sword (recovering, last: 6)","+1 Shield"]},
                {"name":"PERICLES","hands":["talon (11)","Shield"]}
            ]}""",
        )

        assertEquals(listOf("PERICLES 11"), freshBlows(after))
    }

    @Test
    fun `a hand still showing the last round's result is not counted again`() {
        val before = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Short sword (recovering, last: 6)","+1 Shield"]},
                {"name":"PERICLES","hands":["talon","Shield"]}
            ]}""",
        )
        val after = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Short sword (recovering, last: 6)","+1 Shield"]},
                {"name":"PERICLES","hands":["talon (recovering, last: MISS)","Shield"]}
            ]}""",
        )

        assertEquals(listOf("PERICLES MISS"), blowsSince(before, after))
    }

    @Test
    fun `a hand whose recovery ended is not a new blow`() {
        val before = seen("""{"party":[{"name":"STUMPY","hands":["Short sword (recovering, last: 11)"]}]}""")
        val after = seen("""{"party":[{"name":"STUMPY","hands":["Short sword (last: 11)"]}]}""")

        assertEquals(emptyList(), blowsSince(before, after))
    }
}
