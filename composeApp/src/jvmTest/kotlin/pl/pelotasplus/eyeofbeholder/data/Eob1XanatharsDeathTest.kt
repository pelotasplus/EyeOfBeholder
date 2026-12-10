package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.model.Volume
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The twelfth floor's (28,16): the party are turned south, to face the
 * spiked square (28,17), and only with a monster standing on it does the
 * script ring out, mark the floor's quest done and play Xanathar's death,
 * over the view as they were turned.
 */
@Category(NeedsGameData::class)
class Eob1XanatharsDeathTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val inf: Inf = runBlocking {
        InfRepositoryImpl(
            resourceRepository = resources,
            mazRepository = MazRepositoryImpl(resources),
            vmpRepository = VmpRepositoryImpl(resources),
            vcnRepository = VcnRepositoryImpl(resources),
            palRepository = PalRepositoryImpl(resources),
            cpsRepository = CpsRepositoryImpl(resources),
            decRepository = DecRepositoryImpl(resources),
            game = game,
        ).loadInf("LEVEL12.INF").getOrThrow()
    }

    private val trap = Location(28, 16)
    private val spikes = Location(28, 17)

    private fun steppedOnto(world: GameState): Pair<GameState, RecordingStage> = runBlocking {
        val stage = RecordingStage()
        val after = LevelScriptRunner(inf.script, level = LEVEL, game = game).onEvent(
            triggers = inf.triggers,
            event = ScriptEvent.PARTY_ENTERED,
            state = world,
            stage = stage,
            at = trap,
        ).state
        after to stage
    }

    private val arriving = GameState(party = PartyState(trap, Direction.EAST))

    /**
     * The script asks only whether something stands on the spikes, not what:
     * the floor's own golem there does as well as Xanathar.
     */
    private val withAMonsterOnTheSpikes by lazy {
        arriving.copy(monsters = listOf(inf.monsterInstances.first().copy(location = spikes)))
    }

    @Test
    fun `with a monster on the spikes, the bell rings and Xanathar dies`() {
        val (after, stage) = steppedOnto(withAMonsterOnTheSpikes)

        assertEquals(Direction.SOUTH, after.party.facing)
        assertEquals(
            listOf(
                RecordingStage.Beat.Played(TrackIndex(28), Volume.FULL),
                RecordingStage.Beat.TookTheScreen,
                RecordingStage.Beat.Shown(after.copy(theEndingIsOwed = false)),
                RecordingStage.Beat.PlayedXanatharsDeath,
            ),
            stage.beats,
        )
        assertTrue(after.isGlobalFlagSet(FlagBit(12)))
        assertTrue(after.theEndingIsOwed, "his death did not win the game")
    }

    @Test
    fun `with the spikes bare, nothing but the turn`() {
        val (after, stage) = steppedOnto(arriving)

        assertEquals(Direction.SOUTH, after.party.facing)
        assertEquals(emptyList(), stage.beats)
        assertFalse(after.isGlobalFlagSet(FlagBit(12)))
        assertFalse(after.theEndingIsOwed)
    }

    private companion object {
        const val LEVEL = 12
    }
}
