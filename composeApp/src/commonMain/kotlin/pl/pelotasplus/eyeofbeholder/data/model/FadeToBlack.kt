package pl.pelotasplus.eyeofbeholder.data.model

import kotlin.math.roundToInt

/**
 * The screen taken down to black, its colours counted in the six bits a
 * palette file gives them.
 *
 * Every colour falls by the same amount each step, so a dim one reaches black
 * before a bright one. Each finished pixel is darkened rather than any one
 * palette: the picture is drawn from several, and the whole screen fades
 * together.
 *
 * The whole fade is given 84 sixtieths of a second, cut into steps of at
 * least two sixtieths: the brighter the brightest colour, the more it falls
 * per step rather than the longer it takes.
 */
class FadeToBlack(private val from: List<List<RGB>>) {

    /** The screen to show, darkened only once asked for, and the milliseconds to show it for. */
    inner class Step(private val fallen: Int, val thenWait: Long) {
        val rows: List<List<RGB>> by lazy { from.map { row -> row.map { darkened(it, fallen) } } }
    }

    val steps: List<Step> = buildList {
        val brightest = from.maxOfOrNull { row ->
            row.filterNot { it.transparent }.maxOfOrNull { maxOf(sixBits(it.red), sixBits(it.green), sixBits(it.blue)) } ?: 0
        } ?: 0
        if (brightest == 0) return@buildList

        // Time is counted in 256ths of a sixtieth, so the leftover of one
        // step is carried into the next.
        val share = (SIXTIETHS shl 8) / brightest
        var perStep = share
        var fall = 1
        while (fall <= brightest && perStep < TWO_SIXTIETHS) {
            perStep += share
            fall++
        }

        var owed = 0
        var fallen = 0
        while (fallen < brightest) {
            fallen += fall
            owed += perStep
            add(Step(fallen, thenWait = (owed shr 8) * 1000L / 60))
            owed = owed and 0xFF
        }
    }

    private companion object {
        const val SIXTIETHS = 84
        const val TWO_SIXTIETHS = 2 shl 8

        fun sixBits(channel: Int) = (channel * 63 / 255.0).roundToInt()

        fun darkened(channel: Int, by: Int) = (sixBits(channel) - by).coerceAtLeast(0) * 255 / 63

        fun darkened(colour: RGB, by: Int) = RGB(
            red = darkened(colour.red, by),
            green = darkened(colour.green, by),
            blue = darkened(colour.blue, by),
            transparent = colour.transparent,
        )
    }
}
