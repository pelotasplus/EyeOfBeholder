package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
    fun `a result shown while the hand recovers is read as the result`() {
        val before = seen("""{"party":[{"name":"PERICLES","hands":["talon","Shield"]}]}""")
        val after = seen("""{"party":[{"name":"PERICLES","hands":["talon (11, recovering)","Shield"]}]}""")

        assertEquals(listOf("PERICLES 11"), freshBlows(after))
        assertEquals(listOf("PERICLES 11"), blowsSince(before, after))
    }

    @Test
    fun `a result still showing from before the strike is not a new blow`() {
        val before = seen("""{"party":[{"name":"PERICLES","hands":["talon (11, recovering)","sword"]}]}""")
        val after = seen("""{"party":[{"name":"PERICLES","hands":["talon (11, recovering)","sword (MISS, recovering)"]}]}""")

        assertEquals(listOf("PERICLES MISS"), blowsSince(before, after))
    }

    @Test
    fun `a front rank showing results while it recovers is not ready`() {
        val after = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Short sword (8, recovering)","Shield"]},
                {"name":"PERICLES","hands":["talon (CAN'T REACH, recovering)","Shield"]}
            ]}""",
        )

        assertFalse(frontRankReady(after))
    }

    @Test
    fun `a result that gives way to its last is not a new blow`() {
        val before = seen("""{"party":[{"name":"PERICLES","hands":["talon (11, recovering)"]}]}""")
        val after = seen("""{"party":[{"name":"PERICLES","hands":["talon (recovering, last: 11)"]}]}""")

        assertEquals(emptyList(), blowsSince(before, after))
    }

    @Test
    fun `a hand whose recovery ended is not a new blow`() {
        val before = seen("""{"party":[{"name":"STUMPY","hands":["Short sword (recovering, last: 11)"]}]}""")
        val after = seen("""{"party":[{"name":"STUMPY","hands":["Short sword (last: 11)"]}]}""")

        assertEquals(emptyList(), blowsSince(before, after))
    }

    @Test
    fun `a front-rank hand that held something and did not go is named, a shield or an empty hand is not`() {
        val before = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Axe","Guinsoo"],"conditions":[]},
                {"name":"PERICLES","hands":["empty","+1 Shield"],"conditions":[]},
                {"name":"LAURANN","hands":["Dagger","Spellbook"],"conditions":[]}
            ]}""",
        )
        val after = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Axe (recovering, last: 7)","Guinsoo"],"conditions":[]},
                {"name":"PERICLES","hands":["empty","+1 Shield"],"conditions":[]},
                {"name":"LAURANN","hands":["Dagger","Spellbook"],"conditions":[]}
            ]}""",
        )

        assertEquals(listOf("STUMPY's Guinsoo"), handsThatStayedStill(before, after))
    }

    @Test
    fun `a hand already recovering before the strike, or of a champion who is down, is not named`() {
        val before = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Axe (recovering)","Guinsoo"],"conditions":["down"]},
                {"name":"PERICLES","hands":["Long sword (recovering)","empty"],"conditions":[]}
            ]}""",
        )
        val after = seen(
            """{"party":[
                {"name":"STUMPY","hands":["Axe","Guinsoo"],"conditions":["down"]},
                {"name":"PERICLES","hands":["Long sword","empty"],"conditions":[]}
            ]}""",
        )

        assertEquals(emptyList(), handsThatStayedStill(before, after))
    }

    @Test
    fun `a hand still telling an older blow that did not go is named by what it holds`() {
        val before = seen("""{"party":[{"name":"STUMPY","hands":["Axe (last: 4)","Guinsoo (last: 7)"],"conditions":[]}]}""")
        val after = seen("""{"party":[{"name":"STUMPY","hands":["Axe (6)","Guinsoo (last: 7)"],"conditions":[]}]}""")

        assertEquals(listOf("STUMPY's Guinsoo"), handsThatStayedStill(before, after))
    }

    @Test
    fun `a hand showing its report before the strike was not ready`() {
        val before = seen("""{"party":[{"name":"STUMPY","hands":["Axe (CAN'T REACH)","empty"],"conditions":[]}]}""")
        val after = seen("""{"party":[{"name":"STUMPY","hands":["Axe (last: CAN'T REACH)","empty"],"conditions":[]}]}""")

        assertEquals(emptyList(), handsThatStayedStill(before, after))
    }

    @Test
    fun `with nothing seen before, an idle hand is taken as ready`() {
        val after = seen("""{"party":[{"name":"STUMPY","hands":["Axe (7)","Dart"],"conditions":[]}]}""")

        assertEquals(listOf("STUMPY's Dart"), handsThatStayedStill(null, after))
    }

    @Test
    fun `a ready bow, sling or dart in the back rank is fired, an arrow or a sword is not`() {
        val party = seen(
            """{"party":[
                {"slot":0,"name":"STUMPY","hands":["Bow","Axe"],"conditions":[]},
                {"slot":1,"name":"PERICLES","hands":["Long sword","Shield"],"conditions":[]},
                {"slot":2,"name":"LAURANN","hands":["Dart (last: 3)","Spellbook"],"conditions":["poisoned"]},
                {"slot":3,"name":"TAGHOR","hands":["Sling (recovering)","+1 Bow (NO AMMO, recovering)"],"conditions":[]},
                {"slot":5,"name":"ANYA","hands":["Bow","Arrow"],"conditions":[]}
            ]}""",
        )

        assertEquals(
            listOf(MissileHand(2, "LAURANN", 0, "Dart"), MissileHand(5, "ANYA", 0, "Bow")),
            backRankMissileHands(party),
        )
    }

    @Test
    fun `a dagger is never thrown for the party, nor a stone dagger used`() {
        val party = seen(
            """{"party":[
                {"slot":2,"name":"LAURANN","hands":["+1 Dagger","Spellbook"],"conditions":[]},
                {"slot":3,"name":"TAGHOR","hands":["Stone dagger","Stone Dagger"],"conditions":[]}
            ]}""",
        )

        assertEquals(emptyList(), backRankMissileHands(party))
    }

    @Test
    fun `a back-rank champion who is down or held fires nothing`() {
        val party = seen(
            """{"party":[
                {"slot":4,"name":"KIRANA","hands":["Sling","empty"],"conditions":["down"]},
                {"slot":5,"name":"ANYA","hands":["Bow","Arrow"],"conditions":["paralysed"]}
            ]}""",
        )

        assertEquals(emptyList(), backRankMissileHands(party))
    }

    @Test
    fun `a monster anywhere in line ahead is worth a shot, one beside or none is not`() {
        fun line(vararg squares: String) = seen("""{"inSight":[${squares.joinToString()}]}""")

        assertTrue(monsterInLineAhead(line("""{"ahead":0,"across":0}""", """{"ahead":2,"across":0,"monsters":[{"looks":"kobold"}]}""")))
        assertFalse(monsterInLineAhead(line("""{"ahead":1,"across":-1,"monsters":[{"looks":"kobold"}]}""")))
        assertFalse(monsterInLineAhead(line("""{"ahead":1,"across":0,"monsters":[]}""")))
    }

    @Test
    fun `a hand that fired is told as loosed, not by the old result it still shows`() {
        val anya = MissileHand(5, "ANYA", 0, "Bow")
        val before = seen("""{"party":[{"slot":5,"name":"ANYA","hands":["Bow (last: NO AMMO)","Arrow"]}]}""")
        val after = seen("""{"party":[{"slot":5,"name":"ANYA","hands":["Bow (recovering, last: NO AMMO)","Arrow"]}]}""")

        assertEquals(emptyList(), blowsSince(before, after, fired = listOf(anya)))
        assertEquals(listOf("ANYA's Bow loosed"), shotsShown(listOf(anya), after))
    }

    @Test
    fun `a launcher with nothing to shoot says so, and is not told as loosed`() {
        val anya = MissileHand(5, "ANYA", 0, "Bow")
        val after = seen("""{"party":[{"slot":5,"name":"ANYA","hands":["Bow (NO AMMO, recovering)","empty"]}]}""")

        assertEquals(listOf("ANYA NO AMMO"), blowsSince(null, after, fired = listOf(anya)))
        assertEquals(emptyList(), shotsShown(listOf(anya), after))
        assertEquals(listOf(anya), emptiedLaunchers(listOf(anya), after))
    }

    @Test
    fun `a champion turned to stone, and books and holy symbols, are not named`() {
        val hands = """{"party":[
            {"name":"STUMPY","hands":["Long sword","Dart"],"conditions":["stone","held"]},
            {"name":"PERICLES","hands":["Paladin Holy Symbol","Spell Book"],"conditions":[]}
        ]}"""

        assertEquals(emptyList(), handsThatStayedStill(seen(hands), seen(hands)))
    }
}
