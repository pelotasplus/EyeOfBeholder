package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Where a game hangs its doors and how far they move, in screen rows.
 *
 * Every list has one entry per size: 0 the square ahead, 2 three squares back.
 * The numbers are data — nothing in the view works them out, so one nudged by
 * eye has nothing to catch it but the door goldens.
 */
data class DoorGeometry(
    /** Where the opening starts. */
    val lintel: List<Int>,
    /** Where it ends. */
    val threshold: List<Int>,
    /** The row below a shut door's foot. */
    val foot: List<Int>,
    /** How far a door moves for each step it opens: up, or for a parting door aside. */
    val liftedPerStep: List<Int>,
    val stuckLift: List<Int>,
    /** Where a shut door's upper half starts, for a door hung from the top. */
    val upperHalfFrom: List<Int>,
    val partsPerStep: List<Int>,
    /** Where a shut door's lower half starts, for a first-game door in two halves. */
    val lowerHalfFrom: List<Int> = emptyList(),
    /**
     * How the first game moves its doors on this level. Null in the second,
     * whose doors each say how they move.
     */
    val style: Eob1DoorStyle? = null,
) {
    /** How far a door has moved from shut: so far a step, and a jammed one a little more. */
    fun travel(size: Int, opened: Int, stuck: Boolean): Int =
        opened * liftedPerStep[size] + (if (stuck) stuckLift[size] else 0)

    /**
     * A door does not hang in one place: it slides up out of its frame as it
     * opens, and a jammed one rests a little higher again. Both distances are
     * in screen pixels, so both change with how far off the door is being drawn.
     */
    fun doorPanelTop(size: Int, panelHeight: Int, opened: Int, stuck: Boolean): Int =
        foot[size] - panelHeight - travel(size, opened, stuck)

    /**
     * The rows of the view a door panel may occupy: the opening it hangs in.
     *
     * A door slides up into the ceiling, so most of the way open there is
     * nothing of it left below the lintel and nothing is drawn at all. Only the
     * doorway shows the panel — above it is masonry the panel has gone behind.
     */
    fun doorwayRows(size: Int): IntRange = lintel[size]..threshold[size]

    fun splitAboveTop(size: Int, opened: Int): Int =
        upperHalfFrom[size] - (opened * partsPerStep[size])

    /**
     * The lower half sinks at half the rate the upper half rises, having only
     * the threshold to go into against the other's whole ceiling.
     */
    fun splitBelowTop(size: Int, panelHeight: Int, opened: Int): Int =
        threshold[size] - panelHeight + ((opened * partsPerStep[size]) shr 1)

    /** A door hung from the top of its opening, rising into the lintel. */
    fun hungTop(size: Int, opened: Int, stuck: Boolean): Int =
        upperHalfFrom[size] - travel(size, opened, stuck)

    /** The upper of two halves rises twice as far as the door has moved. */
    fun upperHalfTop(size: Int, opened: Int, stuck: Boolean): Int =
        upperHalfFrom[size] - 2 * travel(size, opened, stuck)

    /**
     * The lower of two halves sinks three eighths as far, rounded away from
     * shut: each eighth and quarter is taken of the distance going up, so a
     * remainder sinks the half a pixel further rather than leaving it short.
     */
    fun lowerHalfTop(size: Int, opened: Int, stuck: Boolean): Int {
        val up = -travel(size, opened, stuck)
        return lowerHalfFrom[size] - ((up shr 3) + (up shr 2))
    }

    /**
     * How far a door's switch has been carried from where its picture puts it,
     * at the door straight ahead. Only a parting door moves it, on the half
     * that slides right.
     */
    fun switchShift(opened: Int, stuck: Boolean): Int =
        if (style == Eob1DoorStyle.PARTING) travel(NEAREST, opened, stuck) else 0

    companion object {
        private const val NEAREST = 0

        val EOB2 = DoorGeometry(
            lintel = listOf(16, 24, 30),
            threshold = listOf(85, 70, 58),
            foot = listOf(86, 71, 59),
            liftedPerStep = listOf(18, 12, 8),
            stuckLift = listOf(5, 3, 1),
            upperHalfFrom = listOf(15, 24, 31),
            partsPerStep = listOf(12, 8, 5),
        )
    }
}
