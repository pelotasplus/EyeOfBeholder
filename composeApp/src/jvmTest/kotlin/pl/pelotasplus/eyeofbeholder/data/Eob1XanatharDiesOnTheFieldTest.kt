package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PcmClip
import pl.pelotasplus.eyeofbeholder.data.model.SoundBank
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.model.Volume
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath
import pl.pelotasplus.eyeofbeholder.data.repository.AudioSink
import pl.pelotasplus.eyeofbeholder.data.repository.NotPlaying
import pl.pelotasplus.eyeofbeholder.data.repository.PlayingSound
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * The trap on the twelfth floor sprung on the field: the party step onto
 * (28,16) with Xanathar on the spikes in front of it, and his death is played
 * there, holding them while it lasts and heard as it plays. A script holding
 * the party holds the monsters too, so he does not fight on through it.
 */
@Category(NeedsGameData::class)
class Eob1XanatharDiesOnTheFieldTest {

    private class Heard : AudioSink {
        val clips = mutableListOf<PcmClip>()

        override fun play(clip: PcmClip, volume: Volume, loop: Boolean): PlayingSound {
            synchronized(clips) { clips += clip }
            return NotPlaying
        }

        override fun stopAll() = Unit
    }

    @Test
    fun `the party are held while he dies, then let go`() = runBlocking {
        val heard = Heard()
        val field = ThePlayField(GameTitle.EOB1, heard)
        try {
            field.opened("LEVEL12.INF", Location(28, 15), Direction.SOUTH)
            field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
            assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(XANATHAR, ahead = 2)))

            field.agentTime.takeOver()
            val unhurt = requireNotNull(field.viewModel.observation()).party.map { it.hitPoints }
            assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))

            val lasts = XanatharsDeath.STEPS.sumOf { it.holds.inMilliseconds }
            val rest = XanatharsDeath.STEPS.last().holds.inMilliseconds
            field.agentTime.advance(lasts - rest / 2)
            val dying = requireNotNull(field.viewModel.observation())
            assertEquals(HELD_BY_THE_SCRIPT, dying.busy, "the party were let go before he had finished dying")
            assertEquals(unhurt, dying.party.map { it.hitPoints }, "he fought on while he died")

            var waited = 0L
            while (field.viewModel.observation()?.busy == HELD_BY_THE_SCRIPT && waited < rest + A_MARGIN) {
                field.agentTime.advance(POLL)
                waited += POLL
            }
            assertNotEquals(HELD_BY_THE_SCRIPT, field.viewModel.observation()?.busy, "the party were still held after he had died")

            val falling = requireNotNull(SoundRepositoryImpl(ResourceRepositoryImpl(GameTitle.EOB1)).clip(SoundBank("ADLIB"), A_PANE_DROPPING).getOrThrow())
            val heardFalling = synchronized(heard.clips) { heard.clips.count { it.samples.contentEquals(falling.samples) } }
            assertEquals(XanatharsDeath.STEPS.count { it is XanatharsDeath.Step.PaneDrops }, heardFalling)
        } finally {
            field.leave()
        }
    }

    private companion object {
        const val XANATHAR = "xanath"

        /** What the agent is told while a script has the party, which a fight or a menu would not say. */
        const val HELD_BY_THE_SCRIPT = "a script is moving the party"

        /** Heard on every drop of the pane and nowhere else on the floor. */
        val A_PANE_DROPPING = TrackIndex(119)

        const val POLL = 50L
        const val A_MARGIN = 2_000L
    }
}
