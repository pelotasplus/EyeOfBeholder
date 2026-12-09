package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.CountedBy
import pl.pelotasplus.eyeofbeholder.data.model.DamageDice
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.Flight
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.MonstersTurn
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.SavingThrow
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellCapacity
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.SpellRules
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.WhatAMadeThrowIsWorth
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Flame arrow, stoneskin, and the five spells of the first game's list that nothing reaches. */
@Category(NeedsGameData::class)
class Eob1OwnSpellsTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
    )
    private val levelOne = runBlocking { infs.loadInf("LEVEL1.INF").getOrThrow() }
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources, game).loadItems().getOrThrow() }.items
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val kinds = Eob1MonsterKinds.all

    private val aKobold: MonsterInstance get() = GameState(party = PartyState(Location(1, 1), Direction.NORTH))
        .arrivingAt(level = 1, places = levelOne.monsterInstances, maz = levelOne.subLevels.single().maz, kinds = kinds)
        .monsters.first { it.type == MonsterTypeId(KOBOLD) }
        .copy(location = AHEAD, direction = Direction.SOUTH, hitPoints = HitPoints(400, 400), provoked = true)

    private fun champion(characterClass: CharacterClass, level: Int) = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(100, 100),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = characterClass,
        levels = listOf(ClassLevel(level, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    /** Every twenty comes off [twenties] in turn; every other die rolls its highest. */
    private fun rolling(vararg twenties: Int): Dice {
        val left = ArrayDeque(twenties.toList())
        return Dice { times, pips, modifier -> if (pips == 20) left.removeFirst() else times * pips + modifier }
    }

    // --- flame arrow ---------------------------------------------------------

    @Test
    fun `flame arrow is one roll times the level`() {
        val thrown = assertNotNull(Spell.FLAME_ARROW.throws)

        assertEquals(DamageDice(times = 5, pips = 6, base = 0), thrown.dealing)
        assertEquals(CountedBy.EVERY_LEVEL, thrown.counted)
        assertEquals(SavingThrow.A_SPELL, thrown.thrownOff)
        assertEquals(WhatAMadeThrowIsWorth.HALF_OF_IT, thrown.aMadeThrowIsWorth)

        // the aim lands on twenty; the throw against it fails on one, makes it on twenty
        assertEquals(30 * 5, flameArrowStruck(rolling(20, 1)).single().by.points)
        assertEquals(30 * 5 / 2, flameArrowStruck(rolling(20, 20)).single().by.points)
    }

    @Test
    fun `flame arrow is aimed and can miss`() {
        assertTrue(flameArrowStruck(rolling(1)).isEmpty())
    }

    private fun flameArrowStruck(dice: Dice): List<Flight.Hurt.AMonster> {
        val thrown = assertNotNull(Spell.FLAME_ARROW.throws)
        val world = GameState(
            party = PartyState(Location(5, 6), Direction.NORTH),
            champions = listOf(champion(CharacterClass.MAGE, 5)),
            monsters = listOf(aKobold.copy(place = SquarePlace.MIDDLE)),
            inFlight = listOf(
                Projectile(
                    what = null,
                    at = AHEAD,
                    place = SquarePlace.MIDDLE,
                    going = Direction.NORTH,
                    squaresLeft = thrown.flies.reach,
                    thrownBy = Projectile.Thrower.AChampion(PartySlot(0)),
                    harm = thrown.dealtBy(5),
                    spell = thrown.flies,
                    leaving = false,
                ),
            ),
        )

        return Flight(
            sublevel = levelOne.subLevels.single(),
            level = 1,
            kinds = kinds,
            dice = dice,
            rules = MonsterRules.EOB1,
            spellRules = SpellRules.EOB1,
        ).onward(world).hurt.filterIsInstance<Flight.Hurt.AMonster>()
    }

    // --- stoneskin -----------------------------------------------------------

    @Test
    fun `stoneskin takes level-halved-plus-a-d4 blows, the last one landing`() {
        val dFourRollsTwo = Dice { times, pips, modifier -> if (pips == 4) 2 * times + modifier else times * pips + modifier }
        val world = GameState(
            party = PartyState(Location(5, 6), Direction.NORTH),
            champions = listOf(champion(CharacterClass.MAGE, 6), champion(CharacterClass.FIGHTER, 6)),
        )

        var after = assertNotNull(
            world.spellBegunOn(Spell.STONESKIN, whom = PartySlot(1), by = PartySlot(0), casterLevel = 6, dice = dFourRollsTwo),
        )
        assertEquals(6 / 2 + 2, after.running.all.single().blowsLeft)

        val harmless = (1..5).map {
            val (world, turnedAside) = after.blowTakenByStoneskin(PartySlot(1))
            after = world
            turnedAside
        }

        assertEquals(listOf(true, true, true, true, false), harmless)
        assertFalse(after.running.isOn(Spell.STONESKIN, PartySlot(1)))
    }

    @Test
    fun `a monster's landed blow uses a charge`() {
        val dFourRollsOne = Dice { times, pips, modifier -> if (pips == 4) times + modifier else times * pips + modifier }
        val kobold = aKobold.copy(place = SquarePlace.SOUTH_WEST)
        val world = assertNotNull(
            GameState(
                party = PartyState(Location(5, 6), Direction.NORTH),
                champions = listOf(champion(CharacterClass.MAGE, 2)),
                monsters = listOf(kobold),
            ).spellBegunOn(Spell.STONESKIN, whom = PartySlot(0), by = PartySlot(0), casterLevel = 2, dice = dFourRollsOne),
        )
        assertEquals(2, world.running.all.single().blowsLeft)
        val turn = MonstersTurn(kinds, dFourRollsOne, rules = MonsterRules.EOB1)

        val first = turn.landed(world, listOf(kobold.index))
        assertEquals(100, first.world.championIn(PartySlot(0))?.hitPoints?.current, "the first blow got through")
        assertEquals(1, first.world.running.all.single().blowsLeft)

        val second = turn.landed(first.world, listOf(kobold.index))
        assertTrue(second.world.championIn(PartySlot(0))!!.hitPoints.current < 100, "the last blow was turned aside")
        assertTrue(second.world.running.all.isEmpty())
    }

    // --- the five nothing reaches ---------------------------------------------

    @Test
    fun `nothing in the first game carries the five spells it never reaches`() {
        val scrolled = dungeon.filter { it.exists }.mapNotNull { item ->
            types.kindOf(item)
                ?.takeIf { it == ItemKind.MAGE_SCROLL || it == ItemKind.CLERIC_SCROLL }
                ?.let { SpellList.EOB1.scrollCasts(item, it) }
        }
        assertTrue(scrolled.isNotEmpty(), "no scroll in the dungeon casts anything")
        assertTrue(scrolled.none { it in UNREACHED }, "a scroll carries ${scrolled.filter { it in UNREACHED }}")

        val party = eob1StartingParty(dungeon, types).champions
        assertTrue(party.flatMap { it.knownMageSpells }.none { it in UNREACHED })

        listOf(champion(CharacterClass.CLERIC, 9), champion(CharacterClass.PALADIN, 12)).forEach { who ->
            UNREACHED.forEach { spell ->
                assertFalse(SpellCapacity.mayChoose(who, Discipline.CLERIC, spell, SpellList.EOB1), "${who.characterClass} may pray for $spell")
            }
        }
    }

    @Test
    fun `the five carry no effect`() {
        UNREACHED.forEach { spell ->
            assertEquals(null, spell.throws, "$spell throws")
            assertEquals(null, spell.lasts, "$spell lasts")
            assertFalse(spell.throwsSparks || spell.sparksOverTheParty, "$spell sparks")
        }
    }

    private companion object {
        const val KOBOLD = 0
        val AHEAD = Location(5, 5)
        val UNREACHED = listOf(
            Spell.READ_MAGIC, Spell.KNOCK, Spell.STINKING_CLOUD, Spell.CLOUDKILL, Spell.PROTECTION_FROM_LIGHTNING,
        )
    }
}
