package pl.pelotasplus.eyeofbeholder.data.repository

import co.touchlab.kermit.Logger
import kotlinx.serialization.json.Json
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.Preferences
import pl.pelotasplus.eyeofbeholder.data.model.SavedGame

/**
 * Saving and loading a game, in our own format.
 *
 * The [SaveStore] underneath knows where bytes live and nothing else; this
 * knows what they mean. Reading the game's own save files is
 * [OriginalSaveRepository]'s job and stays separate — one reads a format we do
 * not write, the other writes a format the game itself cannot read.
 */
interface SavedGameRepository {

    /** The game's six, in the order the list shows them. */
    val slots: List<SaveSlot>

    /** What is in each slot, for a list to draw. Absent slots are empty ones. */
    suspend fun saved(): Map<SaveSlot, SavedGame>

    suspend fun load(slot: SaveSlot): Result<SavedGame>

    suspend fun save(
        slot: SaveSlot,
        description: String,
        savedAt: Long,
        level: Int,
        subLevel: Int = 0,
        champions: List<Champion>,
        world: GameState,
        messages: List<PlayField.Message> = emptyList(),
        preferences: Preferences = Preferences(),
    ): Result<SavedGame>

    suspend fun erase(slot: SaveSlot): Result<Unit>
}

class SavedGameRepositoryImpl(
    private val store: SaveStore,
    game: GameTitle,
) : SavedGameRepository {

    override val slots: List<SaveSlot> = SaveSlot.numberedFor(game)

    /**
     * A slot that cannot be read is left out of the list rather than shown as
     * something the player can load — but it is said out loud, because a save
     * silently missing from the list looks exactly like one that was never
     * written, and the difference matters: the bytes are still there.
     */
    override suspend fun saved(): Map<SaveSlot, SavedGame> =
        store.written().filter { it in slots }.mapNotNull { slot ->
            load(slot)
                .onFailure { Logger.e(it) { "Cannot read what is saved in ${slot.name}" } }
                .getOrNull()
                ?.let { slot to it }
        }.toMap()

    override suspend fun load(slot: SaveSlot): Result<SavedGame> = runCatching {
        val contents = store.read(slot) ?: error("Nothing saved in ${slot.name}")
        val saved = json.decodeFromString<SavedGame>(contents)
        // a save written before pages were kept closed up
        saved.copy(
            champions = saved.champions.map {
                it.copy(mageSpells = it.mageSpells.readyFirst(), clericSpells = it.clericSpells.readyFirst())
            },
        )
    }

    override suspend fun save(
        slot: SaveSlot,
        description: String,
        savedAt: Long,
        level: Int,
        subLevel: Int,
        champions: List<Champion>,
        world: GameState,
        messages: List<PlayField.Message>,
        preferences: Preferences,
    ): Result<SavedGame> = runCatching {
        SavedGame(
            description = description,
            savedAt = savedAt,
            level = level,
            subLevel = subLevel,
            champions = champions,
            world = world.saved(),
            messages = messages,
            preferences = preferences,
        ).also { store.write(slot, json.encodeToString(it)) }
    }

    override suspend fun erase(slot: SaveSlot): Result<Unit> = runCatching {
        store.erase(slot)
    }

    private companion object {
        /**
         * Unknown keys are ignored so that a save written by a later build
         * still opens in an earlier one, minus whatever it did not know about.
         * Defaults are written out so a save can be read without them.
         *
         * Not pretty printed: a heavily played world is a quarter of a
         * megabyte with the whitespace in, and the web writes this into a
         * budget of about five. Exporting one to a file can afford to be
         * readable; storing it cannot.
         */
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
