package pl.pelotasplus.eyeofbeholder.data

import eyeofbeholder.composeapp.generated.resources.Res
import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue

@Category(NeedsGameData::class)
class EachGameInItsOwnFolderTest {

    @Test
    fun `the second game's levels are listed from its own manifest`() = runBlocking {
        val levels = ResourceRepositoryImpl(GameTitle.EOB2).listResources(".INF").getOrThrow()

        assertTrue("LEVEL1.INF" in levels, "got $levels")
    }

    @Test
    fun `a name is read from under the game's folder`() = runBlocking {
        val viaTheGame = ResourceRepositoryImpl(GameTitle.EOB2).readResource("files/LEVEL1.INF")
        val fromTheFolder = Res.readBytes("files/eob2/LEVEL1.INF")

        assertContentEquals(fromTheFolder, viaTheGame.asByteArray())
    }
}
