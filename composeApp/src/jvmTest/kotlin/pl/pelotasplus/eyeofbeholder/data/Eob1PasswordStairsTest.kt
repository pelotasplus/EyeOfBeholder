package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptQuestion
import pl.pelotasplus.eyeofbeholder.data.model.ScriptStage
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
 * The two stairs that once asked for a word from the manual. The question is
 * left out, so they take the party down like any other stairs.
 */
@Category(NeedsGameData::class)
class Eob1PasswordStairsTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)

    @Test
    fun `the stairs on the first floor go down without a question`() =
        assertGoesDownWithNothingAsked(level = 1, Location(18, 23), Direction.EAST)

    @Test
    fun `the stairs on the sixth floor go down without a question`() =
        assertGoesDownWithNothingAsked(level = 6, Location(1, 20), Direction.WEST)

    private fun assertGoesDownWithNothingAsked(level: Int, square: Location, facing: Direction) = runBlocking {
        val inf = InfRepositoryImpl(
            resourceRepository = resources,
            mazRepository = MazRepositoryImpl(resources),
            vmpRepository = VmpRepositoryImpl(resources),
            vcnRepository = VcnRepositoryImpl(resources),
            palRepository = PalRepositoryImpl(resources),
            cpsRepository = CpsRepositoryImpl(resources),
            decRepository = DecRepositoryImpl(resources),
            game = game,
        ).loadInf("LEVEL$level.INF").getOrThrow()

        val notes = mutableListOf<String>()
        val asked = mutableListOf<ScriptQuestion>()
        val stage = object : ScriptStage by ScriptStage.silent() {
            override fun notImplemented(what: String) {
                notes += what
            }

            override suspend fun ask(question: ScriptQuestion): DialogAnswer {
                asked += question
                return DialogAnswer(1)
            }

            override suspend fun takesTheScreen() {
                notes += "took the screen"
            }

            override fun takesTheParty() {
                notes += "took the party"
            }
        }

        val run = LevelScriptRunner(inf.script, level = level, game = game).onEvent(
            triggers = inf.triggers,
            event = ScriptEvent.PARTY_ENTERED,
            state = GameState(party = PartyState(square, facing)),
            stage = stage,
            at = square,
        )

        assertEquals(emptyList(), notes)
        assertEquals(emptyList(), asked)
        assertEquals(level + 1, run.changeLevel?.level)
    }
}
