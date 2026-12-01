package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The column of lightning a script brings down the middle of the view.
 *
 * One piece of the interface sheet, stacked from the top of the view down,
 * each piece the mirror of the one above it. A frame starts from either way
 * round, which is all that makes it flicker. The numbers are the game's data,
 * not anything worked out from the picture.
 */
data class ALightningColumn(val firstMirrored: Boolean) {

    /** Whether the piece [index] pieces down is drawn the other way round. */
    fun mirrored(index: Int): Boolean = firstMirrored != (index % 2 == 1)

    companion object {
        /** How many frames it is struck for, each held [A_FRAME]. */
        const val FRAMES = 4
        val A_FRAME = Ticks(1)

        const val SHEET_LEFT = 144
        const val SHEET_TOP = 88
        const val WIDTH = 32
        const val HEIGHT = 64

        /** Where the column stands across the view. */
        const val LEFT = 72
    }
}
