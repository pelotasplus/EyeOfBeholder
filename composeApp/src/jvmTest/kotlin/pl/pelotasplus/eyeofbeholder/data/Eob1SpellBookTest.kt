package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellCapacity
import pl.pelotasplus.eyeofbeholder.data.model.SpellChoosing
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The first game's places, who may pray for what, and what the menus offer. */
class Eob1SpellBookTest {

    private val list = SpellList.EOB1

    private fun champion(characterClass: CharacterClass, level: Int, wisdom: Int = 12, knows: Set<Spell> = emptySet()) = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), wisdom = Ability(wisdom, wisdom)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = characterClass,
        levels = listOf(ClassLevel(level, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
        knownMageSpells = knows,
    )

    private fun places(champion: Champion, discipline: Discipline) =
        SpellCapacity.of(champion, discipline, list = list).take(5)

    @Test
    fun `a tenth-level cleric has three fourth-level places`() {
        assertEquals(listOf(4, 4, 3, 3, 2), places(champion(CharacterClass.CLERIC, 10), Discipline.CLERIC))
    }

    @Test
    fun `a first-level paladin has one first-level place`() {
        val paladin = champion(CharacterClass.PALADIN, 1)
        assertEquals(listOf(1, 0, 0, 0, 0), places(paladin, Discipline.CLERIC))
        assertTrue(SpellCapacity.mayChoose(paladin, Discipline.CLERIC, Spell.LAY_ON_HANDS, list))
        assertFalse(SpellCapacity.mayChoose(paladin, Discipline.CLERIC, Spell.BLESS, list))
    }

    @Test
    fun `no cleric prays for protection from lightning`() {
        val cleric = champion(CharacterClass.CLERIC, 9)
        assertFalse(SpellCapacity.mayChoose(cleric, Discipline.CLERIC, Spell.PROTECTION_FROM_LIGHTNING, list))
        assertTrue(SpellCapacity.mayChoose(cleric, Discipline.CLERIC, Spell.FLAME_STRIKE, list))
        assertFalse(SpellCapacity.mayChoose(cleric, Discipline.CLERIC, Spell.LAY_ON_HANDS, list))
    }

    @Test
    fun `past the end of the table the last row holds`() {
        assertEquals(listOf(4, 4, 4, 3, 3), places(champion(CharacterClass.MAGE, 14), Discipline.MAGE))
        assertEquals(listOf(4, 4, 3, 3, 2), places(champion(CharacterClass.CLERIC, 12), Discipline.CLERIC))
        assertEquals(listOf(2, 2, 0, 0, 0), places(champion(CharacterClass.PALADIN, 14), Discipline.CLERIC))
    }

    @Test
    fun `an EoB1 cleric is given no turn undead`() {
        val cleric = champion(CharacterClass.CLERIC, 3)
        val menu = SpellChoosing.opening(cleric, PartySlot(0), Discipline.CLERIC, list = list)
        val written = menu.copy(chosen = mapOf(Spell.BLESS to 1)).chosenPages()

        assertTrue(written.slots.none { it.spell == Spell.TURN_UNDEAD })
        assertTrue(menu.offered.flatten().none { it == Spell.TURN_UNDEAD })
        assertEquals(Spell.BLESS, written.slots[0].spell)
    }

    @Test
    fun `the starting mage memorises from five pages`() {
        val mage = champion(
            CharacterClass.MAGE, 3,
            knows = setOf(Spell.DETECT_MAGIC, Spell.MAGIC_MISSILE, Spell.SHIELD, Spell.SHOCKING_GRASP, Spell.MELFS_ACID_ARROW),
        )
        val menu = SpellChoosing.opening(mage, PartySlot(0), Discipline.MAGE, list = list)

        assertEquals(listOf(2, 1, 0, 0, 0), menu.places.take(5))
        assertEquals(listOf(Spell.DETECT_MAGIC, Spell.MAGIC_MISSILE, Spell.SHIELD, Spell.SHOCKING_GRASP), menu.offered[0])
        assertEquals(listOf(Spell.MELFS_ACID_ARROW), menu.offered[1])
        assertEquals(5, list.pagesShown)
    }
}
