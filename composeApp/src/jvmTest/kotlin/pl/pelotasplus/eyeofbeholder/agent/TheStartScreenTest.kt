package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Before a game is chosen the agent is at the start screen like the person
 * at the game: it is told the two games, and picks one by its name.
 */
class TheStartScreenTest {

    private val time = AgentTime()
    private val link = AgentLink(time)
    private val chosen = mutableListOf<GameTitle>()

    init {
        link.offerGames { chosen += it }
    }

    private fun ask(method: String, params: String = "{}") =
        runBlocking { link.respond("""{"id":1,"method":"$method","params":$params}""") }

    private fun choose(label: String) = ask("act", """{"action":{"type":"choose","label":"$label"}}""")

    @Test
    fun `before a game is chosen the link calls itself the start screen`() {
        val hello = link.hello()
        assertTrue("the start screen" in hello, hello)
        assertFalse("Eye of" in hello, hello)
    }

    @Test
    fun `observe names both games`() {
        val answer = Json.parseToJsonElement(ask("observe").text).jsonObject
        val offered = answer["result"]!!.jsonObject["startScreen"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(listOf("Eye of the Beholder", "Eye of the Beholder II"), offered)
    }

    // The choice reconnects the link under the game's name, so it is made
    // only once the answer to it has gone.
    @Test
    fun `a game is chosen by its name once the answer is sent`() {
        val response = choose("eye of the beholder")

        assertTrue("\"done\":true" in response.text, response.text)
        assertEquals(emptyList(), chosen)
        assertNotNull(response.afterwards).invoke()
        assertEquals(listOf(GameTitle.EOB1), chosen)
    }

    @Test
    fun `a name the start screen does not offer is refused`() {
        val response = choose("Eye of the Beholder III")

        assertTrue("refused" in response.text, response.text)
        assertTrue("Eye of the Beholder II" in response.text, response.text)
        assertNull(response.afterwards)
    }

    @Test
    fun `anything else says what the start screen wants`() {
        val step = ask("act", """{"action":{"type":"step","way":"forward"}}""").text
        assertTrue("start screen" in step && "choose" in step, step)

        val frame = ask("frame").text
        assertTrue("start screen" in frame, frame)
    }

    @Test
    fun `the clock is waited on and let go at the start screen`() {
        assertTrue("waited" in ask("wait", """{"ms":0}""").text)
        assertTrue(time.driving.value)

        assertTrue("released" in ask("release").text)
        assertFalse(time.driving.value)
    }

    @Test
    fun `a wait for no number of milliseconds is still answered`() {
        assertTrue("waited" in ask("wait", """{"ms":"soon"}""").text)
    }

    @Test
    fun `a method that is not a word is answered rather than dropped`() {
        val answer = runBlocking { link.respond("""{"id":1,"method":{"no":1}}""") }.text
        assertTrue("start screen" in answer, answer)
    }

    @Test
    fun `leaving the start screen for itself still lets the clock go`() {
        ask("wait", """{"ms":0}""")

        link.playing(null)

        assertFalse(time.driving.value)
    }

    @Test
    fun `once a game is chosen the link is that game's`() {
        link.playing(GameTitle.EOB1)

        assertTrue("\"Eye of the Beholder\"" in link.hello())
        assertTrue("the game is not ready" in ask("observe").text)
    }

    @Test
    fun `leaving a game offers both again`() {
        link.playing(GameTitle.EOB2)
        link.playing(null)

        assertTrue("the start screen" in link.hello())
        assertTrue("startScreen" in ask("observe").text)
    }
}
