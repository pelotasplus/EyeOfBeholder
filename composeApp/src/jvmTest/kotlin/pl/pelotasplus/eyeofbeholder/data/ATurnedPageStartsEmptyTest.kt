package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.Font
import pl.pelotasplus.eyeofbeholder.data.model.PlayFieldLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * In the first game a page turned is a box cleared: what follows is written
 * from the top of an empty box, so the last page holds only what is left and
 * the answers fit under it.
 */
class ATurnedPageStartsEmptyTest {

    private val font = Font(width = 6, height = 8, glyphs = emptyList())
    private val strip = DialogueScene.ReadOff.TheStripBelow
    private val fits = strip.linesThatFit(font)

    private fun aLine(n: Int) = "line$n"
    private fun lines(range: IntRange) = range.map(::aLine)
    private fun linesOf(howMany: Int) = lines(1..howMany).joinToString("\n")

    private fun boxfuls(text: String, alreadyRead: Int = 0) =
        DialogueScene.boxfulsLeft(text, font, strip, alreadyRead, aTurnedPageStartsEmpty = true)
            .map { font.wrap(it, strip.textWidth) }

    @Test
    fun `what fits is one page`() {
        assertEquals(listOf(lines(1..fits)), boxfuls(linesOf(fits)))
    }

    @Test
    fun `the last page holds only what is left`() {
        assertEquals(listOf(lines(1..fits), lines(fits + 1..fits + 2)), boxfuls(linesOf(fits + 2)))
    }

    @Test
    fun `every page after the first starts at the top`() {
        assertEquals(
            listOf(lines(1..fits), lines(fits + 1..2 * fits), lines(2 * fits + 1..2 * fits + 3)),
            boxfuls(linesOf(2 * fits + 3)),
        )
    }

    /**
     * Lines already read stay where they are, and count towards the page: the
     * box stops once it is full, not once a boxful of new lines has come, so
     * nothing scrolls and the rest goes on a page of its own.
     */
    @Test
    fun `written on after something read, the box stops when it is full`() {
        val read = 3

        assertEquals(
            listOf(lines(1..fits), lines(fits + 1..read + fits - 2)),
            boxfuls(linesOf(read + fits - 2), alreadyRead = read),
        )
    }

    @Test
    fun `only the first game clears the box`() {
        assertTrue(PlayFieldLayout.EOB1.aTurnedPageStartsEmpty)
        assertFalse(PlayFieldLayout.EOB2.aTurnedPageStartsEmpty)
    }
}
