package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.BurningHands
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.DamageDice
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.Frightening
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HarmKind
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.LaidOnAChampion
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterImmunities
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.RunningSpell
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellRules
import pl.pelotasplus.eyeofbeholder.data.model.SpellsRunning
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.Wounding
import pl.pelotasplus.eyeofbeholder.data.model.Wounds
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The first game's spells of the same name as the second's, where they part ways. */
@Category(NeedsGameData::class)
class Eob1SpellRulesTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
    )
    private val levelOne = runBlocking { infs.loadInf("LEVEL1.INF").getOrThrow() }
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources, game).loadItems().getOrThrow() }.items
    private val kinds = Eob1MonsterKinds.all

    private val alwaysTheLowest = Dice { times, _, modifier -> times + modifier }

    private val aKobold: MonsterInstance get() = GameState(party = PartyState(Location(1, 1), Direction.NORTH))
        .arrivingAt(level = 1, places = levelOne.monsterInstances, maz = levelOne.subLevels.single().maz, kinds = kinds)
        .monsters.first { it.type == MonsterTypeId(KOBOLD) }
        .copy(hitPoints = HitPoints(20, 20), provoked = true)

    private fun champion(name: String) = Champion(
        name = name,
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = CharacterClass.CLERIC,
        levels = listOf(ClassLevel(5, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    /** The party at 5x6 facing north, with [monsters] on the square ahead, 5x5. */
    private fun ahead(vararg monsters: MonsterInstance) = GameState(
        party = PartyState(Location(5, 6), Direction.NORTH),
        champions = listOf(champion("Anselm"), champion("Brigid")),
        monsters = monsters.map { it.copy(location = AHEAD) },
        items = dungeon,
    )

    private fun GameState.hitPointsOf(monster: MonsterInstance) =
        monsters.single { it.index == monster.index }.hitPoints.current

    @Test
    fun `dispel magic is laid on one champion`() {
        assertEquals(LaidOnAChampion.Dispels, SpellRules.EOB1.laidOn(Spell.DISPEL_MAGIC))
        assertEquals(LaidOnAChampion.Dispels, SpellRules.EOB1.laidOn(Spell.A_CLERICS_DISPEL_MAGIC))
        assertNull(SpellRules.EOB2.laidOn(Spell.DISPEL_MAGIC))

        val shielded = ahead().copy(
            running = SpellsRunning(
                listOf(
                    RunningSpell(Spell.SHIELD, castBy = PartySlot(0), ticksLeft = 100, on = PartySlot(0)),
                    RunningSpell(Spell.SHIELD, castBy = PartySlot(1), ticksLeft = 100, on = PartySlot(1)),
                ),
            ),
        )

        val after = shielded.withTheSpellLaidOn(PartySlot(0), LaidOnAChampion.Dispels, shielded.champions[1])

        assertFalse(after.running.isOn(Spell.SHIELD, PartySlot(0)))
        assertTrue(after.running.isOn(Spell.SHIELD, PartySlot(1)))
    }

    @Test
    fun `burning hands misses the middle`() {
        val inTheMiddle = aKobold.copy(place = SquarePlace.MIDDLE)
        val struck = BurningHands(kinds, dice = alwaysTheLowest, level = 1, rules = SpellRules.EOB1, monsterRules = MonsterRules.EOB1)
            .castBy(ahead(inTheMiddle), casterLevel = 3)

        assertTrue(struck.burned.isEmpty())
        assertEquals(20, struck.world.hitPointsOf(inTheMiddle))
    }

    @Test
    fun `burning hands reaches the two near corners`() {
        val nearCorners = mapOf(
            Direction.NORTH to listOf(SquarePlace.SOUTH_WEST, SquarePlace.SOUTH_EAST),
            Direction.EAST to listOf(SquarePlace.NORTH_WEST, SquarePlace.SOUTH_WEST),
            Direction.SOUTH to listOf(SquarePlace.NORTH_WEST, SquarePlace.NORTH_EAST),
            Direction.WEST to listOf(SquarePlace.NORTH_EAST, SquarePlace.SOUTH_EAST),
        )
        assertEquals(nearCorners, SpellRules.EOB1.burningHandsReaches)

        val inANearCorner = aKobold.copy(place = SquarePlace.SOUTH_WEST)
        val struck = BurningHands(kinds, dice = alwaysTheLowest, level = 1, rules = SpellRules.EOB1, monsterRules = MonsterRules.EOB1)
            .castBy(ahead(inANearCorner), casterLevel = 3)

        // one on a die of three, and two for each of the caster's three levels
        assertEquals(20 - (1 + 2 * 3), struck.world.hitPointsOf(inANearCorner))
    }

    @Test
    fun `fear passes over what cannot be held`() {
        val unholdable = kinds.first { !it.isOfAHoldableKind && !it.immunities.neverAfraid }
        val kobold = aKobold
        val other = aKobold.copy(index = MonsterSlot(kobold.index.value + 1), type = MonsterTypeId(unholdable.id))
        val world = ahead(kobold, other)

        val after = Frightening(kinds, alwaysTheLowest, SpellRules.EOB1).castAt(world)

        assertNotEquals(world.monsters.first { it.index == kobold.index }, after.monsters.first { it.index == kobold.index })
        assertEquals(world.monsters.first { it.index == other.index }, after.monsters.first { it.index == other.index })
    }

    @Test
    fun `fire burns what the second game's kind would shrug off`() {
        val fireproof = kinds.map {
            if (it.id != KOBOLD) it else it.copy(immunities = MonsterImmunities(HarmKind.FIRE.asACreatureTurnsItAside!!))
        }
        val kobold = aKobold.copy(place = SquarePlace.SOUTH_WEST)

        val first = BurningHands(fireproof, dice = alwaysTheLowest, level = 1, rules = SpellRules.EOB1, monsterRules = MonsterRules.EOB1)
            .castBy(ahead(kobold), casterLevel = 3)
        val second = BurningHands(fireproof, dice = alwaysTheLowest, level = 1, rules = SpellRules.EOB2, monsterRules = MonsterRules.EOB1)
            .castBy(ahead(kobold), casterLevel = 3)

        assertEquals(20 - 7, first.world.hitPointsOf(kobold))
        assertEquals(20, second.world.hitPointsOf(kobold))
    }

    /** The user's ruling: bless aims in the first game as AD&D has it. A guard. */
    @Test
    fun `bless aims in the first game too`() {
        val blessed = ahead().copy(
            running = SpellsRunning(listOf(RunningSpell(Spell.BLESS, castBy = PartySlot(0), ticksLeft = 100, on = PartySlot(0)))),
        )

        assertEquals(1, blessed.running.helpStriking(PartySlot(0)))
    }

    @Test
    fun `a casting asks no square and a use asks no wall`() {
        assertFalse(SpellRules.EOB1.castingRunsTheSquare)
        assertFalse(SpellRules.EOB1.usingRunsTheSquareAhead)
        assertTrue(SpellRules.EOB2.castingRunsTheSquare)
        assertTrue(SpellRules.EOB2.usingRunsTheSquareAhead)
    }

    @Test
    fun `a spell kill drops by the first game's odds`() {
        val (carried, mightCarry) = dungeon.withIndex().filter { it.index > 0 && it.value.exists }.take(2).map { it.index }
        val kobold = aKobold.copy(
            place = SquarePlace.SOUTH_WEST,
            hitPoints = HitPoints(1, 1),
            pocketItem = carried,
            weapon = mightCarry,
        )
        val world = ahead(kobold)
        val oneInTwoComesUp = Dice { times, pips, modifier -> if (pips == 2) times + modifier else times * pips + modifier }

        val after = Wounds(kinds, oneInTwoComesUp, level = 1, rules = MonsterRules.EOB1)
            .touchBy(world, PartySlot(0), Wounding.ByTouch(DamageDice(times = 1, pips = 8, base = 0)))
            .world

        assertTrue(after.monsters.none { it.index == kobold.index && it.type == kobold.type }, "it is still standing")
        val lying = after.items.count { it.location == AHEAD && it.level == 1 } -
            world.items.count { it.location == AHEAD && it.level == 1 }
        assertEquals(2, lying, "it did not leave both")
    }

    private companion object {
        const val KOBOLD = 0
        val AHEAD = Location(5, 5)
    }
}
