package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The first game's files, as staging unpacked them from its archives.
 *
 * A packed file says in its header how big it comes out, so one that
 * unpacks to that size was cut from its archive at the right place.
 */
@Category(NeedsGameData::class)
class Eob1StagedFilesTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)

    @Test
    fun `every level of the first game is there`() = runBlocking {
        val levels = resources.listResources(".INF").getOrThrow()

        assertEquals((1..12).map { "LEVEL$it.INF" }.toSet(), levels.toSet())
    }

    @Test
    fun `the wall sets are there`() = runBlocking {
        val tiles = resources.listResources(".VCN").getOrThrow()

        assertEquals(setOf("BRICK.VCN", "BLUE.VCN", "GREEN.VCN", "DROW.VCN", "XANATHA.VCN"), tiles.toSet())
    }

    @Test
    fun `every packed file unpacks to the size it promises`() = runBlocking {
        val wrong = listOf(".CPS", ".VCN", ".INF")
            .flatMap { resources.listResources(it).getOrThrow() }
            .mapNotNull { name ->
                val bytes = resources.readResource("files/$name")
                val reader = ByteReader(bytes)
                reader.readU16LE()
                reader.readU16LE()
                val promised = reader.readU32LE()

                val unpacked = runCatching { resources.decompressResource("files/$name").bytes }
                when {
                    unpacked.isFailure -> "$name: ${unpacked.exceptionOrNull()?.message}"
                    unpacked.getOrThrow().size != promised -> "$name: ${unpacked.getOrThrow().size}, promised $promised"
                    else -> null
                }
            }

        assertEquals(emptyList(), wrong)
    }
}
