package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.ThePlayField
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Location
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The square ahead of a party on the bottom row of the first game's fourth
 * floor, facing south, is the top row's: whatever stands there is in front
 * of them.
 */
@Category(NeedsGameData::class)
class SeenRoundTheEdgeTest {

    @Test
    fun `a monster on the top row stands in front of a party facing south off the bottom row`(): Unit = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened("LEVEL4.INF", Location(30, 31), Direction.SOUTH)
            field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
            val now = field.viewModel.state.value
            val world = now.game.copy(
                monsters = now.game.monsters.mapIndexed { index, monster ->
                    if (index == 0) monster.copy(location = Location(30, 0)) else monster
                },
            )

            val told = observe(
                world = world,
                level = 4,
                sublevel = requireNotNull(now.inf).subLevels[now.subLevel],
                names = null,
                types = null,
                messages = emptyList(),
                menu = null,
            )

            val ahead = told.inSight.single { it.ahead == 1 && it.across == 0 }
            assertTrue(ahead.monsters.isNotEmpty(), "nothing was seen in front: $ahead")
        } finally {
            field.leave()
        }
    }
}
