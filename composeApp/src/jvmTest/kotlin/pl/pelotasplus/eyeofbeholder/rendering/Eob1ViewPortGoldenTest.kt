package pl.pelotasplus.eyeofbeholder.rendering

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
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
 * The first game's dungeon, walls and wall decorations only: its doors'
 * panels, monsters and items are not read yet, so none of these scenes has
 * any in view.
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

    private fun checkGolden(name: String, level: String, x: Int, y: Int, direction: Direction) = runBlocking {
        val repository = repository()
        val sublevel = repository.loadLevel(level).getOrThrow().subLevels.single()
        val frame = repository.renderPosition(
            items = emptyList(),
            monsters = emptyList(),
            sublevel = sublevel,
            playerX = x,
            playerY = y,
            direction = direction,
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
        )
    }
}
