package pl.pelotasplus.eyeofbeholder.di

import kotlinx.coroutines.runBlocking
import org.koin.core.context.GlobalContext
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.AgentLink
import pl.pelotasplus.eyeofbeholder.agent.AgentTime
import pl.pelotasplus.eyeofbeholder.agent.Inspection
import pl.pelotasplus.eyeofbeholder.agent.Observation
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import pl.pelotasplus.eyeofbeholder.data.di.sharedDataModule
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameChoiceTest {

    @BeforeTest
    fun start() {
        startKoin { modules(sharedDataModule) }
    }

    @AfterTest
    fun stop() {
        stopKoin()
    }

    private val koin get() = GlobalContext.get()

    @Test
    fun `nothing chosen yet means the start screen`() =
        assertNull(koin.get<GameChoice>().chosen.value)

    @Test
    fun `the agent chooses a game from the start screen`() = runBlocking {
        val choice = koin.get<GameChoice>()

        val response = koin.get<AgentLink>()
            .respond("""{"id":1,"method":"act","params":{"action":{"type":"choose","label":"Eye of the Beholder"}}}""")
        response.afterwards?.invoke()

        assertEquals(GameTitle.EOB1, choice.chosen.value)
    }

    @Test
    fun `leaving for the main menu puts the agent at the start screen`() {
        val choice = koin.get<GameChoice>()
        choice.choose(GameTitle.EOB1)

        choice.leave()

        assertTrue("the start screen" in koin.get<AgentLink>().hello())
    }

    @Test
    fun `an unknown name is nothing asked for`() {
        assertNull(GameTitle.fromName("eob3"))
        assertNull(GameTitle.fromName(null))
        assertNull(GameTitle.fromName(""))
    }

    @Test
    fun `names match in either case`() {
        assertEquals(GameTitle.EOB1, GameTitle.fromName("EOB1"))
        assertEquals(GameTitle.EOB2, GameTitle.fromName("eob2"))
    }

    @Test
    fun `choosing a game makes it the one everything is built for`() {
        val choice = koin.get<GameChoice>()

        choice.choose(GameTitle.EOB2)
        assertEquals(GameTitle.EOB2, choice.chosen.value)
        assertEquals(GameTitle.EOB2, koin.get<GameTitle>())

        choice.choose(GameTitle.EOB1)
        assertEquals(GameTitle.EOB1, choice.chosen.value)
        assertEquals(GameTitle.EOB1, koin.get<GameTitle>())
    }

    @Test
    fun `a single built for one game is not kept for the next`() {
        val choice = koin.get<GameChoice>()

        choice.choose(GameTitle.EOB2)
        val second = koin.get<ResourceRepository>()
        choice.choose(GameTitle.EOB1)

        assertNotSame(second, koin.get<ResourceRepository>())
    }

    @Test
    fun `leaving for the main menu builds nothing for any game`() {
        val choice = koin.get<GameChoice>()
        choice.choose(GameTitle.EOB2)

        choice.leave()

        assertNull(choice.chosen.value)
        assertNull(koin.getOrNull<GameTitle>())
    }

    @Test
    fun `the game left for the main menu no longer answers the agent`() = runBlocking {
        val choice = koin.get<GameChoice>()
        choice.choose(GameTitle.EOB2)
        koin.get<AgentLink>().attach(LeftBehind)

        choice.leave()

        val answer = koin.get<AgentLink>().answer("""{"id":1,"method":"observe"}""")
        assertTrue("startScreen" in answer, answer)
    }

    @Test
    fun `a game the agent held still runs on its own once left`() {
        val choice = koin.get<GameChoice>()
        choice.choose(GameTitle.EOB2)
        koin.get<AgentTime>().takeOver()

        choice.leave()

        assertFalse(koin.get<AgentTime>().driving.value)
    }

    private object LeftBehind : AgentLink.Game {
        override fun observation(): Observation? = null
        override fun frame(): ByteArray? = null
        override fun act(action: AgentAction): String? = null
        override fun inspection(): Inspection? = null
        override fun setUp(setup: QaSetup): String? = null
    }
}
