package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSize
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterStepping
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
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
 * First-game monsters crowding onto a square, in the kobolds' room on level 1
 * (20..21 x 7..8). The kinds are the whole game's, so a leech can be stood
 * there too.
 */
@Category(NeedsGameData::class)
class Eob1SharingASquareTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val level1 = runBlocking {
        InfRepositoryImpl(
            resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
            PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = GameTitle.EOB1,
        ).loadInf("LEVEL1.INF").getOrThrow()
    }
    private val sub = level1.subLevels.single()
    private val kinds = Eob1MonsterKinds.all
    private val stepping = MonsterStepping(level = 1, subLevel = sub, kinds = kinds, rules = MonsterRules.EOB1)

    private val aKobold: MonsterInstance = GameState(party = PartyState(Location(21, 9), Direction.NORTH))
        .arrivingAt(level = 1, places = level1.monsterInstances, maz = sub.maz, kinds = kinds)
        .monsters.first()

    private fun one(slot: Int, at: Location, place: SquarePlace, facing: Direction, type: Int = KOBOLD) =
        aKobold.copy(index = MonsterSlot(slot), type = MonsterTypeId(type), location = at, place = place, direction = facing)

    private fun world(vararg monsters: MonsterInstance) =
        GameState(party = PartyState(Location(21, 9), Direction.NORTH), monsters = monsters.toList())

    private fun GameState.monster(slot: Int) = monsters.single { it.index == MonsterSlot(slot) }

    @Test
    fun `a medium monster will not join another`() {
        assertEquals(MonsterSize.TWO_TO_A_SQUARE, kinds[LEECH].size)
        val world = world(
            one(1, Location(20, 8), SquarePlace.MIDDLE, Direction.WEST, LEECH),
            one(2, Location(21, 8), SquarePlace.MIDDLE, Direction.WEST, LEECH),
        )

        val stepped = stepping.step(world, world.monster(2), onto = Location(20, 8), facing = Direction.WEST)

        assertEquals(MonsterStepping.Stepped.Refused, stepped)
    }

    @Test
    fun `small ones still crowd in`() {
        val here = Location(20, 7)
        val world = world(
            one(1, here, SquarePlace.NORTH_WEST, Direction.WEST),
            one(2, here, SquarePlace.NORTH_EAST, Direction.WEST),
            one(3, here, SquarePlace.SOUTH_WEST, Direction.WEST),
            one(4, Location(21, 7), SquarePlace.MIDDLE, Direction.WEST),
        )

        val stepped = stepping.step(world, world.monster(4), onto = here, facing = Direction.WEST)

        assertTrue(stepped is MonsterStepping.Stepped.Moved)
        assertEquals(SquarePlace.SOUTH_EAST, stepped.world.monster(4).place)
    }

    /**
     * Facing west, one standing in the middle steps back to the south-west
     * corner, and the one arriving takes the first free of south-east,
     * north-east, south-west, north-west: the first game keeps one row for
     * east and west both.
     */
    @Test
    fun `one in the middle steps aside by its facing`() {
        val here = Location(20, 7)
        val world = world(
            one(1, here, SquarePlace.MIDDLE, Direction.WEST),
            one(2, Location(21, 7), SquarePlace.MIDDLE, Direction.WEST),
        )

        val stepped = stepping.step(world, world.monster(2), onto = here, facing = Direction.WEST)

        assertTrue(stepped is MonsterStepping.Stepped.Moved)
        assertEquals(SquarePlace.SOUTH_WEST, stepped.world.monster(1).place)
        assertEquals(SquarePlace.SOUTH_EAST, stepped.world.monster(2).place)
    }

    @Test
    fun `a medium monster reaches only from the front`() {
        val party = PartyState(Location(20, 6), Direction.SOUTH)
        fun leechOn(place: SquarePlace) = one(1, Location(20, 7), place, Direction.NORTH, LEECH)

        assertTrue(leechOn(SquarePlace.NORTH_WEST).canReach(party, MonsterSize.TWO_TO_A_SQUARE, MonsterRules.EOB1))
        assertTrue(leechOn(SquarePlace.NORTH_EAST).canReach(party, MonsterSize.TWO_TO_A_SQUARE, MonsterRules.EOB1))
        assertTrue(leechOn(SquarePlace.MIDDLE).canReach(party, MonsterSize.TWO_TO_A_SQUARE, MonsterRules.EOB1))
        assertFalse(leechOn(SquarePlace.SOUTH_WEST).canReach(party, MonsterSize.TWO_TO_A_SQUARE, MonsterRules.EOB1))
        assertFalse(leechOn(SquarePlace.SOUTH_EAST).canReach(party, MonsterSize.TWO_TO_A_SQUARE, MonsterRules.EOB1))
    }

    private companion object {
        const val KOBOLD = 0
        const val LEECH = 1
    }
}
