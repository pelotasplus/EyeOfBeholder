package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.ArmourSpell
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.Damage
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.SettlesOn
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Armor: armour class six and what dexterity is worth, until eight points of
 * harm and one per caster level have worn it through.
 */
class WhatTheArmorSpellTurnsTest {

    private val caster = PartySlot(0)
    private val armoured = PartySlot(2)

    private fun aChampion(armour: Int = 10, dexterity: Int = 10) = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(dexterity, dexterity)),
        hitPoints = HitPoints(60, 60),
        armorClass = ArmorClass(armour),
        food = Food(100),
        characterClass = CharacterClass.FIGHTER,
        levels = listOf(ClassLevel(1, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    private fun world(champion: Champion = aChampion()) = GameState(
        party = PartyState(Location(3, 11), Direction.NORTH),
        champions = List(6) { if (it == armoured.index) champion else aChampion() },
    )

    private fun GameState.armour(casterLevel: Int = 3) =
        assertNotNull(spellBegunOn(Spell.ARMOUR, armoured, by = caster, casterLevel = casterLevel))

    @Test
    fun `it is laid on whoever is pointed at, and has no clock`() {
        assertEquals(SettlesOn.WHOEVER_IS_POINTED_AT, Spell.ARMOUR.settlesOn)
        assertEquals(null, world().armour().running.all.single().ticksLeft)
    }

    @Test
    fun `it gives armour class six to somebody in nothing`() {
        val after = world().armour()

        assertEquals(ArmorClass(6), after.armourClassOf(armoured))
        assertEquals(ArmorClass(10), after.armourClassOf(caster))
    }

    @Test
    fun `being nimble is worth the same on top of it`() {
        val after = world(aChampion(dexterity = 17)).armour()

        assertEquals(ArmorClass(3), after.armourClassOf(armoured))
    }

    @Test
    fun `it is worth nothing over armour already better`() {
        val plated = aChampion(armour = 4)

        assertFalse(ArmourSpell.wouldHelp(plated))
        assertEquals(ArmorClass(4), world(plated).armour().armourClassOf(armoured))
    }

    @Test
    fun `eight points and one per level wear it through`() {
        val after = world().armour(casterLevel = 3)
            .championHurt(armoured, Damage(10))

        assertTrue(after.running.armoured(armoured), "worn through by ten points of eleven")
        assertTrue(after.armourWornThrough.isEmpty())

        val worn = after.championHurt(armoured, Damage(1))
        assertFalse(worn.running.armoured(armoured))
        assertEquals(ArmorClass(10), worn.armourClassOf(armoured))
        assertEquals(listOf(Spell.ARMOUR), worn.armourWornThrough.map { it.spell })
        assertTrue(worn.armourWornThroughTold().armourWornThrough.isEmpty())
    }

    @Test
    fun `harm to somebody else does not wear it`() {
        val after = world().armour().championHurt(caster, Damage(50))

        assertTrue(after.running.armoured(armoured))
    }
}
