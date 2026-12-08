package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.runBlocking
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhichGameTheAgentIsToldTest {

    private val link = AgentLink(AgentTime())

    @Test
    fun `the first game is named without the second's numeral`() {
        link.playing(GameTitle.EOB1)
        val hello = link.hello()
        assertTrue("\"Eye of the Beholder\"" in hello, hello)
        assertFalse("II" in hello, hello)
    }

    @Test
    fun `the second game is named as the second`() {
        link.playing(GameTitle.EOB2)
        assertTrue("Eye of the Beholder II" in link.hello())
    }

    // Until the new game's play field attaches, the one left behind must not
    // be what answers under the new game's name.
    @Test
    fun `the game left behind no longer answers`() = runBlocking {
        link.playing(GameTitle.EOB2)
        link.attach(LeftBehind)
        link.playing(GameTitle.EOB1)

        val answer = link.answer("""{"id":1,"method":"observe"}""")
        assertTrue("the game is not ready" in answer, answer)
    }

    private object LeftBehind : AgentLink.Game {
        override fun observation(): Observation? = null
        override fun frame(): ByteArray? = null
        override fun act(action: AgentAction): String? = "left behind"
        override fun inspection(): Inspection? = null
        override fun setUp(setup: QaSetup): String? = null
    }
}
