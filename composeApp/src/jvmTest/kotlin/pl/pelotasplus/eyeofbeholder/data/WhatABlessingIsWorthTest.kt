package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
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
import pl.pelotasplus.eyeofbeholder.data.model.SpellLasts
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Bless and prayer: a point on every champion's rolls to hit, and for a
 * prayer a point off every monster's roll at them too.
 */
class WhatABlessingIsWorthTest {

    private val caster = PartySlot(0)

    private fun aChampion() = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = CharacterClass.CLERIC,
        levels = listOf(ClassLevel(1, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    private fun world() = GameState(
        party = PartyState(Location(3, 11), Direction.NORTH),
        champions = List(6) { aChampion() },
    )

    private fun GameState.cast(spell: Spell, casterLevel: Int = 5) =
        assertNotNull(spellBegunWhereItSettles(spell, by = caster, casterLevel = casterLevel))

    private val everybody = (0 until 6).map(::PartySlot)

    @Test
    fun `a bless runs three minutes, however practised its caster`() {
        val halfMinutes = 6 * SpellLasts.HALF_A_MINUTE

        assertEquals(halfMinutes, world().cast(Spell.BLESS, casterLevel = 1).running.all.single().ticksLeft)
        assertEquals(halfMinutes, world().cast(Spell.BLESS, casterLevel = 9).running.all.single().ticksLeft)
    }

    @Test
    fun `a prayer runs half a minute for every level of its caster`() {
        assertEquals(7 * SpellLasts.HALF_A_MINUTE, world().cast(Spell.PRAYER, casterLevel = 7).running.all.single().ticksLeft)
    }

    @Test
    fun `both are over the party rather than on anybody`() {
        assertEquals(SettlesOn.THE_PARTY, Spell.BLESS.settlesOn)
        assertEquals(SettlesOn.THE_PARTY, Spell.PRAYER.settlesOn)
        assertNull(world().cast(Spell.BLESS).running.all.single().on)
    }

    @Test
    fun `a bless helps every champion strike, and hinders nothing`() {
        val blessed = world().cast(Spell.BLESS)

        everybody.forEach {
            assertEquals(1, blessed.running.helpStriking(it))
            assertEquals(0, blessed.running.hindranceStriking(it))
        }
    }

    @Test
    fun `a prayer helps every champion strike, and hinders every monster striking at them`() {
        val prayed = world().cast(Spell.PRAYER)

        everybody.forEach {
            assertEquals(1, prayed.running.helpStriking(it))
            assertEquals(1, prayed.running.hindranceStriking(it))
        }
    }

    @Test
    fun `a bless, a prayer and an aid together are still worth one`() {
        val all = assertNotNull(
            world().cast(Spell.BLESS).cast(Spell.PRAYER)
                .spellBegunOn(Spell.AID, whom = PartySlot(2), by = caster, casterLevel = 5),
        )

        assertEquals(1, all.running.helpStriking(PartySlot(2)))
    }

    @Test
    fun `a prayer's hindrance adds to a blur's`() {
        val both = world().cast(Spell.PRAYER)
            .spellBegunWhereItSettles(Spell.BLUR, by = PartySlot(1), casterLevel = 5)

        assertEquals(3, assertNotNull(both).running.hindranceStriking(PartySlot(1)))
    }

    @Test
    fun `a second bless is refused while the first runs`() {
        assertNull(world().cast(Spell.BLESS).spellBegunWhereItSettles(Spell.BLESS, by = caster, casterLevel = 5))
    }

    @Test
    fun `it is gone once its time has run`() {
        val (after, ended) = world().cast(Spell.BLESS).spellsRunDown(Ticks(6 * SpellLasts.HALF_A_MINUTE))

        assertEquals(listOf(Spell.BLESS), ended.map { it.spell })
        assertEquals(0, after.running.helpStriking(caster))
    }
}
