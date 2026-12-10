package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel.DialogPrompt
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A meeting with more than one figure in it, played on the field rather than recorded. */
@Category(NeedsGameData::class)
class Eob1MeetingsOnTheFieldTest {

    @Test
    fun `the woken king stays beside Armun for every page of what is said`() = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened("LEVEL5.INF", Location(14, 10), Direction.EAST)
            assertNull(field.viewModel.setUp(QaSetup.GiveItem("Dwarven Healing Potion")))
            val held = field.viewModel.state.value.game.let { it.item(it.inHand) }
            assertEquals(HEALING_POTION, held?.type)

            field.viewModel.onEvent(Event.MoveForward)
            var dialog = field.nextDialog(after = null)
            while (dialog.scene.alsoStanding.isEmpty()) {
                val labels = dialog.scene.buttons.map { it.label }
                val choice = labels.indexOf("NO").takeIf { it >= 0 } ?: 0
                field.viewModel.onEvent(Event.DialogAnswered(DialogAnswer.forButton(choice)))
                dialog = field.nextDialog(after = dialog)
            }

            assertTrue(dialog.unread.isNotEmpty(), "the king's speech runs to a second page")
            val standing = dialog.scene.alsoStanding
            field.viewModel.onEvent(Event.DialogAnswered(DialogAnswer.forButton(0)))
            val turned = field.nextDialog(after = dialog)

            assertEquals(standing, turned.scene.alsoStanding)
            assertEquals(dialog.scene.portrait, turned.scene.portrait)
        } finally {
            field.leave()
        }
    }

    private suspend fun ThePlayField.nextDialog(after: DialogPrompt?): DialogPrompt {
        until("the next thing said") { viewModel.state.value.dialog.let { it != null && it != after } }
        return viewModel.state.value.dialog!!
    }

    private companion object {
        val HEALING_POTION = ItemTypeId(6)
    }
}
