package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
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
import kotlin.test.assertTrue

/**
 * The first game's level files, whose header is laid out differently from the
 * second game's: shorter names, no marker before each part, no palette or
 * sound named, and the monsters the level starts with written into it.
 */
@Category(NeedsGameData::class)
class Eob1LevelHeaderTest {

    private fun eob1Levels(): InfRepositoryImpl {
        val resources = ResourceRepositoryImpl(GameTitle.EOB1)
        val cps = CpsRepositoryImpl(resources)
        return InfRepositoryImpl(
            resources,
            MazRepositoryImpl(resources),
            VmpRepositoryImpl(resources),
            VcnRepositoryImpl(resources),
            PalRepositoryImpl(resources),
            cps,
            DecRepositoryImpl(resources),
            game = GameTitle.EOB1,
        )
    }

    @Test
    fun `the first level is built of brick`() = runBlocking {
        val inf = eob1Levels().loadInf("LEVEL1.INF").getOrThrow()
        val sub = inf.subLevels.single()

        assertEquals("LEVEL1.MAZ", sub.maz.name)
        assertEquals("BRICK.VMP", sub.vmp.name)
        assertEquals("BRICK.PAL", sub.palette.name)
    }

    @Test
    fun `its walls are decorated from the brick set`() = runBlocking {
        val sub = eob1Levels().loadInf("LEVEL1.INF").getOrThrow().subLevels.single()

        assertTrue(sub.decorations.isNotEmpty())
        assertEquals(setOf("BRICK1.CPS", "BRICK2.CPS", "BRICK3.CPS"), sub.decorations.map { it.cps.name }.toSet())
    }

    @Test
    fun `every level's header reads`() = runBlocking {
        (1..12).forEach { eob1Levels().loadInf("LEVEL$it.INF").getOrThrow() }
    }
}
