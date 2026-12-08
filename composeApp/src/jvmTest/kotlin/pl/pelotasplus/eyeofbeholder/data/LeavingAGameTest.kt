package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.PcmClip
import pl.pelotasplus.eyeofbeholder.data.model.Volume
import pl.pelotasplus.eyeofbeholder.data.repository.AudioSink
import pl.pelotasplus.eyeofbeholder.data.repository.PlayingSound
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The speaker outlives every game, so a game that is left has to silence
 * what it set going, or it plays on over the next one.
 */
class LeavingAGameTest {

    private class Silenced : AudioSink {
        var stopped = false
        override fun play(clip: PcmClip, volume: Volume, loop: Boolean): PlayingSound =
            ThePlayField.NothingHeard().play(clip, volume, loop)

        override fun stopAll() {
            stopped = true
        }
    }

    @Test
    fun `what the game was playing stops when it is left`() {
        val speaker = Silenced()
        val field = ThePlayField(audioSink = speaker)

        field.leave()

        assertTrue(speaker.stopped)
    }
}
