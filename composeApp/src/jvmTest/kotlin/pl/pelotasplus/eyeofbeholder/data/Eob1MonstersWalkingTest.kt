package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterPathing
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterStepping
import pl.pelotasplus.eyeofbeholder.data.model.MonstersTurn
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.Rest
import pl.pelotasplus.eyeofbeholder.data.model.Resting
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A first-game monster walking, on level 1.
 *
 * The kobolds' room is the four squares 20..21 x 7..8, with 21x9 open below
 * it. The door at 16x11 has a button and stands between 16x10 and 16x12.
 */
@Category(NeedsGameData::class)
class Eob1MonstersWalkingTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = GameTitle.EOB1,
    )

    private fun level(n: Int) = runBlocking { infs.loadInf("LEVEL$n.INF").getOrThrow() }

    private val level1 = level(1)
    private val sub get() = level1.subLevels.single()
    private val kinds = Eob1MonsterKinds.all

    private val walking = MonsterPathing(
        stepping = MonsterStepping(level = 1, subLevel = sub, kinds = kinds),
        kinds = kinds,
        rules = MonsterRules.EOB1,
    )

    /** One kobold on [at] facing [facing], everything else taken off the floor. */
    private fun alone(at: Location, facing: Direction, party: Location): GameState {
        val placed = GameState(party = PartyState(party, Direction.NORTH)).arrivingAt(
            level = 1,
            places = level1.monsterInstances,
            maz = sub.maz,
            kinds = kinds,
        )
        return placed.copy(monsters = listOf(placed.monsters.first().copy(location = at, direction = facing)))
    }

    private val GameState.kobold: MonsterInstance get() = monsters.single()

    @Test
    fun `it never sidles towards a square off its shoulder`() {
        val world = alone(Location(20, 8), Direction.NORTH, party = Location(21, 7))

        MonsterPathing.WayRound.entries.forEach { wayRound ->
            val stepped = walking.towards(world, world.kobold, world.party.position, wayRound)

            assertTrue(stepped is MonsterStepping.Stepped.Moved, "$wayRound: it did not move")
            val after = stepped.world.kobold
            val went = Direction.entries.single { it.oneStepFrom(Location(20, 8)) == after.location }
            assertEquals(went, after.direction, "$wayRound: it stepped $went facing ${after.direction}")
        }
    }

    @Test
    fun `a party behind it is turned to a quarter at a time`() {
        var world = alone(Location(20, 7), Direction.NORTH, party = Location(20, 8))

        listOf(Direction.EAST, Direction.SOUTH).forEach { expected ->
            val stepped = walking.towards(world, world.kobold, world.party.position, MonsterPathing.WayRound.RIGHT_FIRST)
            world = stepped.worldOr(world)
            assertEquals(Location(20, 7), world.kobold.location, "it stepped round the party")
            assertEquals(expected, world.kobold.direction)
        }
    }

    @Test
    fun `a door stops it`() {
        val door = Location(16, 11)
        val world = alone(Location(16, 12), Direction.NORTH, party = Location(16, 9))
        fun GameState.theDoor() = wall(1, door, WallSide.SOUTH) as Maz.WallType.Door
        assertTrue(world.theDoor().isShut, "the door is not shut to begin with")

        val after = walking.towards(world, world.kobold, world.party.position, MonsterPathing.WayRound.RIGHT_FIRST)
            .worldOr(world)

        assertTrue(after.theDoor().isShut, "the door was opened")
        assertTrue(after.kobold.location != door, "it walked into the door")
        assertTrue(kinds.none { it.opensDoors })
    }

    @Test
    fun `a frightened monster stays frightened`() {
        val party = Location(21, 9)
        var world = alone(Location(20, 7), Direction.SOUTH, party).let { it.copy(monsters = it.monsters.map { m -> m.scaredOff(party) }) }
        val turn = MonstersTurn(kinds, rules = MonsterRules.EOB1)

        repeat(MonsterInstance.WALKS_AFRAID + 5) { walk ->
            world = turn.begun(world, walking).world
            assertTrue(world.kobold.afraid, "walk ${walk + 1} ended it")
        }
    }

    @Test
    fun `a rest does not calm it`() {
        val party = Location(21, 9)
        var world = alone(Location(20, 7), Direction.SOUTH, party).let { it.copy(monsters = it.monsters.map { m -> m.scaredOff(party) }) }
        val resting = Resting(kinds, rules = MonsterRules.EOB1)

        repeat(MonsterInstance.WALKS_AFRAID) {
            world = when (val rest = resting.begin(world, walking)) {
                is Rest.Slept -> rest.world
                is Rest.SomethingIsNear -> rest.world
                else -> error("$rest")
            }
        }
        assertTrue(world.kobold.afraid)
    }

    @Test
    fun `nothing on any floor answers a monster's step`() {
        (1..LEVELS).forEach { n ->
            val answering = level(n).triggers.filter {
                it.flags.reactsTo(ScriptEvent.A_MONSTER_ARRIVED) || it.flags.reactsTo(ScriptEvent.A_MONSTER_LEFT)
            }
            assertEquals(emptyList(), answering.map { it.location }, "level $n")
        }
    }

    private companion object {
        const val LEVELS = 12
    }
}
