package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Door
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

/**
 * The first game names its doors in four header bytes, a kind and a shape
 * slot for each of two, and cuts every door from one shared sheet.
 */
@Category(NeedsGameData::class)
class Eob1DoorsTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val levels = InfRepositoryImpl(
        resources,
        MazRepositoryImpl(resources),
        VmpRepositoryImpl(resources),
        VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources),
        CpsRepositoryImpl(resources),
        DecRepositoryImpl(resources),
        game = GameTitle.EOB1,
    )

    @Test
    fun `every level's header names its doors`() = runBlocking {
        (1..12).forEach { level ->
            val header = resources.decompressResource("files/LEVEL$level.INF").bytes
            val kinds = listOf(header[DOOR_HEADER].toInt(), header[DOOR_HEADER + 2].toInt())
            val sub = levels.loadInf("LEVEL$level.INF").getOrThrow().subLevels.single()

            assertEquals(kinds.count { it != NONE }, sub.doors.size, "LEVEL$level header $kinds")
        }
    }

    @Test
    fun `level 1 has one kind of door`() = runBlocking {
        val sub = levels.loadInf("LEVEL1.INF").getOrThrow().subLevels.single()
        val door = sub.doors.single()

        assertEquals("DOOR.CPS", door.cps.name)
        assertEquals(
            listOf(
                Door.Rectangle(x = 0, y = 0, w = 80, h = 72),
                Door.Rectangle(x = 136, y = 152, w = 56, h = 47),
                Door.Rectangle(x = 200, y = 72, w = 32, h = 29),
            ),
            door.rectangles,
        )
    }

    private companion object {
        /** After the script offset and three 12-byte names. */
        const val DOOR_HEADER = 2 + 3 * 12
        const val NONE = 0xFF
    }
}
