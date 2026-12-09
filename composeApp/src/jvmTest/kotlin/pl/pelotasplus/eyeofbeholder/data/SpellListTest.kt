package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import kotlin.test.Test
import kotlin.test.assertEquals

/** The second game's list says what its spells always said of themselves. */
class SpellListTest {

    private val list = SpellList.EOB2

    @Test
    fun `every second-game spell keeps its number`() {
        Spell.entries.filter { it.asWritten >= 0 }.forEach {
            assertEquals(it.asWritten, list.indexOf(it), "$it")
            assertEquals(it, list.of(it.asWritten))
        }
    }

    @Test
    fun `the second game's lists are what its books always showed`() {
        assertEquals(
            listOf("Armor", "Burning Hands", "Detect Magic", "Magic Missile", "Shield"),
            list.of(Discipline.MAGE).take(5).map { list.menuNameOf(it) },
        )
        assertEquals("Bigby's Fist", list.menuNameOf(Spell.BIGBYS_CLENCHED_FIST))
        assertEquals("Cause Light Wnds", list.menuNameOf(Spell.CAUSE_LIGHT_WOUNDS))
        assertEquals("Turn undead", list.menuNameOf(Spell.TURN_UNDEAD))
        assertEquals(Spell.BLESS, list.spellNumbered(Discipline.CLERIC, 1))
        assertEquals(Discipline.CLERIC, list.disciplineOf(Spell.A_DEATH_SPELL))
    }

    @Test
    fun `the first game's own spells are not on the second game's list`() {
        listOf(Spell.READ_MAGIC, Spell.KNOCK, Spell.STINKING_CLOUD, Spell.FLAME_ARROW, Spell.STONESKIN, Spell.CLOUDKILL, Spell.PROTECTION_FROM_LIGHTNING)
            .forEach { assertEquals(null, list.indexOf(it), "$it") }
    }
}
