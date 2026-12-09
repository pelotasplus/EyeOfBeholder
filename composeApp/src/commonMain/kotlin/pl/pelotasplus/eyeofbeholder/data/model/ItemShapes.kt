package pl.pelotasplus.eyeofbeholder.data.model

/**
 * How a game packs its item pictures onto its sheets.
 *
 * Shapes run down a column of [perColumn] and then on to the next, each
 * [rowHeight] below the last: a large shape is 64 by 24, a small or thrown one
 * 32 by 24. The tables are data — nothing about a thing says which picture is
 * its, and a number nudged here shows as the wrong object rather than as
 * anything that fails.
 */
data class ItemShapes(
    /** Icon to shape: below [largeShapes] a large one, from [firstSmallShape] a small one. */
    val shapeMap: List<Int>,
    val largeShapes: Int,
    val smallShapes: Int,
    val thrownShapes: Int,
    val firstSmallShape: Int,
    val perColumn: Int,
    val rowHeight: Int,
    /**
     * Whether each shape has smaller copies drawn under it on the sheet, which
     * a thing further off is drawn from instead of being shrunk, unfaded and
     * from an even column. The copies are 16 rows apart from 24 rows down; a
     * large one is 48, 32 and 16 wide, a small one 24, 16 and 8, the last of
     * each 8 rows high.
     */
    val preScaled: Boolean,
    /** Where on the sheet of thrown things the two splashes a blow is reported on sit. */
    val redSplatY: Int,
    val greenSplatY: Int,
    /**
     * Item shape to its shape in the air, the first of two where
     * [comesBackAsTheNextShape], or -1 for the many that have none; see
     * [Cps.Companion.inFlightShapeOf].
     */
    val inFlight: List<Int>,
    /**
     * Whether a thing coming back at the party is drawn from the shape after
     * its own. Where it is not, one picture serves both ways and the shape
     * after it belongs to something else.
     */
    val comesBackAsTheNextShape: Boolean = true,
    /**
     * Which thrown shape each conjured bolt is, on a sheet that keeps them
     * among the thrown things; empty where they sit apart, at the rectangles
     * [ConjuredBolt] names.
     */
    val bolts: Map<ConjuredBolt, Int> = emptyMap(),
) {
    /**
     * Where an icon's shape lives, and so how big the thing is: the small
     * shapes and the large ones are packed into different sheets, and which
     * of the two an icon uses is what says whether a thing is small enough to
     * go somewhere a large one cannot.
     */
    fun locate(icon: ItemIconId): Cps.ShapeLocation {
        require(icon.value in shapeMap.indices) {
            "icon ${icon.value} out of range (0..${shapeMap.size - 1})"
        }

        val shape = shapeMap[icon.value]

        return when {
            shape < largeShapes -> Cps.ShapeLocation.LargeItem(
                shapeIndex = shape,
                x = (shape / perColumn) * LARGE_WIDTH,
                y = (shape % perColumn) * rowHeight,
                w = LARGE_WIDTH,
                h = FULL_HEIGHT,
            )

            shape < firstSmallShape || shape - firstSmallShape >= smallShapes -> Cps.ShapeLocation.NoShape

            else -> {
                val i = shape - firstSmallShape
                Cps.ShapeLocation.SmallItem(
                    shapeIndex = i,
                    x = (i / perColumn) * SMALL_WIDTH,
                    y = (i % perColumn) * rowHeight,
                    w = SMALL_WIDTH,
                    h = FULL_HEIGHT,
                )
            }
        }
    }

    /** How faded a thing [steps] further off is drawn. */
    fun fadeFor(steps: ScaleSteps): ScaleSteps = if (preScaled) ScaleSteps(0) else steps

    /** The column a thing's left edge is drawn from. */
    fun column(x: Int): Int = if (preScaled) x and EVEN else x

    /**
     * Where the copy [smaller] steps down from an icon's shape sits, on a
     * sheet that keeps them ([preScaled]); the shape itself at none.
     */
    fun locate(icon: ItemIconId, smaller: Int): Cps.ShapeLocation {
        val full = locate(icon)
        if (smaller == 0) return full
        val copy = smaller - 1
        val y = copyBelow(copy)
        val h = copyHeight(copy)
        return when (full) {
            is Cps.ShapeLocation.LargeItem -> full.copy(y = full.y + y, w = LARGE_WIDTH - 16 - copy * 16, h = h)
            is Cps.ShapeLocation.SmallItem -> full.copy(y = full.y + y, w = SMALL_WIDTH - 8 - copy * 8, h = h)
            Cps.ShapeLocation.NoShape -> full
        }
    }

    /**
     * Where a conjured bolt is cut from the sheet of thrown things, [smaller]
     * steps down from up close. Where the sheet keeps no smaller copies the
     * shape is the same at every distance, and shrinking it is the drawing's
     * business.
     */
    fun locate(bolt: ConjuredBolt, smaller: Int): Cps.ThrownShape {
        val shape = bolts[bolt] ?: return Cps.ThrownShape(bolt.x, bolt.y, bolt.width, bolt.height)
        return thrownShape(shape, smaller)
    }

    /** How many steps smaller a bolt cut by [locate] is than it will be drawn. */
    fun stillToShrink(bolt: ConjuredBolt, steps: ScaleSteps): ScaleSteps =
        if (bolt in bolts) ScaleSteps(0) else steps

    /**
     * Where thrown shape [shape] is on its sheet, [smaller] steps down where
     * the sheet keeps smaller copies; the shape itself where it does not.
     */
    fun thrownShape(shape: Int, smaller: Int = 0): Cps.ThrownShape {
        val x = (shape / perColumn) * SMALL_WIDTH
        val y = (shape % perColumn) * rowHeight
        if (smaller == 0 || !preScaled) return Cps.ThrownShape(x, y, SMALL_WIDTH, FULL_HEIGHT)
        val copy = (smaller - 1).coerceAtMost(SMALLEST_COPY)
        return Cps.ThrownShape(x, y + copyBelow(copy), SMALL_WIDTH - 8 - copy * 8, copyHeight(copy))
    }

    private fun copyBelow(copy: Int) = FULL_HEIGHT + copy * COPY_SPACING

    private fun copyHeight(copy: Int) = if (copy < 2) COPY_HEIGHT else COPY_HEIGHT / 2

    companion object {
        private const val EVEN = -2
        private const val COPY_SPACING = 16
        private const val COPY_HEIGHT = 16
        private const val SMALLEST_COPY = 2

        const val LARGE_WIDTH = 64
        const val SMALL_WIDTH = 32
        const val FULL_HEIGHT = 24

        private const val NONE = -1

        val EOB1 = ItemShapes(
            shapeMap = listOf(
                0x00, 0x00, 0x00, 0x04, 0x01, 0x02, 0x03, 0x04,
                0x05, 0x06, 0x07, 0x07, 0x12, 0x06, 0x0F, 0x12,
                0x14, 0x17, 0x13, 0x11, 0x15, 0x0D, 0x09, 0x09,
                0x16, 0x1F, 0x0C, 0x23, 0x0C, 0x0C, 0x0C, 0x0B,
                0x0A, 0x1C, 0x1C, 0x1A, 0x1B, 0x21, 0x1D, 0x1D,
                0x22, 0x22, 0x22, 0x00, 0x08, 0x00, 0x25, 0x18,
                0x16, 0x17, 0x16, 0x17, 0x16, 0x17, 0x19, 0x23,
                0x10, 0x1E, 0x24, 0x18, 0x1C, 0x20, 0x12, 0x21,
                0x1E, 0x23, 0x1C, 0x00, 0x20, 0x11, 0x11, 0x0D,
                0x1F, 0x09, 0x09, 0x15, 0x15, 0x0F, 0x05, 0x0C,
                0x1E, 0x1E, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0x1B,
                0x1B, 0x00,
            ),
            largeShapes = 14,
            smallShapes = 23,
            thrownShapes = 12,
            firstSmallShape = 15,
            perColumn = 3,
            rowHeight = 64,
            preScaled = true,
            redSplatY = 144,
            greenSplatY = 168,
            // A spear, a dart, a dagger and an arrow. The two entries past the
            // last item shape name the second dart and the upright dagger on
            // the sheet, and nothing reaches them.
            inFlight = listOf(
                NONE, NONE, NONE, 0x00, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, 0x01,
                NONE, NONE, 0x03, NONE, 0x05, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                0x04, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, 0x02, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
            ),
            comesBackAsTheNextShape = false,
            bolts = mapOf(
                ConjuredBolt.LIKE_AN_ARROW to 5,
                ConjuredBolt.LIKE_FIRE to 6,
                ConjuredBolt.LIKE_LIGHTNING to 7,
                ConjuredBolt.LIKE_ICE to 8,
                ConjuredBolt.LIKE_A_MISSILE to 9,
                ConjuredBolt.LIKE_MOTES to 10,
            ),
        )

        val EOB2 = ItemShapes(
            shapeMap = listOf(
                0x00, 0x00, 0x00, 0x05, 0x01, 0x02, 0x03, 0x04,
                0x03, 0x05, 0x06, 0x06, 0x12, 0x05, 0x0F, 0x12,
                0x14, 0x08, 0x13, 0x11, 0x15, 0x18, 0x07, 0x07,
                0x07, 0x1F, 0x09, 0x23, 0x09, 0x09, 0x09, 0x09,
                0x08, 0x1C, 0x1C, 0x1A, 0x1B, 0x21, 0x1D, 0x1D,
                0x22, 0x22, 0x22, 0x00, 0x16, 0x00, 0x00, 0x17,
                0x17, 0x17, 0x17, 0x17, 0x22, 0x21, 0x19, 0x23,
                0x10, 0x1E, 0x17, 0x25, 0x17, 0x26, 0x12, 0x21,
                0x17, 0x23, 0x1C, 0x00, 0x20, 0x25, 0x12, 0x18,
                0x1F, 0x07, 0x07, 0x15, 0x15, 0x0F, 0x03, 0x09,
                0x1E, 0x1E, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1B,
                0x1B, 0x17, 0x17, 0x16, 0x16, 0x21, 0x08, 0x25,
                0x25, 0x25, 0x25, 0x28, 0x03, 0x04, 0x21, 0x00,
                0x17, 0x00, 0x20, 0x24, 0x27, 0x27, 0x1C, 0x27,
                0x00,
            ),
            largeShapes = 11,
            smallShapes = 26,
            thrownShapes = 9,
            firstSmallShape = 15,
            perColumn = 8,
            rowHeight = 24,
            preScaled = false,
            redSplatY = 72,
            greenSplatY = 96,
            // Three kinds of thing reach an entry — darts, daggers and arrows.
            // A rock, a skull and a spear are thrown too and have none, so they
            // cross a corridor looking as they do on a floor.
            //
            // The spear is the odd one: the last four slots point at a pair
            // drawn for it, and no icon reaches those slots, the icon table's
            // values stopping one short of them. The picture is there and
            // nothing can ask for it.
            inFlight = listOf(
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, 0x02,
                NONE, NONE, 0x04, NONE, 0x06, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE,
                NONE, 0x00, 0x00, 0x00, 0x00,
            ),
        )
    }
}
