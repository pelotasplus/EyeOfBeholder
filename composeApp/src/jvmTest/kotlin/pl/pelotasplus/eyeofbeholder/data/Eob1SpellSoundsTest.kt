package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import kotlin.test.Test
import kotlin.test.assertEquals

class Eob1SpellSoundsTest {

    /**
     * The track each of the first game's spells plays, by its number on the
     * list, 0 for a silent one. Data, read off the game's spell records; a
     * number changed by eye has nothing else to catch it.
     */
    private val heard = listOf(
        92, 87, 95, 85, 0, 92, 88, 94, 0, 96, 0, 97, 98, 99, 100, 101, 94, 31, 102, 103, 89, 93, 0, 118, 101,
        91, 104, 107, 95, 110, 91, 99, 101, 111, 112, 97, 113, 91, 114, 105, 108, 115, 110, 116, 106, 108, 98,
        117, 104, 117, 117, 117,
    )

    @Test
    fun `every spell of the first game is heard as its own track`() {
        val wrong = heard.withIndex().mapNotNull { (at, track) ->
            val number = at + 1
            val spell = SpellList.EOB1.of(number) ?: return@mapNotNull "$number is no spell"
            val expected = track.takeIf { it > 0 }?.let(::TrackIndex)
            val actual = SpellList.EOB1.heardAs(spell)
            "$number $spell: $actual, not $expected".takeIf { actual != expected }
        }

        assertEquals(emptyList(), wrong)
    }
}
