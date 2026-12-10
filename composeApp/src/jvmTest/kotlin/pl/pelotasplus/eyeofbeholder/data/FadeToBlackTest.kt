package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.FadeToBlack
import pl.pelotasplus.eyeofbeholder.data.model.RGB
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The screen taken down to black, every colour falling by the same amount a
 * step, the whole of it over 84 sixtieths of a second or a hair more.
 */
class FadeToBlackTest {

    /** A colour given in a palette file's six bits, as the screen holds it once drawn. */
    private fun sixBit(red: Int, green: Int, blue: Int) = RGB(red * 255 / 63, green * 255 / 63, blue * 255 / 63)

    private fun screen(vararg colours: RGB) = listOf(colours.toList())

    /**
     * The brightest at 63: 84 × 256 / 63 is 341 a step, under the 512 that
     * makes two sixtieths, so each step falls by 2 and is given 682. That is
     * 32 steps to reach 0, and 85 whole sixtieths between them: 21 of three,
     * 50 ms each, and 11 of two, 33 ms each.
     */
    @Test
    fun `from the brightest white it takes 32 steps and 1413 ms`() {
        val steps = FadeToBlack(screen(sixBit(63, 63, 63), sixBit(10, 20, 30))).steps

        assertEquals(32, steps.size)
        assertEquals(1413L, steps.sumOf { it.thenWait })
        assertEquals(screen(sixBit(61, 61, 61), sixBit(8, 18, 28)), steps.first().rows)
        assertEquals(screen(sixBit(0, 0, 0), sixBit(0, 0, 0)), steps.last().rows)
        assertEquals(listOf(33L, 50L, 33L, 50L), steps.take(4).map { it.thenWait })
    }

    /** One step to go: all 84 sixtieths are spent after it. */
    @Test
    fun `a screen one step from black takes one step and 1400 ms`() {
        val steps = FadeToBlack(screen(sixBit(1, 0, 1))).steps

        assertEquals(listOf(1400L), steps.map { it.thenWait })
        assertEquals(screen(sixBit(0, 0, 0)), steps.single().rows)
    }

    @Test
    fun `a black screen has nothing to fade`() {
        assertTrue(FadeToBlack(screen(sixBit(0, 0, 0))).steps.isEmpty())
        assertTrue(FadeToBlack(emptyList()).steps.isEmpty())
    }

    @Test
    fun `what is transparent stays transparent`() {
        val steps = FadeToBlack(screen(RGB(0, 0, 0, transparent = true), sixBit(5, 5, 5))).steps

        assertEquals(5, steps.size)
        assertTrue(steps.all { it.rows.single().first().transparent })
    }
}
