package pl.pelotasplus.eyeofbeholder.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.agent.SeenDialogue
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PcmClip
import pl.pelotasplus.eyeofbeholder.data.model.SoundBank
import pl.pelotasplus.eyeofbeholder.data.model.TheFirstEnding
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.model.Volume
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath
import pl.pelotasplus.eyeofbeholder.data.repository.AudioSink
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.NotPlaying
import pl.pelotasplus.eyeofbeholder.data.repository.PlayingSound
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The trap on the twelfth floor sprung on the field: the party step onto
 * (28,16) with Xanathar on the spikes in front of it, and his death is played
 * there, holding them while it lasts and heard as it plays. A script holding
 * the party holds the monsters too, so he does not fight on through it, and
 * once it is over the game has been won.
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

            // His death wins the game: the ending is read, still held, and
            // the game is then begun again. The party are let go where it
            // starts, never back beside him. Between the two no floor is open
            // at all, and nothing is told.
            var waited = 0L
            while (field.viewModel.observation()?.dialogue == null && waited < rest + A_MARGIN) {
                field.agentTime.advance(POLL)
                waited += POLL
            }
            val reading = requireNotNull(field.viewModel.observation())
            assertEquals(XANATHAR_DIES_ON to THE_TRAP, reading.level to reading.at, "the ending was not read where he died")
            assertTheEndingRead(readTheEnding(field))

            waited = 0L
            fun stillHeld() = field.viewModel.observation().let { it == null || it.busy == HELD_BY_THE_SCRIPT }
            while (stillHeld() && waited < A_MARGIN) {
                field.agentTime.advance(POLL)
                waited += POLL
            }
            val letGo = requireNotNull(field.viewModel.observation()) { "the party were still held after he had died" }
            assertNotEquals(HELD_BY_THE_SCRIPT, letGo.busy, "the party were still held after he had died")
            assertEquals(Triple(1, GameTitle.EOB1.startingAt, GameTitle.EOB1.startingFacing), Triple(letGo.level, letGo.at, letGo.facing), "the party were let go on his floor")

            val falling = requireNotNull(sounds.clip(SoundBank("ADLIB"), A_PANE_DROPPING).getOrThrow())
            val heardFalling = synchronized(heard.clips) { heard.clips.count { it.samples.contentEquals(falling.samples) } }
            assertEquals(XanatharsDeath.STEPS.count { it is XanatharsDeath.Step.PaneDrops }, heardFalling)

            val ending = requireNotNull(sounds.clip(SoundBank("ADLIB"), TheFirstEnding.HEARD).getOrThrow())
            assertEquals(1, synchronized(heard.clips) { heard.clips.count { it.samples.contentEquals(ending.samples) } }, "the ending was not heard once")
        } finally {
            field.leave()
        }
    }

    /**
     * A party that found the other eleven bonuses earns the twelfth on the
     * trap, and the ending goes on past text 51 to a page of their names and
     * their password, read off with MORE like the rest. The starting four's
     * names square and sum to 191417, 2ebb9, and the page writes its low
     * sixteen bits.
     */
    @Test
    fun `with all twelve bonuses the ending names the party`() = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened("LEVEL12.INF", Location(28, 15), Direction.SOUTH)
            field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
            (1..11).forEach { bit -> assertNull(field.viewModel.setUp(QaSetup.GlobalFlag(bit))) }
            assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(XANATHAR, ahead = 2)))

            field.agentTime.takeOver()
            assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))
            var waited = 0L
            while (field.viewModel.observation()?.dialogue == null && waited < A_WHILE) {
                field.agentTime.advance(POLL)
                waited += POLL
            }
            val ending = readTheEnding(field)
            assertTrue(ending.wentBlack, "the screen did not fade to black before the new game")
            val read = ending.read

            val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()
            val text = DialogueTextRepositoryImpl(resources).text(TheFirstEnding.TEXT).getOrThrow()
            val ownPages = TheFirstEnding.pages(text, font).size
            assertEquals(ownPages + 1, read.size, "pages read")
            assertEquals(List(ownPages) { true } + false, read.map { it.moreToRead })
            assertEquals(
                words(
                    "Congratulations on completing all 12 Beholder Bonuses. " +
                        "The names of the character in your winning Beholder Bonus party are: " +
                        "PERICLES \"STUMPY\" WOLFSPIRIT LAURANN Password: ebb9",
                ),
                words(read.last().says.joinToString(" ")),
            )
            assertEquals(listOf(DialogueScene.MORE), read.last().buttons.map(String::lowercase))
        } finally {
            field.leave()
        }
    }

    /**
     * Xanathar a square ahead on one hit point, and daggers thrown at him
     * until one lands: a kill made on the fight clock rather than by a hand.
     * A new game is then what the party are in: on the first floor, with its
     * champions and its dungeon, and nothing remembered of the floor he fell
     * on.
     */
    @Test
    fun `killed by a dagger in flight, he wins a new game with its party`() = runBlocking {
        // Who wins the fight is down to the dice, and what is tested is what
        // follows his death: a party he kills first is set up again.
        var field: ThePlayField? = null
        for (attempt in 1..ATTEMPTS) {
            field?.leave()
            field = ThePlayField(GameTitle.EOB1)
            if (killedWithADagger(field)) break
        }
        val won = requireNotNull(field)
        try {
            assertNotNull(won.viewModel.observation()?.dialogue, "he was not killed in $ATTEMPTS attempts")
            wonByADagger(won)
        } finally {
            won.leave()
        }
    }

    /** Xanathar a square ahead on one hit point, daggers thrown until he dies or the party do. */
    private suspend fun killedWithADagger(field: ThePlayField): Boolean {
        field.opened("LEVEL12.INF", Location(28, 15), Direction.SOUTH)
        field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(XANATHAR, ahead = 1)))
        assertNull(field.viewModel.setUp(QaSetup.BringLow))

        field.agentTime.takeOver()
        var tries = 0
        while (field.viewModel.observation()?.dialogue == null && tries < MANY_TRIES) {
            if (field.viewModel.state.value.game.nobodyIsStanding) return false
            field.viewModel.setUp(QaSetup.GiveItem(A_DAGGER))
                ?: field.viewModel.act(AgentAction.Throw(AgentAction.Side.LEFT))
            field.agentTime.advance(A_TURN)
            tries++
        }
        return field.viewModel.observation()?.dialogue != null
    }

    private suspend fun wonByADagger(field: ThePlayField) {
        // Won by a throw the party are not held, but the game is over:
        // nothing but reading the ending is done any more.
        assertNotNull(field.viewModel.act(AgentAction.FrontRankStrikes), "the front rank swung behind the ending")
        assertNotNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)), "the party stepped behind the ending")
        assertTheEndingRead(readTheEnding(field))

        field.until("a new game") { field.viewModel.observation()?.level == 1 }
        field.agentTime.advance(A_TURN)
        val begun = field.viewModel.state.value
        assertEquals(GameTitle.EOB1.startingAt, begun.game.party.position)
        assertTrue(begun.game.champions.isNotEmpty(), "the new game has nobody in it")
        assertTrue(begun.game.items.isNotEmpty(), "the new game has nothing lying in it")
        assertNull(begun.game.remembersOn(XANATHAR_DIES_ON), "the new game remembers the floor he fell on")
    }

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val sounds = SoundRepositoryImpl(resources)

    private class Ending(val read: List<SeenDialogue>, val wentBlack: Boolean)

    /**
     * Every page of the ending put up, each answered as it comes, until the
     * new game is open; and whether the screen was ever wholly black on the
     * way. Every frame is kept as it is put up rather than polled, and judged
     * afterwards: the black one lasts only until the new game is drawn.
     */
    private suspend fun readTheEnding(field: ThePlayField): Ending = coroutineScope {
        val frames = mutableListOf<ImageBitmap>()
        val watching = launch(Dispatchers.Unconfined) {
            field.viewModel.state.map { it.viewPort }.distinctUntilChanged().collect { frame ->
                if (frame != null) synchronized(frames) { frames += frame }
            }
        }
        val read = mutableListOf<SeenDialogue>()
        try {
            var waited = 0L
            while (field.viewModel.observation()?.level != 1 && waited < A_WHILE) {
                val up = field.viewModel.observation()?.dialogue
                if (up != null && up != read.lastOrNull()) {
                    read += up
                    assertNull(field.viewModel.act(AgentAction.Answer(0)))
                }
                field.agentTime.advance(POLL)
                waited += POLL
            }
        } finally {
            watching.cancel()
        }
        Ending(read, synchronized(frames) { frames.toList() }.any { it.isBlack() })
    }

    private fun ImageBitmap.isBlack(): Boolean {
        val pixels = toPixelMap()
        return (0 until width).all { x ->
            (0 until height).all { y -> pixels[x, y].let { it.red == 0f && it.green == 0f && it.blue == 0f } }
        }
    }

    /**
     * Text 51 a boxful at a time, every word of it, each page read off with
     * MORE; then the screen faded to black before the new game.
     */
    private suspend fun assertTheEndingRead(ending: Ending) {
        assertTrue(ending.wentBlack, "the screen did not fade to black before the new game")
        val read = ending.read
        val font = FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow()
        val text = DialogueTextRepositoryImpl(resources).text(TheFirstEnding.TEXT).getOrThrow()
        val pages = TheFirstEnding.pages(text, font)
        assertEquals(pages.size, read.size, "pages read")
        assertEquals(List(pages.size) { listOf(DialogueScene.MORE) }, read.map { it.buttons.map(String::lowercase) })
        assertEquals(List(pages.size) { it < pages.lastIndex }, read.map { it.moreToRead }, "whether more was said to follow")
        assertEquals(words(text.pages.joinToString(" ")), words(read.joinToString(" ") { it.says.joinToString(" ") }))
    }

    private fun words(of: String) = of.split(Regex("\\s+")).filter { it.isNotEmpty() }

    private companion object {
        const val A_WHILE = 20_000L
        const val XANATHAR = "xanath"
        const val XANATHAR_DIES_ON = 12
        val THE_TRAP = Location(28, 16)
        const val A_DAGGER = "dagger"
        const val A_TURN = 500L
        const val MANY_TRIES = 40
        const val ATTEMPTS = 6

        /** What the agent is told while a script has the party, which a fight or a menu would not say. */
        const val HELD_BY_THE_SCRIPT = "a script is moving the party"

        /** Heard on every drop of the pane and nowhere else on the floor. */
        val A_PANE_DROPPING = TrackIndex(119)

        const val POLL = 50L
        const val A_MARGIN = 2_000L
    }
}
