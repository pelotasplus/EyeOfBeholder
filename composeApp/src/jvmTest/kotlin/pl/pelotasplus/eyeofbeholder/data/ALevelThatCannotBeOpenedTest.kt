package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A level whose file is not there — a game picked whose data was never
 * staged — is said on screen, rather than leaving a screen with nothing on it
 * and the reason only in a log.
 */
@Category(NeedsGameData::class)
class ALevelThatCannotBeOpenedTest {

    @Test
    fun `the reason is shown in place of the dungeon`() = runBlocking {
        val field = ThePlayField()

        field.viewModel.onEvent(
            ViewConeDebugViewModel.Event.Initialize(level = "LEVEL99.INF", startX = 1, startY = 1, startDirection = null),
        )

        field.until("the failure to be told") { field.viewModel.state.value.cannotOpen != null }
        assertTrue("LEVEL99.INF" in field.viewModel.state.value.cannotOpen!!)
        field.leave()
    }

    @Test
    fun `a level that opens afterwards takes the reason away`() = runBlocking {
        val field = ThePlayField()
        field.viewModel.onEvent(
            ViewConeDebugViewModel.Event.Initialize(level = "LEVEL99.INF", startX = 1, startY = 1, startDirection = null),
        )
        field.until("the failure to be told") { field.viewModel.state.value.cannotOpen != null }

        val start = GameTitle.EOB2
        field.viewModel.onEvent(
            ViewConeDebugViewModel.Event.JumpTo(start.startingLevel, start.startingAt.x, start.startingAt.y, start.startingFacing),
        )
        field.until("${start.startingLevel} to open") { field.viewModel.state.value.inf?.name == start.startingLevel }

        assertNull(field.viewModel.state.value.cannotOpen)
        field.leave()
    }
}
