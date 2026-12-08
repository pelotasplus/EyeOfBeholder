package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.Font
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the screen round the view does differently in the first game, past how it looks. */
class Eob1PlayFieldLayoutTest {

    /** The first game's button is a small one in the corner, 31 wide at 285. */
    @Test
    fun `the button that reads words on is the first game's own`() {
        val scene = DialogueScene.layout(
            frame = null,
            portrait = null,
            text = "",
            buttonLabels = listOf("MORE"),
            font = Font(width = 6, height = 6, glyphs = emptyList()),
            waitsToBeRead = true,
            waitButton = GameTitle.EOB1.playField.waitButton,
        )
        val button = scene.buttons.single()

        assertEquals(285 to 31, button.left to button.width)
        assertTrue(button.contains(315, 190))
        assertFalse(button.contains(284, 190))
    }

    /** Turned to stone is trouble the second game reddens a name for, and the first does not. */
    @Test
    fun `a name goes red for different troubles`() {
        val stone = Champion.NOBODY.turnedToStone()
        val poisoned = Champion.NOBODY.poisoned(true)

        assertFalse(GameTitle.EOB1.playField.nameReddens.of(stone))
        assertTrue(GameTitle.EOB2.playField.nameReddens.of(stone))
        assertTrue(GameTitle.EOB1.playField.nameReddens.of(poisoned))
    }
}
