package pl.pelotasplus.eyeofbeholder.data.model

import kotlin.jvm.JvmInline

/** Which of the first game's eight door pictures a level uses, a row of the tables below. */
@JvmInline
value class DoorShapeSet(val value: Int)

/**
 * The two doors a level of the first game names, either of which may be
 * absent. The first is the one walls 3–12 use, the second walls 13–22.
 */
data class Eob1DoorHeader(val first: DoorShapeSet?, val second: DoorShapeSet?)

/**
 * The first game's doors, cut from one shared sheet rather than named per
 * level: a level picks a row of [PANELS] and [SWITCHES] for each of its two
 * doors, one entry per size, nearest first.
 */
fun eob1Doors(header: Eob1DoorHeader, cps: Cps): List<Door> =
    listOf(header.first, header.second).mapIndexedNotNull { slot, set ->
        set?.let {
            Door(
                index = slot,
                type = DoorKind.PANEL.ordinal,
                knob = 0,
                rectangles = List(SIZES) { size -> panel(it, size) },
                cps = cps,
                buttons = List(SIZES) { size -> switch(it, size) },
            )
        }
    }

/** How the first game's doors move, which goes by level rather than by door. */
enum class Eob1DoorStyle {
    /** One panel standing on the floor, lifting. */
    PLAIN,

    /** Two mirrored halves sliding apart, the switch riding on the right one. */
    PARTING,

    /** One panel hung from the lintel, lifting into it. */
    FRAMED,

    /** An upper half rising and a lower half, the level's second door, sinking. */
    HALVES,

    /** As [PLAIN], standing lower in a taller opening. */
    LOW;

    companion object {
        fun ofLevel(level: Int): Eob1DoorStyle = when (level) {
            in 4..6 -> PARTING
            in 7..9 -> FRAMED
            in 10..11 -> HALVES
            12 -> LOW
            else -> PLAIN
        }
    }
}

/**
 * Where a first-game level hangs its doors. The opening is the level's own;
 * where the door rests in it and how far it moves go by [Eob1DoorStyle].
 */
fun eob1DoorGeometry(level: Int): DoorGeometry {
    val style = Eob1DoorStyle.ofLevel(level)
    val lintel = List(SIZES) { FRAME_ROWS[OPENING_FROM[level - 1] + it.distance] }
    val threshold = List(SIZES) { FRAME_ROWS[OPENING_TO[level - 1] + it.distance] - 1 }
    val (moves, jammed) = when (style) {
        Eob1DoorStyle.PARTING -> PARTED_PER_STEP to PARTED_JAMMED
        Eob1DoorStyle.HALVES -> HALVES_PER_STEP to HALVES_JAMMED
        else -> LIFTED_PER_STEP to LIFTED_JAMMED
    }
    return DoorGeometry(
        lintel = lintel,
        threshold = threshold,
        foot = nearestFirst(
            when (style) {
                Eob1DoorStyle.PARTING -> PARTING_FOOT
                Eob1DoorStyle.LOW -> LOW_FOOT
                else -> FOOT
            },
        ),
        liftedPerStep = nearestFirst(moves),
        stuckLift = nearestFirst(jammed),
        upperHalfFrom = nearestFirst(if (style == Eob1DoorStyle.HALVES) UPPER_HALF_FROM else HUNG_FROM),
        partsPerStep = emptyList(),
        lowerHalfFrom = nearestFirst(LOWER_HALF_FROM),
        style = style,
    )
}

/**
 * The columns a parting door at [block] of [visibleBlocks] may be drawn in:
 * its opening, which the halves slide out of sight behind.
 */
fun partingDoorColumns(block: Int): IntRange =
    PARTING_OPENINGS[block * 2].coerceAtLeast(0) until
        PARTING_OPENINGS[block * 2 + 1].coerceAtMost(ViewPort.COLS)

private const val SIZES = 3

/** The tables below run far first, the way they are kept; sizes run nearest first. */
private val Int.distance: Int get() = SIZES - 1 - this

private fun nearestFirst(farFirst: IntArray): List<Int> = List(SIZES) { farFirst[it.distance] }

private fun panel(set: DoorShapeSet, size: Int): Door.Rectangle {
    val at = (set.value * SIZES + size) * 4
    return Door.Rectangle(
        x = PANELS[at] shl 3,
        y = PANELS[at + 1],
        w = PANELS[at + 2] shl 3,
        h = PANELS[at + 3],
    )
}

private fun switch(set: DoorShapeSet, size: Int): Door.Button {
    val at = (set.value * SIZES + size) * 4
    val on = (set.value * SIZES + size) * 2
    return Door.Button(
        x = SWITCHES[at] shl 3,
        y = SWITCHES[at + 1],
        w = SWITCHES[at + 2] shl 3,
        h = SWITCHES[at + 3],
        posX = SWITCHES_AT[on],
        posY = SWITCHES_AT[on + 1],
    )
}

// The three tables below are data and cannot be worked out: each entry is
// x and width in eight-pixel columns, then y and height in rows, of a picture
// on DOOR.CPS. A digit changed by eye has nothing to catch it but the goldens.

private val PANELS = intArrayOf(
    0x00, 0x00, 0x0A, 0x48, 0x11, 0x98, 0x07, 0x2F,
    0x19, 0x48, 0x04, 0x1D, 0x0A, 0x00, 0x0A, 0x48,
    0x1D, 0x48, 0x07, 0x2F, 0x19, 0x68, 0x04, 0x1D,
    0x14, 0x00, 0x06, 0x48, 0x24, 0x48, 0x04, 0x2F,
    0x1E, 0x78, 0x03, 0x1D, 0x1A, 0x00, 0x0C, 0x48,
    0x00, 0x90, 0x07, 0x29, 0x21, 0x78, 0x04, 0x1B,
    0x00, 0xBC, 0x0A, 0x0C, 0x0A, 0xBC, 0x06, 0x08,
    0x0A, 0xC4, 0x04, 0x02, 0x07, 0x4A, 0x09, 0x37,
    0x00, 0x4A, 0x07, 0x25, 0x07, 0xA0, 0x05, 0x17,
    0x07, 0x82, 0x09, 0x1C, 0x00, 0x70, 0x07, 0x13,
    0x0C, 0xA0, 0x05, 0x0B, 0x10, 0x48, 0x09, 0x4B,
    0x18, 0x98, 0x07, 0x2E, 0x1F, 0x98, 0x04, 0x1D,
)

private val SWITCHES = intArrayOf(
    0x25, 0x78, 0x01, 0x07, 0x25, 0x88, 0x01, 0x03,
    0x25, 0x90, 0x01, 0x01, 0x25, 0x78, 0x01, 0x07,
    0x25, 0x88, 0x01, 0x03, 0x25, 0x90, 0x01, 0x01,
    0x26, 0x78, 0x01, 0x0B, 0x26, 0x88, 0x01, 0x06,
    0x26, 0x90, 0x01, 0x04, 0x27, 0x78, 0x01, 0x0E,
    0x27, 0x88, 0x01, 0x08, 0x25, 0x90, 0x01, 0x01,
    0x25, 0x78, 0x01, 0x07, 0x25, 0x88, 0x01, 0x03,
    0x25, 0x90, 0x01, 0x01, 0x25, 0x98, 0x01, 0x0B,
    0x25, 0xA8, 0x01, 0x06, 0x25, 0xB0, 0x01, 0x04,
    0x25, 0x98, 0x01, 0x0B, 0x25, 0xA8, 0x01, 0x05,
    0x25, 0xB0, 0x01, 0x04, 0x26, 0x98, 0x01, 0x0A,
    0x26, 0xA8, 0x01, 0x04, 0x25, 0x90, 0x01, 0x01,
)

// The door tables below are data too, each far, middle, near.

private val FOOT = intArrayOf(0x3A, 0x47, 0x56)
private val LOW_FOOT = intArrayOf(0x3A, 0x45, 0x5A)
private val PARTING_FOOT = intArrayOf(0x3B, 0x47, 0x58)
private val HUNG_FROM = intArrayOf(0x20, 0x20, 0x18)
private val UPPER_HALF_FROM = intArrayOf(0x1E, 0x18, 0x10)
private val LOWER_HALF_FROM = intArrayOf(0x30, 0x34, 0x3B)

private val LIFTED_PER_STEP = intArrayOf(0x08, 0x0C, 0x12)
private val LIFTED_JAMMED = intArrayOf(0x00, 0x02, 0x04)
private val PARTED_PER_STEP = intArrayOf(0x04, 0x06, 0x09)
private val PARTED_JAMMED = intArrayOf(0x00, 0x02, 0x04)
private val HALVES_PER_STEP = intArrayOf(0x07, 0x0B, 0x0E)
private val HALVES_JAMMED = intArrayOf(0x00, 0x02, 0x04)

/**
 * The rows a level's doorways open from and to: each level starts its
 * lintels at [OPENING_FROM] and its thresholds at [OPENING_TO], far first.
 */
private val FRAME_ROWS = intArrayOf(
    0x20, 0x18, 0x0F, 0x00, 0x00, 0x00, 0x00, 0x00,
    0x20, 0x20, 0x18, 0x00, 0x1E, 0x18, 0x10, 0x00,
    0x3A, 0x48, 0x60, 0x78, 0x3A, 0x46, 0x56, 0x00,
    0x78, 0x78, 0x78, 0x78, 0x1F, 0x18, 0x0F, 0x00,
)

/** One per level, first to twelfth. */
private val OPENING_FROM = intArrayOf(0x00, 0x00, 0x00, 0x04, 0x04, 0x04, 0x08, 0x08, 0x08, 0x0C, 0x0C, 0x1C)
private val OPENING_TO = intArrayOf(0x10, 0x10, 0x10, 0x18, 0x18, 0x18, 0x10, 0x10, 0x10, 0x14, 0x14, 0x18)

/** First and last pixel column plus one of each of the 18 squares' parting doorway. */
private val PARTING_OPENINGS = intArrayOf(
    0, 0, -24, 16, 32, 64, 72, 104,
    112, 144, 160, 200, 0, 0, 0, 0,
    -24, 48, 56, 120, 128, 200, 0, 0,
    -88, 32, 40, 136, 144, 264, 0, 0,
    0, 0, 0, 0,
)

/** Where each switch goes on screen, x then y, for the doorway straight ahead. */
private val SWITCHES_AT = intArrayOf(
    0x82, 0x24, 0x74, 0x27, 0x00, 0x00, 0x82, 0x24,
    0x74, 0x27, 0x00, 0x00, 0x5B, 0x36, 0x5A, 0x33,
    0x5A, 0x2D, 0x88, 0x26, 0x74, 0x29, 0x00, 0x00,
    0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x7E, 0x24,
    0x73, 0x26, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
    0x00, 0x00, 0x80, 0x2B, 0x74, 0x2B, 0x00, 0x00,
)
