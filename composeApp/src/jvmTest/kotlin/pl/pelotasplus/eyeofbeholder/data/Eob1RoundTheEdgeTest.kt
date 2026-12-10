package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import kotlin.test.Test
import kotlin.test.assertNull

/**
 * The first game's fourth floor has a passage out of its bottom row that
 * comes in at the top. A maze is one run of 1024 squares walked by index, so
 * a step south off row 31 lands on row 0 of the same column.
 */
@Category(NeedsGameData::class)
class Eob1RoundTheEdgeTest {

    @Test
    fun `a step south off the bottom row comes in on the top row`(): Unit = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened("LEVEL4.INF", Location(30, 31), Direction.SOUTH)
            field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
            val at = { field.viewModel.state.value.game.party.position }

            assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))
            field.until("the party on the top row") { at() == Location(30, 0) }
        } finally {
            field.leave()
        }
    }
}
