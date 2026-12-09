package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.MetFigure
import pl.pelotasplus.eyeofbeholder.data.model.SheetBox
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A figure is placed by the middle of its box and the line its feet stand on. */
class MetFigureTest {

    private val sheet = Cps(name = "OUTTAKE.CPS", width = 0, height = 0, pixels = emptyList())
    private val mage = MetFigure("OUTTAKE.CPS", SheetBox(192, 72, 48, 88), middle = 88, feet = 104)

    @Test
    fun `half its width falls each side of the middle`() {
        assertEquals(64, mage.left)
    }

    @Test
    fun `its whole height stands above its feet`() {
        assertEquals(16, mage.top)
    }

    @Test
    fun `it is cut from its box and stood over the view at its own size`() {
        val picture = mage.drawnFrom(sheet)

        assertEquals(192, picture.sourceLeft)
        assertEquals(72, picture.sourceTop)
        val goes = picture.goes
        assertTrue(goes is DialogueScene.PictureFrame.Standing)
        assertEquals(listOf(64, 16, 48, 88), listOf(goes.left, goes.top, goes.width, goes.height))
        assertTrue(goes.cutOut)
        assertTrue(goes.insteadOfTheFrame)
    }
}
