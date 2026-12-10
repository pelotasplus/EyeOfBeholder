package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The numbers the two games draw the screen round the view with differently.
 * The boxes, the arrows and the inventory slots sit in the same places in
 * both, so they are not here. Everything here is data.
 *
 * The interface's colours are palette indices into the level's palette:
 * [edgeShaded], [edgeLit] and [fill] for a box and a button, the [tab] ones
 * for a tab not picked, [barEmpty] for what a bar has not filled, and
 * [statsBlank] for the parts of a champion's stats page that are cleared.
 */
data class PlayFieldLayout(
    /** Where the three parts of the compass go: the needle and the two sides. */
    val compass: List<Pair<Int, Int>>,
    val edgeShaded: PaletteIndex,
    val edgeLit: PaletteIndex,
    val fill: PaletteIndex,
    val tabEdgeShaded: PaletteIndex,
    val tabEdgeLit: PaletteIndex,
    val tabFill: PaletteIndex,
    val barEmpty: PaletteIndex,
    val statsBlank: PaletteIndex,
    val waitButton: WaitButton,
    val nameReddens: NameReddens,
    val unseenFace: UnseenFace,
    val book: SpellBookLayout,
    val metFaces: MetFaces,
    /** The sheet holding the box a speaker is drawn in, or null where a speaker stands unframed. */
    val dialogueFrame: String?,
    /** Whether turning a page clears the box, rather than scrolling it on. */
    val aTurnedPageStartsEmpty: Boolean,
) {
    companion object {
        val EOB1 = PlayFieldLayout(
            compass = listOf(112 to 127, 77 to 154, 149 to 154),
            edgeShaded = PaletteIndex(135),
            edgeLit = PaletteIndex(130),
            fill = PaletteIndex(132),
            tabEdgeShaded = PaletteIndex(184),
            tabEdgeLit = PaletteIndex(177),
            tabFill = PaletteIndex(180),
            barEmpty = PaletteIndex(133),
            statsBlank = PaletteIndex(180),
            waitButton = WaitButton(belowLeft = 285, overTheViewLeft = 139, width = 31),
            nameReddens = NameReddens.POISONED_OR_PARALYSED,
            unseenFace = UnseenFace.BLACKED_OUT,
            book = SpellBookLayout.EOB1,
            metFaces = MetFaces(sheet = "OUTTAKE.CPS", top = 160),
            dialogueFrame = null,
            aTurnedPageStartsEmpty = true,
        )

        val EOB2 = PlayFieldLayout(
            compass = listOf(114 to 131, 79 to 158, 151 to 158),
            edgeShaded = PaletteIndex(186),
            edgeLit = PaletteIndex(181),
            fill = PaletteIndex(183),
            tabEdgeShaded = PaletteIndex(182),
            tabEdgeLit = PaletteIndex(177),
            tabFill = PaletteIndex(180),
            barEmpty = PaletteIndex(184),
            statsBlank = PaletteIndex(183),
            waitButton = WaitButton(belowLeft = 221, overTheViewLeft = 76, width = DialogueScene.Button.WIDTH),
            nameReddens = NameReddens.IN_ANY_TROUBLE,
            unseenFace = UnseenFace.FADED,
            book = SpellBookLayout.EOB2,
            metFaces = MetFaces(sheet = "OUTPORTS.CPS", top = 0),
            dialogueFrame = "BORDER.CPS",
            aTurnedPageStartsEmpty = false,
        )
    }
}

/**
 * Where the faces of people met in the dungeon are kept: one row of them,
 * [top] pixels down [sheet], the first face at the left.
 */
data class MetFaces(val sheet: String, val top: Int)

/**
 * The button that reads a page of words on: where it sits in the strip below
 * the view and on a page held over it, and how wide it is.
 */
data class WaitButton(val belowLeft: Int, val overTheViewLeft: Int, val width: Int)

/** Which troubles write a champion's name in red. */
enum class NameReddens {
    POISONED_OR_PARALYSED,
    IN_ANY_TROUBLE;

    fun of(champion: Champion): Boolean = when (this) {
        POISONED_OR_PARALYSED -> champion.poisoned || champion.paralysed
        IN_ANY_TROUBLE -> champion.inTrouble
    }
}

/** How the face of a champion nobody can see is drawn. */
enum class UnseenFace {
    /** Every colour dragged most of the way to black, the features still there. */
    FADED,

    /** Not at all: the square it goes in filled black. */
    BLACKED_OUT,
}
