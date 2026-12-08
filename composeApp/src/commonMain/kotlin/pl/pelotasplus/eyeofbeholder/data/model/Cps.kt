package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Parsed .CPS file — a LCW-compressed 320×200 image used for various game graphics.
 *
 * CPS files are the primary image format in Eye of the Beholder. They store:
 * - Door graphics (DOOR1.CPS, DOOR2.CPS)
 * - Decoration overlays (wall paintings, levers, alcoves, etc.)
 * - Item icon sprite sheets (ITEMS1.CPS — all small/large item icons)
 * - UI elements, portraits, cutscene images, etc.
 *
 * Pixels are palette indices (0-255) that reference the current sublevel's .PAL file.
 * Index 0 is always transparent.
 *
 * ## Item icon sprite sheet (ITEMS1.CPS)
 * Contains all item icons packed in a grid. Icons come in two sizes:
 * - Large items: 64×24 pixels (weapons, shields, armor)
 * - Small items: 32×24 pixels (potions, keys, gems, scrolls)
 *
 * [ItemShapes.locate] maps an item's icon index to a "shape slot" that
 * determines the icon's position and size within the sprite sheet.
 *
 * @property name Original filename
 * @property width Image width (always 320)
 * @property height Image height (always 200)
 * @property pixels Flat array of palette indices, row-major (width × height entries)
 * @property palette The file's own palette when it embeds one; such an image
 *   must be drawn with it rather than with a sublevel .PAL
 */
data class Cps(
    val name: String,
    val width: Int,
    val height: Int,
    val pixels: List<PaletteIndex>,
    val palette: Palette? = null,
) {
    fun getItemIcon(icon: ItemIconId, shapes: ItemShapes, smaller: Int = 0): ItemIcon? {
        return when (val shape = shapes.locate(icon, smaller)) {
            is ShapeLocation.SmallItem -> ItemIcon(
                w = shape.w,
                h = shape.h,
                pixels = extractRect(shape.x, shape.y, shape.w, shape.h),
            )

            is ShapeLocation.LargeItem -> ItemIcon(
                w = shape.w,
                h = shape.h,
                pixels = extractRect(shape.x, shape.y, shape.w, shape.h),
            )

            is ShapeLocation.NoShape -> null
        }
    }

    /** A rectangle of the sheet on its own, ready to be drawn. */
    fun cut(x: Int, y: Int, w: Int, h: Int): ItemIcon =
        ItemIcon(w = w, h = h, pixels = extractRect(x, y, w, h))

    private fun extractRect(x: Int, y: Int, w: Int, h: Int): List<PaletteIndex> {
        return buildList(w * h) {
            for (row in y until y + h) {
                for (col in x until x + w) {
                    if (row in 0 until height && col in 0 until width) {
                        add(pixels[row * width + col])
                    } else {
                        add(PaletteIndex.TRANSPARENT)
                    }
                }
            }
        }
    }

    override fun toString(): String {
        return "Cps(name='$name', width=$width, height=$height, pixels=${pixels.size})"
    }

    data class ItemIcon(
        val w: Int,
        val h: Int,
        val pixels: List<PaletteIndex>,
    )

    sealed class ShapeLocation {
        data class SmallItem(val shapeIndex: Int, val x: Int, val y: Int, val w: Int, val h: Int) :
            ShapeLocation()

        data class LargeItem(val shapeIndex: Int, val x: Int, val y: Int, val w: Int, val h: Int) :
            ShapeLocation()

        data object NoShape : ShapeLocation()
    }

    /**
     * Where a shape sits on the sheet of thrown things.
     *
     * The grid is the small icons' — eight down a column, 32 across by 24
     * down — and a cell is cut whole rather than tight, because the thing
     * inside it is drawn centred on the cell's width.
     */
    data class ThrownShape(val x: Int, val y: Int, val w: Int, val h: Int)

    companion object {
        /** A speaker's portrait: four to a file, one per corner. */
        const val PORTRAIT_WIDTH = 160
        const val PORTRAIT_HEIGHT = 96

        /**
         * What a thing looks like in the air, where it looks like anything at
         * all.
         *
         * Most things have none. An arrow, a dart and a dagger have one, and
         * everything else in the game is drawn crossing a corridor exactly as
         * it is drawn lying on the floor of one. A thing that has one has two,
         * side by side: the shape named here is it going away, and the next
         * along is it coming back.
         *
         * This answers for a thing flying straight down the view or straight
         * up it. Nothing is drawn for one crossing from side to side — there
         * is no shape for that — and the floor icon serves there.
         */
        fun inFlightShapeOf(icon: ItemIconId, comingBack: Boolean, shapes: ItemShapes): ThrownShape? {
            require(icon.value in shapes.shapeMap.indices) {
                "icon ${icon.value} out of range (0..${shapes.shapeMap.size - 1})"
            }

            val goingAway = shapes.inFlight.getOrElse(shapes.shapeMap[icon.value]) { NOTHING_IN_THE_AIR }
            if (goingAway == NOTHING_IN_THE_AIR) return null

            val shape = goingAway + if (comingBack) 1 else 0
            if (shape !in 0 until shapes.thrownShapes) return null

            return ThrownShape(
                x = (shape / shapes.perColumn) * ItemShapes.SMALL_WIDTH,
                y = (shape % shapes.perColumn) * shapes.rowHeight,
                w = ItemShapes.SMALL_WIDTH,
                h = ItemShapes.FULL_HEIGHT,
            )
        }

        private const val NOTHING_IN_THE_AIR = -1
    }
}
