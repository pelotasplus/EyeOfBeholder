package pl.pelotasplus.eyeofbeholder.data.model

/**
 * A door type definition loaded from the INF file's sublevel block.
 *
 * Each sublevel can have up to 2 door types (DoorTypeOne and DoorTypeTwo).
 * The door type determines the visual appearance (CPS graphic) and the
 * clickable button area. Door state (open/closed/stuck) is encoded in the
 * maze wall type value.
 *
 * ## Door rendering
 * A door is drawn in two parts:
 * 1. Door frame — the VCN wall type 2 tileset (archway shape)
 * 2. Door panel — a rectangle from the door's CPS graphic, positioned
 *    according to [DoorRenderData] for the current wall position
 * 3. Optional button — drawn on top if the wall type is "with button"
 *
 * ## Rectangles
 * Three rectangles define the door graphic at different distances:
 * - Index 0: close-up (wall position 21 — directly in front)
 * - Index 1: medium distance (wall positions 15-17)
 * - Index 2: far distance (wall positions 6-10)
 *
 * @property index Door index within the sublevel (0 or 1)
 * @property type Door visual type identifier
 * @property knob Knob/handle position indicator
 * @property rectangles Source rectangles in the CPS for 3 distance levels
 * @property cps The door graphic image (e.g. DOOR1.CPS)
 * @property buttons One button per size the game draws one at: two in the
 *   second game, three in the first (source rect + screen position)
 */
data class Door(
    val index: Int,
    val type: Int,
    val knob: Int,
    val rectangles: List<Rectangle>,
    val cps: Cps,
    val buttons: List<Button>,
) {
    data class Rectangle(
        val x: Int,
        val y: Int,
        val w: Int,
        val h: Int,
    )

    data class Button(
        val x: Int,
        val y: Int,
        val w: Int,
        val h: Int,
        val posX: Int,
        val posY: Int,
    )
}

/**
 * What a door is made of, which is what decides how it opens.
 *
 * The two that have a second layer take it from the sublevel's next door
 * definition rather than carrying one of their own, so a level spends two of
 * its two door slots on a single door.
 */
enum class DoorKind {
    /** One panel, sliding up out of sight. */
    PANEL,

    /**
     * A panel sliding up off something fixed behind it, which is how a door
     * opens onto a view rather than onto darkness.
     */
    OVER_A_VIEW,

    /** Two halves parting, into the lintel and into the threshold. */
    SPLIT;

    companion object {
        fun of(type: Int): DoorKind = entries.getOrElse(type) { PANEL }
    }
}

/**
 * Where a door panel's left edge goes: the middle of the doorway it fills,
 * less half the panel.
 *
 * The doorways of a row are all as wide as the one straight ahead and sit side
 * by side, so the ones off to either side run past the edge of the view and
 * only part of each is on screen. That is why the frame drawn for one of them
 * is narrower than the doorway really is, and why centring a panel on the
 * frame's own tiles puts it too far in.
 */
fun doorPanelLeft(size: Int, panelWidth: Int, relativeX: Int): Int =
    ViewPort.COLS / 2 + doorwayOffset(size, relativeX) - panelWidth / 2

/**
 * How far across the view a doorway sits from the one straight ahead.
 *
 * Everything hung on a door is written for the doorway straight ahead and has
 * to be carried by this: a button given its own position alone stays in the
 * middle of the screen while the door it belongs to is off at the side.
 */
fun doorwayOffset(size: Int, relativeX: Int): Int = relativeX * DOORWAY_WIDTH[size]

/**
 * How wide a doorway is, the same for every one in a row: the width of the
 * frame [viewSlots] draws for the doorway straight ahead, which is the one of a
 * row that fits on the screen whole.
 *
 * Not to be replaced by [blockScreenCoords], which is the near thing and the
 * wrong one. That says where the middle of a square lands, because it places
 * what stands in a square — a monster, an item on the floor. A door hangs on
 * the face of a square instead, and a face is nearer than a middle, so it
 * projects wider: 48 against 40 three rows back, 80 against 59 two rows back,
 * 128 against 98 one row ahead. Reaching for the square's middle puts the
 * doorways of a row too close together and their panels too far in.
 */
private val DOORWAY_WIDTH = listOf(128, 80, 48)

