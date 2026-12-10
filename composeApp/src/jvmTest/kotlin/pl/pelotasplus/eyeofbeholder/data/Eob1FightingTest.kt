package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Blow
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.DamageDice
import pl.pelotasplus.eyeofbeholder.data.model.Flight
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.Fighting
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterMode
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.needsToHit
import pl.pelotasplus.eyeofbeholder.data.model.paidForAndSearched
import pl.pelotasplus.eyeofbeholder.data.model.partyEarns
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Champions against the first game's monsters. */
@Category(NeedsGameData::class)
class Eob1FightingTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = GameTitle.EOB1,
    )
    private fun level(n: Int): Inf = runBlocking { infs.loadInf("LEVEL$n.INF").getOrThrow() }

    private val itemTypes = runBlocking { ItemTypesRepositoryImpl(resources, GameTitle.EOB1).loadItemTypes().getOrThrow() }
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }.items
    private val kinds = Eob1MonsterKinds.all

    private val alwaysTheHighest = Dice { times, pips, modifier -> times * pips + modifier }
    private val alwaysTheLowest = Dice { times, _, modifier -> times + modifier }

    private fun champion(characterClass: CharacterClass, level: Int = 1) = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = characterClass,
        levels = listOf(ClassLevel(level, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    /** One monster on [at] with the party just south of it, facing it. */
    private fun facing(monster: MonsterInstance, at: Location, others: List<MonsterInstance> = emptyList()) = GameState(
        party = PartyState(Location(at.x, at.y + 1), Direction.NORTH),
        champions = listOf(champion(CharacterClass.FIGHTER, level = 5)),
        monsters = listOf(monster.copy(location = at, place = SquarePlace.MIDDLE)) + others,
        items = dungeon,
    )

    private fun firstOf(level: Inf, type: Int, dice: Dice = alwaysTheHighest): List<MonsterInstance> =
        GameState(party = PartyState(Location(1, 1), Direction.NORTH))
            .arrivingAt(level = 1, places = level.monsterInstances, maz = level.subLevels.single().maz, kinds = kinds, dice = dice)
            .monsters.filter { it.type == MonsterTypeId(type) }

    private val aKobold get() = firstOf(level(1), KOBOLD).first()

    /** The world with the first champion holding the first edged thing swung by hand. */
    private fun GameState.withASword(): GameState {
        // slot 0 is what an empty hand points at
        val sword = items.withIndex().drop(1)
            .first { (_, it) -> it.exists && itemTypes.kindOf(it) == ItemKind.SWUNG_BY_HAND && itemTypes.isEdged(it) }
            .index
        return copy(
            champions = champions.mapIndexed { slot, it ->
                if (slot != 0) it else it.copy(carrying = it.carrying.toMutableList().also { c -> c[0] = ItemIndex(sword) })
            },
        )
    }

    private fun fighting(dice: Dice) = Fighting(itemTypes, kinds, dice, level = 1, rules = MonsterRules.EOB1)

    @Test
    fun `a champion's chance against a kobold`() {
        val ac = kinds[KOBOLD].armorClass
        // needed = 20 - ((level - 1) / every) * by - AC, the first game's steps by class
        val steps = mapOf(
            CharacterClass.FIGHTER to (3 to 2),
            CharacterClass.MAGE to (2 to 1),
            CharacterClass.CLERIC to (1 to 1),
            CharacterClass.THIEF to (3 to 1),
        )
        steps.forEach { (characterClass, step) ->
            val (every, by) = step
            listOf(1, 4, 7, 10).forEach { level ->
                assertEquals(
                    20 - ((level - 1) / every) * by - ac,
                    champion(characterClass, level).needsToHit(ac, MonsterRules.EOB1),
                    "$characterClass at level $level",
                )
            }
        }
    }

    /**
     * A +3 weapon's enchantment counts towards hitting only when its item type
     * is one of the first three; anything else lands on the roll alone. The
     * d20 comes up one short of what is needed bare.
     */
    @Test
    fun `an enchantment helps aim only on the first three item types`() {
        val ac = kinds[KOBOLD].armorClass
        val oneShort = 20 - ac - 1
        val dice = Dice { times, pips, modifier -> if (pips == 20) oneShort else times * pips + modifier }
        val tough = aKobold.copy(hitPoints = HitPoints(500, 500))

        fun swingWith(aims: Boolean): Blow {
            val weapon = dungeon.withIndex().drop(1).first { (_, it) ->
                it.exists && itemTypes.kindOf(it) == ItemKind.SWUNG_BY_HAND && (it.type.value in 1..3) == aims
            }.index
            val world = facing(tough, Location(5, 5)).let { w ->
                w.copy(
                    items = w.items.mapIndexed { i, it -> if (i == weapon) it.copy(value = 3) else it },
                    champions = listOf(champion(CharacterClass.FIGHTER).let { c ->
                        c.copy(carrying = c.carrying.toMutableList().also { it[0] = ItemIndex(weapon) })
                    }),
                )
            }
            return fighting(dice).strike(world, PartySlot(0), CarrySlot(0)).blow
        }

        assertIs<Blow.Hit>(swingWith(aims = true))
        assertIs<Blow.Missed>(swingWith(aims = false))
    }

    @Test
    fun `a skeleton takes half from a sword`() {
        val tough = aKobold.copy(hitPoints = HitPoints(500, 500))
        val onAKobold = fighting(alwaysTheHighest).strike(facing(tough, Location(5, 5)).withASword(), PartySlot(0), CarrySlot(0))
        val onASkeleton = fighting(alwaysTheHighest).strike(
            facing(tough.copy(type = MonsterTypeId(SKELETON)), Location(5, 5)).withASword(), PartySlot(0), CarrySlot(0),
        )

        val full = assertIs<Blow.Hit>(onAKobold.blow).damage.points
        assertEquals(full / 2, assertIs<Blow.Hit>(onASkeleton.blow).damage.points)
    }

    @Test
    fun `a kill pays and drops`() {
        val (carried, mightCarry) = dungeon.withIndex().filter { it.index > 0 && it.value.exists }.take(2).map { it.index }
        val kobold = aKobold.copy(location = Location(5, 5), place = SquarePlace.NORTH_WEST, pocketItem = carried, weapon = mightCarry)
        val world = facing(kobold, Location(5, 5))
        val oneInTwoComesUp = Dice { times, pips, modifier -> if (pips == 2) times + modifier else times * pips + modifier }
        assertEquals(15, kinds[KOBOLD].experience)

        val after = world.paidForAndSearched(kobold, kinds, level = 1, dice = oneInTwoComesUp, rules = MonsterRules.EOB1)

        assertEquals(
            world.partyEarns(XpPoints(15), oneInTwoComesUp).champions.map { it.levels },
            after.champions.map { it.levels },
        )
        assertEquals(2, after.lyingWhereItDied() - world.lyingWhereItDied(), "it did not leave both")

        val keptIt = world.paidForAndSearched(kobold, kinds, level = 1, dice = alwaysTheHighest, rules = MonsterRules.EOB1)
        assertEquals(1, keptIt.lyingWhereItDied() - world.lyingWhereItDied(), "the one in two did not come up")
    }

    /** However he falls — a blade, a spell, the floor making room — Xanathar killed wins the game. */
    @Test
    fun `killing Xanathar owes the ending, and nothing else does`() {
        val xanathar = aKobold.copy(location = Location(5, 5), type = XANATHAR)
        val world = facing(xanathar, Location(5, 5))

        assertTrue(world.paidForAndSearched(xanathar, kinds, level = 12, dice = alwaysTheHighest, rules = MonsterRules.EOB1).theEndingIsOwed)
        assertFalse(world.paidForAndSearched(aKobold, kinds, level = 1, dice = alwaysTheHighest, rules = MonsterRules.EOB1).theEndingIsOwed)
        assertFalse(
            world.paidForAndSearched(xanathar, kinds, level = 12, dice = alwaysTheHighest, rules = MonsterRules.EOB2).theEndingIsOwed,
            "the second game's kind 21 is somebody else",
        )
    }

    private fun GameState.lyingWhereItDied() =
        items.count { it.location == Location(5, 5) && it.place == SquarePlace.NORTH_WEST && it.level == 1 }

    @Test
    fun `a peaceful dwarf, missed, turns the whole camp`() {
        val dwarves = firstOf(level(5), DWARF).filter { it.whatItDoes == MonsterMode.WAITING_TO_SEE }
        assertTrue(dwarves.size > 1, "level 5 has no camp of dwarves waiting to see")
        val struck = dwarves.first()
        val world = facing(struck, Location(5, 5), others = dwarves.drop(1))

        val after = fighting(alwaysTheLowest).strike(world, PartySlot(0), CarrySlot(0)).world

        assertTrue(after.monsters.none { it.whatItDoes == MonsterMode.WAITING_TO_SEE })
        assertTrue(after.flags.global.isSet(FlagBit(DWARVES_TURNED)))
        assertFalse(after.flags.global.isSet(FlagBit(A_DWARF_KILLED)))
    }

    @Test
    fun `a peaceful dwarf killed by the first blow is remembered as killed`() {
        val dwarves = firstOf(level(5), DWARF).filter { it.whatItDoes == MonsterMode.WAITING_TO_SEE }
        val struck = dwarves.first().copy(hitPoints = HitPoints(1, 1))
        val world = facing(struck, Location(5, 5), others = dwarves.drop(1)).withASword()

        val after = fighting(alwaysTheHighest).strike(world, PartySlot(0), CarrySlot(0)).world

        assertTrue(after.monsters.none { it.index == struck.index }, "it lived")
        assertTrue(after.monsters.none { it.whatItDoes == MonsterMode.WAITING_TO_SEE })
        assertTrue(after.flags.global.isSet(FlagBit(A_DWARF_KILLED)))
        assertFalse(after.flags.global.isSet(FlagBit(DWARVES_TURNED)))
    }

    /** [struck] standing in the south-west corner of 5x5 with a champion's throw over it. */
    private fun thrownAt(struck: MonsterInstance, others: List<MonsterInstance>): GameState =
        facing(struck, Location(5, 5), others).let { world ->
            world.copy(
                monsters = world.monsters.map { if (it.index == struck.index) it.copy(place = SquarePlace.SOUTH_WEST) else it },
                inFlight = listOf(
                    Projectile(
                        what = null,
                        at = Location(5, 5),
                        place = SquarePlace.SOUTH_WEST,
                        going = Direction.NORTH,
                        thrownBy = Projectile.Thrower.AChampion(PartySlot(0)),
                        harm = Projectile.Harm(dice = DamageDice(1, 4, 0)),
                        leaving = false,
                    ),
                ),
            )
        }

    private fun flown(world: GameState) =
        Flight(level(5).subLevels.single(), level = 5, itemTypes, kinds, alwaysTheHighest, rules = MonsterRules.EOB1)
            .onward(world, ticks = 0).world

    @Test
    fun `a peaceful dwarf killed by a throw is remembered as killed`() {
        val dwarves = firstOf(level(5), DWARF).filter { it.whatItDoes == MonsterMode.WAITING_TO_SEE }
        val struck = dwarves.first().copy(hitPoints = HitPoints(1, 1))

        val after = flown(thrownAt(struck, dwarves.drop(1)))

        assertTrue(after.monsters.none { it.index == struck.index }, "it lived")
        assertTrue(after.monsters.none { it.whatItDoes == MonsterMode.WAITING_TO_SEE })
        assertTrue(after.flags.global.isSet(FlagBit(A_DWARF_KILLED)))
    }

    @Test
    fun `a peaceful dwarf wounded by a throw turns the whole camp`() {
        val dwarves = firstOf(level(5), DWARF).filter { it.whatItDoes == MonsterMode.WAITING_TO_SEE }
        val struck = dwarves.first().copy(hitPoints = HitPoints(99, 99))

        val after = flown(thrownAt(struck, dwarves.drop(1)))

        assertTrue(after.monsters.none { it.whatItDoes == MonsterMode.WAITING_TO_SEE })
        assertTrue(after.flags.global.isSet(FlagBit(DWARVES_TURNED)))
    }

    @Test
    fun `a skeleton never comes back as something else`() {
        val skeleton = aKobold.copy(type = MonsterTypeId(SKELETON), hitPoints = HitPoints(1, 1))
        val world = facing(skeleton, Location(5, 5)).withASword()

        val after = fighting(alwaysTheHighest).strike(world, PartySlot(0), CarrySlot(0)).world

        assertTrue(after.monsters.isEmpty())
        assertFalse(after.theEndingIsOwed)
    }

    private companion object {
        const val KOBOLD = 0
        const val SKELETON = 2
        val XANATHAR = MonsterTypeId(21)
        const val DWARF = 7

        /** The global bits a level's scripts read: 0x4 for a dwarf killed waiting, 0x40000 for the camp turned. */
        const val A_DWARF_KILLED = 2
        const val DWARVES_TURNED = 18
    }
}
