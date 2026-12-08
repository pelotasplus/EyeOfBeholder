package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.ItemShapes
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSheet
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DcrRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The monsters each of the first game's levels starts with, and how they look. */
@Category(NeedsGameData::class)
class Eob1MonstersReadTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val cps = CpsRepositoryImpl(resources)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), cps, DecRepositoryImpl(resources), game = GameTitle.EOB1,
    )
    private val views = ViewConeRepositoryImpl(infs, cps, DcrRepositoryImpl(resources), ItemShapes.EOB1)

    private fun level(n: Int) = runBlocking { infs.loadInf("LEVEL$n.INF").getOrThrow() }

    @Test
    fun `level 1's sheets`() {
        val sheets = level(1).subLevels.single().monsterGfx
        assertEquals(listOf("KOBOLD" to 1, "LEECH" to 0), sheets.map { it.name to it.sizeClass })
        assertEquals(listOf(0, 1), sheets.map { it.slot })
        assertTrue(sheets.none { it.hasDecorations })
    }

    @Test
    fun `level 4 has one sheet`() {
        val sheets = level(4).subLevels.single().monsterGfx
        assertEquals(listOf(Triple("SPIDER", 2, 0)), sheets.map { Triple(it.name, it.sizeClass, it.slot) })
    }

    @Test
    fun `group turns`() {
        assertEquals(listOf(25, 25, 35, 35).map(::Ticks), (0..3).map { level(1).groupTurns!!.of(it) })
        assertEquals(listOf(15, 15, 35, 35).map(::Ticks), (0..3).map { level(12).groupTurns!!.of(it) })
    }

    @Test
    fun `the kinds are the whole game's`() {
        assertEquals(Eob1MonsterKinds.all, level(7).subLevels.single().monsters)
    }

    @Test
    fun `every level's monsters`() {
        for (n in 1..LEVELS) {
            val inf = level(n)
            val sheets = inf.subLevels.single().monsterGfx
            assertTrue(inf.monsterInstances.isNotEmpty(), "level $n")
            inf.monsterInstances.forEach { monster ->
                val said = "level $n slot ${monster.index}"
                assertTrue(monster.location != Location(0, 0), said)
                assertTrue(monster.type.value in 0..21, said)
                assertTrue(monster.gfxIndex in 0..1, said)
                assertEquals(SHEET_OF[monster.type.value], sheets[monster.gfxIndex].name, said)
            }
        }
    }

    /** Six sheets are written with a 1 after the name, and must still be found. */
    @Test
    fun `each kind has its look`() = runBlocking {
        for (n in 1..LEVELS) {
            val sheets = views.loadMonsterSheets(level(n).subLevels.single())
            assertTrue(sheets.none { it === MonsterSheet.EMPTY }, "level $n")
        }
    }

    private companion object {
        const val LEVELS = 12

        val SHEET_OF = listOf(
            "KOBOLD", "LEECH", "SKELETON", "ZOMBIE", "KUOTOA", "FLIND", "SPIDER", "DWARF",
            "SKELWAR", "DISBEAST", "MANTIS", "SHINDIA", "DROWELF", "GOLEM", "MAGE", "DRIDER",
            "KENKU", "MFLAYER", "RUST", "XORN", "HELLHND", "XANATH",
        )
    }
}
