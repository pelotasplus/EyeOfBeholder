package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.repository.FileSaveStore
import pl.pelotasplus.eyeofbeholder.data.repository.SaveSlot
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepositoryImpl
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Both games share one store, and neither sees the other's six. */
class SavesPerGameTest {

    private val store = FileSaveStore(createTempDirectory("eob-saves-per-game").toFile())
    private val world = GameState(
        party = PartyState(position = GameTitle.EOB2.startingAt, facing = GameTitle.EOB2.startingFacing),
    )

    // saves already on disk are named slot1..slot6, and must keep opening
    @Test
    fun `the second game's slots keep their names`() =
        assertEquals((1..6).map { "slot$it" }, SaveSlot.numberedFor(GameTitle.EOB2).map { it.name })

    @Test
    fun `the first game has six slots of its own`() {
        val first = SaveSlot.numberedFor(GameTitle.EOB1)
        assertEquals(6, first.size)
        assertTrue(first.none { it in SaveSlot.numberedFor(GameTitle.EOB2) })
        assertEquals(12, SaveSlot.all.toSet().size)
    }

    @Test
    fun `a save in one game is not offered in the other`() = runBlocking {
        val second = SavedGameRepositoryImpl(store, GameTitle.EOB2)
        second.save(second.slots[0], "x", 0, 1, champions = emptyList(), world = world).getOrThrow()

        assertTrue(SavedGameRepositoryImpl(store, GameTitle.EOB1).saved().isEmpty())
        assertEquals(1, second.saved().size)
    }
}
