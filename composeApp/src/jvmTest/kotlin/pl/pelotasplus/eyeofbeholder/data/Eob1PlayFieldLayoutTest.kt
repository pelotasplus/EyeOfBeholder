package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.PaletteIndex
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.faceOf
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.Font
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import kotlinx.coroutines.runBlocking
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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

    @Test
    fun `a face met in the dungeon is cut from each game's own row`() {
        val rows = Cps("ROWS", 320, 200, List(320 * 200) { PaletteIndex(it / 320) })
        val columns = Cps("COLUMNS", 320, 200, List(320 * 200) { PaletteIndex(it % 320) })
        val made = Cps("MADE", 320, 200, List(320 * 200) { PaletteIndex(0) })

        fun seventh(met: Cps, game: GameTitle) =
            assertNotNull(faceOf(PortraitId(-7), made, met, game.playField.metFaces))

        val byRow = seventh(rows, GameTitle.EOB1)
        val byColumn = seventh(columns, GameTitle.EOB1)
        assertEquals(32 to 32, byRow.w to byRow.h)
        assertEquals(160 to 191, byRow.pixels.first().value to byRow.pixels.last().value)
        assertEquals(192 to 223, byColumn.pixels.first().value to byColumn.pixels.last().value)
        assertEquals(0 to 31, seventh(rows, GameTitle.EOB2).let { it.pixels.first().value to it.pixels.last().value })
        assertEquals("OUTTAKE.CPS", GameTitle.EOB1.playField.metFaces.sheet)
        assertEquals("OUTPORTS.CPS", GameTitle.EOB2.playField.metFaces.sheet)
    }

    @Test
    fun `each game's play field asks only for its own sheets`() = runBlocking {
        for (game in GameTitle.entries) {
            val cps = CpsRepositoryImpl(ResourceRepositoryImpl(game))
            val sheets = listOfNotNull(game.playField.metFaces.sheet, game.playField.dialogueFrame)
            for (sheet in sheets) {
                cps.loadCps(sheet).onFailure { throw AssertionError("$game asks for $sheet", it) }
            }
        }
    }

    /** The first game ships no box to frame a speaker in; the second does. */
    @Test
    fun `only the second game frames a speaker`() {
        assertEquals(null, GameTitle.EOB1.playField.dialogueFrame)
        assertEquals("BORDER.CPS", GameTitle.EOB2.playField.dialogueFrame)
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
