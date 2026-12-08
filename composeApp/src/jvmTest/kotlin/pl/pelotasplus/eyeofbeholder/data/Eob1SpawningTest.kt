package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptStage
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.Trigger
import pl.pelotasplus.eyeofbeholder.data.model.script.CreateMonster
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
import kotlin.test.assertTrue

/**
 * First-game monsters made by a script, and the one taken away when a floor
 * is full. Level 2's floor script makes one of two crowds by its flag 19,
 * once its flag 3 is set: four zombies on 17x7, or four skeletons on 22x12.
 */
@Category(NeedsGameData::class)
class Eob1SpawningTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }.items
    private val kinds = Eob1MonsterKinds.all
    private val levelTwo = runBlocking {
        InfRepositoryImpl(
            resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
            PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
        ).loadInf("LEVEL2.INF").getOrThrow()
    }

    private val alwaysTheHighest = Dice { times, pips, modifier -> times * pips + modifier }

    private val aZombie = levelTwo.script.map { it.token }.filterIsInstance<CreateMonster>().first()
    private val zombies = aZombie.location

    private val world = GameState(party = PartyState(Location(10, 10), Direction.NORTH), items = dungeon)

    private fun one(slot: Int, at: Location, type: Int = KOBOLD, conjured: Boolean = true) = MonsterInstance(
        index = MonsterSlot(slot),
        unit = 0,
        location = at,
        place = SquarePlace.MIDDLE,
        direction = Direction.SOUTH,
        type = MonsterTypeId(type),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
        level = 2,
        hitPoints = HitPoints(5, 5),
        conjured = conjured,
    )

    private fun made(token: CreateMonster, from: GameState) =
        from.monsterCreated(token, subLevel = 0, kinds = kinds, dice = alwaysTheHighest, level = 2, rules = MonsterRules.EOB1)

    private fun GameState.newcomers(than: GameState) = monsters.filter { it !in than.monsters }

    @Test
    fun `a script makes a first-game monster`() {
        val after = made(aZombie, world)

        val zombie = after.newcomers(world).single()
        assertEquals(MonsterTypeId(ZOMBIE), zombie.type)
        assertEquals(zombies, zombie.location)
        assertEquals(kinds[ZOMBIE].level * 8, zombie.hitPoints.max, "a level's worth of eight-sided dice, all eights")
    }

    @Test
    fun `a square with a monster on it refuses a spawn`() {
        val crowded = world.copy(monsters = listOf(one(1, zombies).copy(place = SquarePlace.SOUTH_EAST)))
        assertEquals(crowded, made(aZombie, crowded))
    }

    @Test
    fun `the party's square does not`() {
        val there = world.copy(party = PartyState(zombies, Direction.NORTH))
        assertEquals(1, made(aZombie, there).newcomers(there).size)
    }

    @Test
    fun `the first free slot is taken, slot 0 too`() {
        val busy = world.copy(monsters = (1..5).map { one(it, Location(3, it)) })
        assertEquals(MonsterSlot(0), made(aZombie, busy).newcomers(busy).single().index)
    }

    @Test
    fun `a full floor makes no room`() {
        val full = world.copy(monsters = (0 until 30).map { one(it, Location(1 + it % 30, 20)) })
        assertEquals(full, made(aZombie, full))
    }

    /** One zombie, not four: the first one made fills the square for the other three. */
    @Test
    fun `level 2 restocks one of its crowd at a time`() = runBlocking {
        val floor = levelTwo.triggers.single { it.location == Location(0, 0) }
        val runner = LevelScriptRunner(
            script = levelTwo.script, level = 2, kinds = kinds, itemTypes = types, dice = alwaysTheHighest, game = game,
        )
        fun GameState.restocked() = runBlocking {
            runner.onEvent(
                listOf<Trigger>(floor), ScriptEvent.ENOUGH_STEPS_WALKED, this@restocked, ScriptStage.silent(), at = floor.location,
            ).state
        }

        val waiting = world.levelFlagSet(2, FlagBit(3))
        assertEquals(world, world.restocked(), "made something before its flag was set")

        val first = waiting.restocked()
        assertEquals(listOf(MonsterTypeId(ZOMBIE) to Location(17, 7)), first.newcomers(waiting).map { it.type to it.location })

        val second = first.restocked()
        assertEquals(listOf(MonsterTypeId(SKELETON) to Location(22, 12)), second.newcomers(first).map { it.type to it.location })
    }

    @Test
    fun `a full floor culls a far monster`() {
        val carried = dungeon.withIndex().first { it.index > 0 && it.value.exists }.index
        val near = one(1, Location(10, 12))
        val far = one(2, Location(20, 20)).copy(pocketItem = carried, place = SquarePlace.NORTH_WEST)
        val full = world.copy(monsters = listOf(near, far) + (3 until 30).map { one(it, Location(20, 21)) })

        val after = full.farMonsterCulled(level = 2, subLevel = 0, kinds = kinds, dice = alwaysTheHighest, rules = MonsterRules.EOB1)

        assertEquals(full.monsters - far, after.monsters)
        assertEquals(1, after.items.count { it.location == far.location && it.level == 2 } - full.items.count { it.location == far.location && it.level == 2 })

        val roomLeft = full.copy(monsters = full.monsters - full.monsters.last())
        assertEquals(roomLeft, roomLeft.farMonsterCulled(level = 2, subLevel = 0, kinds = kinds, dice = alwaysTheHighest, rules = MonsterRules.EOB1))
        assertEquals(full, full.farMonsterCulled(level = 2, subLevel = 0, kinds = kinds, dice = alwaysTheHighest, rules = MonsterRules.EOB2))
    }

    private companion object {
        const val KOBOLD = 0
        const val SKELETON = 2
        const val ZOMBIE = 3
    }
}
