package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Debugging
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.LevelEntryPoint
import pl.pelotasplus.eyeofbeholder.data.model.Location
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** The Debug menu outlives every game, so what it was doing for one is dropped on leaving it. */
class LeavingForTheMainMenuTest {

    @Test
    fun `a level picked in one game is not gone to in the next`() {
        val debugging = Debugging()
        debugging.jumpTo("LEVEL3.INF", LevelEntryPoint(3, 0, Location(5, 5), Direction.NORTH, 2))

        debugging.leaveTheGame()

        assertNull(debugging.jumpWanted.value)
    }

    @Test
    fun `the overlays close`() {
        val debugging = Debugging()
        debugging.pickALevel(true)
        debugging.leaveTheGame()
        assertFalse(debugging.pickingALevel.value)

        debugging.browseCps(true)
        debugging.leaveTheGame()
        assertFalse(debugging.browsingCps.value)
    }
}
