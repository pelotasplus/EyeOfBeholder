package pl.pelotasplus.eyeofbeholder.gamedata

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WhereToStageFromTest {

    private val bothThere: (File) -> Boolean = { true }

    @Test
    fun `nothing given means the games beside the checkout`() {
        val staging = stagingFrom(emptyList(), bothThere)!!
        assertEquals(File("../EOB1"), staging.firstGame)
        assertEquals(File("../EOB2"), staging.secondGame)
        assertEquals(File("composeApp/src/commonMain/composeResources/files"), staging.files)
    }

    @Test
    fun `a game not beside the checkout is skipped when it was not asked for`() {
        val staging = stagingFrom(emptyList()) { it.path == "../EOB2" }!!
        assertNull(staging.firstGame)
        assertEquals(File("../EOB2"), staging.secondGame)
    }

    @Test
    fun `a game asked for by name has to be there`() {
        assertFailsWith<IllegalArgumentException> { stagingFrom(listOf("/nowhere/EOB1"), { false }) }
    }

    @Test
    fun `a dash skips a game`() =
        assertNull(stagingFrom(listOf("-", "../EOB2"), bothThere)!!.firstGame)

    @Test
    fun `more than three is not understood`() =
        assertNull(stagingFrom(listOf("a", "b", "c", "d"), bothThere))
}
