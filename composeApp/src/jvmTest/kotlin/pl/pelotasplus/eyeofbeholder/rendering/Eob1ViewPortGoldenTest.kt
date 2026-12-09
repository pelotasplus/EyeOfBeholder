package pl.pelotasplus.eyeofbeholder.rendering

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Burst
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.DoorIndex
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIconId
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSpell
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.SubLevel
import pl.pelotasplus.eyeofbeholder.data.model.laidOut
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.model.ItemShapes
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test

/**
 * The first game's dungeon: walls, wall decorations and doors. Its monsters
 * and items are not read yet, so none of these scenes has any in view.
 */
@Category(NeedsGameData::class)
class Eob1ViewPortGoldenTest {

    @Test
    fun `level1 where the party starts`() {
        val start = GameTitle.EOB1.startingAt
        checkGolden("eob1-level1-start", GameTitle.EOB1.startingLevel, start.x, start.y, GameTitle.EOB1.startingFacing)
    }

    @Test
    fun `level1 a decorated wall from the first sheet`() =
        checkGolden("eob1-level1-13x21-south", "LEVEL1.INF", 13, 21, Direction.SOUTH)

    @Test
    fun `level1 a decorated wall from the second sheet`() =
        checkGolden("eob1-level1-12x25-north", "LEVEL1.INF", 12, 25, Direction.NORTH)

    @Test
    fun `level1 a door with a button straight ahead`() =
        checkGolden("eob1-level1-door-near", "LEVEL1.INF", 16, 12, Direction.NORTH)

    @Test
    fun `level1 a door three squares off`() =
        checkGolden("eob1-level1-door-far", "LEVEL1.INF", 14, 16, Direction.NORTH)

    @Test
    fun `level1 a door half open`() =
        checkGolden("eob1-level1-door-half-open", "LEVEL1.INF", 16, 12, Direction.NORTH) { sub ->
            sub.copy(maz = sub.maz.withSouthWall(16, 11, Maz.WallType.Door(DoorIndex(0), hasButton = true, state = 2)))
        }

    @Test
    fun `level4 a door that parts`() = checkGolden("eob1-level4-door", "LEVEL4.INF", 7, 3, Direction.NORTH)

    @Test
    fun `level4 a door that parts half open`() = halfOpen("eob1-level4-door-half-open", "LEVEL4.INF", 7, 3)

    @Test
    fun `level7 a door hung from its lintel`() = checkGolden("eob1-level7-door", "LEVEL7.INF", 25, 17, Direction.NORTH)

    @Test
    fun `level7 a door hung from its lintel half open`() = halfOpen("eob1-level7-door-half-open", "LEVEL7.INF", 25, 17)

    @Test
    fun `level10 a door in two halves`() = checkGolden("eob1-level10-door", "LEVEL10.INF", 2, 19, Direction.NORTH)

    @Test
    fun `level10 a door in two halves half open`() = halfOpen("eob1-level10-door-half-open", "LEVEL10.INF", 2, 19)

    @Test
    fun `level12 a low door`() = checkGolden("eob1-level12-door", "LEVEL12.INF", 17, 10, Direction.NORTH)

    @Test
    fun `level12 a low door half open`() = halfOpen("eob1-level12-door-half-open", "LEVEL12.INF", 17, 10)

    @Test
    fun `level12 an open doorway whose door the level never names`() =
        checkGolden("eob1-level12-doorway-unnamed", "LEVEL12.INF", 7, 18, Direction.NORTH)

    @Test
    fun `level1 two things lying a square ahead`() =
        checkGolden("eob1-level1-items-near", "LEVEL1.INF", 14, 15, Direction.NORTH, items = dungeonItems())

    @Test
    fun `level1 two things lying two squares ahead`() =
        checkGolden("eob1-level1-items-far", "LEVEL1.INF", 14, 16, Direction.NORTH, items = dungeonItems())

    @Test
    fun `level1 kobolds one and two squares ahead`() =
        checkGolden("eob1-level1-kobolds-column", "LEVEL1.INF", 20, 9, Direction.NORTH, withMonsters = true)

    @Test
    fun `level1 four kobolds on one square`() =
        checkGolden("eob1-level1-kobolds-four", "LEVEL1.INF", 20, 15, Direction.NORTH, withMonsters = true)

    @Test
    fun `level4 a big spider ahead`() =
        checkGolden("eob1-level4-spider", "LEVEL4.INF", 28, 11, Direction.NORTH, withMonsters = true)

    @Test
    fun `level8 hell hounds in a row`() =
        checkGolden("eob1-level8-hell-hounds", "LEVEL8.INF", 5, 4, Direction.EAST, withMonsters = true)

    @Test
    fun `level8 a hell hound face on`() =
        checkGolden("eob1-level8-hell-hound-face-on", "LEVEL8.INF", 6, 11, Direction.NORTH, withMonsters = true)

    @Test
    fun `a magic missile one square off`() =
        checkGolden("eob1-bolt-missile-near", "LEVEL1.INF", 14, 16, Direction.NORTH, inFlight = aBolt(MonsterSpell.MAGIC_MISSILE, 14, 15))

    @Test
    fun `a magic missile three squares off`() =
        checkGolden("eob1-bolt-missile-far", "LEVEL1.INF", 14, 17, Direction.NORTH, inFlight = aBolt(MonsterSpell.MAGIC_MISSILE, 14, 14))

    @Test
    fun `a lightning bolt two squares off`() =
        checkGolden("eob1-bolt-lightning", "LEVEL1.INF", 14, 16, Direction.NORTH, inFlight = aBolt(MonsterSpell.LIGHTNING_BOLT, 14, 14))

    @Test
    fun `a fireball over the party`() =
        checkGolden("eob1-bolt-fireball-overhead", "LEVEL1.INF", 14, 16, Direction.NORTH, inFlight = aBolt(MonsterSpell.FIREBALL, 14, 16))

    @Test
    fun `a fireball going off a square off`() {
        var burst = Burst.of(Location(14, 15), seededDice())
        repeat(BURNING_FOR) { burst = burst.onward(steps = 1) }
        checkGolden("eob1-bolt-fireball-burst", "LEVEL1.INF", 14, 16, Direction.NORTH, bursting = listOf(burst))
    }

    @Test
    fun `a dagger thrown away one square off`() = checkGolden(
        "eob1-thrown-dagger-going", "LEVEL1.INF", 14, 16, Direction.NORTH,
        items = theDungeon, inFlight = thrown(DAGGER, Location(14, 15), going = Direction.NORTH),
    )

    @Test
    fun `a dagger coming back one square off`() = checkGolden(
        "eob1-thrown-dagger-coming", "LEVEL1.INF", 14, 16, Direction.NORTH,
        items = theDungeon, inFlight = thrown(DAGGER, Location(14, 15), going = Direction.SOUTH),
    )

    @Test
    fun `an arrow going away two squares off`() = checkGolden(
        "eob1-thrown-arrow-far", "LEVEL1.INF", 14, 17, Direction.NORTH,
        items = theDungeon, inFlight = thrown(ARROW, Location(14, 15), going = Direction.NORTH),
    )

    @Test
    fun `a dagger crossing the view`() = checkGolden(
        "eob1-thrown-dagger-across", "LEVEL1.INF", 14, 16, Direction.NORTH,
        items = theDungeon, inFlight = thrown(DAGGER, Location(14, 15), going = Direction.EAST),
    )

    /** The first thing in the dungeon drawn with [icon], in the air over [at]. */
    private fun thrown(icon: ItemIconId, at: Location, going: Direction) = listOf(
        Projectile(
            what = ItemIndex(theDungeon.indexOfFirst { it.icon == icon }),
            at = at,
            place = SquarePlace.NORTH_WEST,
            going = going,
            thrownBy = Projectile.Thrower.AChampion(PartySlot(0)),
        ),
    )

    private fun aBolt(spell: MonsterSpell, x: Int, y: Int) = listOf(
        Projectile(
            what = null,
            at = Location(x, y),
            place = SquarePlace.MIDDLE,
            going = Direction.SOUTH,
            thrownBy = Projectile.Thrower.TheLevel,
            spell = spell,
        ),
    )

    /** Dice that differ from roll to roll and are the same on every run, so a burst can be frozen. */
    private fun seededDice(): Dice {
        var seed = 1L
        return Dice { times, pips, modifier ->
            var total = modifier
            repeat(times) {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                total += ((seed ushr 33) % pips).toInt() + 1
            }
            total
        }
    }

    private fun dungeonItems(): List<Item> = runBlocking {
        laidOut(ItemsRepositoryImpl(ResourceRepositoryImpl(GameTitle.EOB1)).loadItems().getOrThrow().items)
    }

    /** The party at [x],[y] facing north, at a door with a button whose panel is two steps open. */
    private fun halfOpen(name: String, level: String, x: Int, y: Int) =
        checkGolden(name, level, x, y, Direction.NORTH) { sub ->
            sub.copy(maz = sub.maz.withSouthWall(x, y - 1, Maz.WallType.Door(DoorIndex(0), hasButton = true, state = 2)))
        }

    private fun Maz.withSouthWall(x: Int, y: Int, wall: Maz.WallType) =
        copy(squares = squares.map { if (it.x == x && it.y == y) it.copy(south = wall) else it })

    private fun checkGolden(
        name: String,
        level: String,
        x: Int,
        y: Int,
        direction: Direction,
        items: List<Item> = emptyList(),
        withMonsters: Boolean = false,
        inFlight: List<Projectile> = emptyList(),
        bursting: List<Burst> = emptyList(),
        altered: (SubLevel) -> SubLevel = { it },
    ) = runBlocking {
        val repository = repository()
        val inf = repository.loadLevel(level).getOrThrow()
        val sublevel = altered(inf.subLevels.single())
        val frame = repository.renderPosition(
            items = items,
            monsters = if (withMonsters) inf.monsterInstances else emptyList(),
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
            inFlight = inFlight,
            bursting = bursting,
        ).getOrThrow()
        Goldens.check(name, frame.toImage())
    }

    private fun repository(): ViewConeRepositoryImpl {
        val resources = ResourceRepositoryImpl(GameTitle.EOB1)
        val cpsRepository = CpsRepositoryImpl(resources)
        return ViewConeRepositoryImpl(
            infRepository = InfRepositoryImpl(
                resourceRepository = resources,
                mazRepository = MazRepositoryImpl(resources),
                vmpRepository = VmpRepositoryImpl(resources),
                vcnRepository = VcnRepositoryImpl(resources),
                palRepository = PalRepositoryImpl(resources),
                cpsRepository = cpsRepository,
                decRepository = DecRepositoryImpl(resources),
                game = GameTitle.EOB1,
            ),
            cpsRepository = cpsRepository,
            dcrRepository = DcrRepositoryImpl(resources),
            itemShapes = ItemShapes.EOB1,
            monsterRules = MonsterRules.EOB1,
        )
    }

    private companion object {
        /** Far enough into a burst that its sparks have spread and not yet fallen. */
        const val BURNING_FOR = 12

        val DAGGER = ItemIconId(15)
        val ARROW = ItemIconId(16)
    }

    private val theDungeon by lazy { dungeonItems() }
}
