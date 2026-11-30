package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.GroupTurns
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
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
import kotlin.test.assertNull

class HowOftenEachGroupMovesTest {

    @Test
    fun `a level that names no pair leaves every group at twenty ticks`() {
        val turns = GroupTurns()

        (0 until GroupTurns.GROUPS).forEach { assertEquals(Ticks(20), turns.of(it)) }
    }

    @Test
    fun `a pair names two groups at once`() {
        val turns = GroupTurns().withPair(1, Ticks(15))

        assertEquals(listOf(20, 20, 15, 15), (0 until GroupTurns.GROUPS).map { turns.of(it).value })
    }
}

@Category(NeedsGameData::class)
class HowOftenEachGroupMovesOnTheFloorsTest {

    private val resources = ResourceRepositoryImpl()

    private fun load(name: String): Inf = runBlocking {
        InfRepositoryImpl(
            resourceRepository = resources,
            mazRepository = MazRepositoryImpl(resources),
            vmpRepository = VmpRepositoryImpl(resources),
            vcnRepository = VcnRepositoryImpl(resources),
            palRepository = PalRepositoryImpl(resources),
            cpsRepository = CpsRepositoryImpl(resources),
            decRepository = DecRepositoryImpl(resources),
        ).loadInf(name).getOrThrow()
    }

    // LEVEL16.INF's Block B opens EC 00 19 01 0F FF: groups 0 and 1 wait 0x19,
    // groups 2 and 3 wait 0x0F. Dran is made in group 1.
    @Test
    fun `the last floor times its first pair slower and its second faster`() {
        val turns = load("LEVEL16.INF").groupTurns!!

        assertEquals(listOf(25, 25, 15, 15), (0 until GroupTurns.GROUPS).map { turns.of(it).value })
    }

    // LEVEL10.INF's Block B opens FF: no monsters and no group delays.
    @Test
    fun `a floor whose file names no delays keeps the ones it was entered with`() {
        assertNull(load("LEVEL10.INF").groupTurns)
    }
}
