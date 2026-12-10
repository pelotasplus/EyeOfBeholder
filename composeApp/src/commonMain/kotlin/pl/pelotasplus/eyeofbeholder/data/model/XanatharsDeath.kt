package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Xanathar dying in the view, which is how the first game is won.
 *
 * Ten frames of him are drawn where he stood. The six from XDEATH1 are laid
 * down whole, each covering the one before. The four from XDEATH2 are
 * see-through and gather: each lies over everything drawn so far, so the
 * last dying frame and every crumbling one stay visible beneath. Then a pane of
 * glass from XDEATH3, see-through too, drops from above the view onto what
 * that left, and the scene rests with the pane in place. [showingAt] says
 * what is visible at any step, so drawing one needs nothing remembered.
 *
 * The numbers here are transcribed rather than worked out, so they are not to
 * be re-derived or nudged by eye; `XanatharsDeathTest` names every one.
 * XDEATH2 holds four pictures in a square, and only the top-left and the
 * bottom-right are shown, each for two frames. That is how the death is
 * played, so reading the other two would change it.
 */
object XanatharsDeath {

    enum class Sheet(val file: String) {
        DYING("XDEATH1.CPS"),
        CRUMBLING("XDEATH2.CPS"),
        GLASS("XDEATH3.CPS"),
    }

    /** Where a picture goes, in the screen's own 320x200. */
    data class At(val x: Int, val y: Int)

    sealed interface Step {
        val sounds: List<TrackIndex>
        val holds: Ticks

        /** [seeThrough] lets colour nought show what is beneath. */
        data class Frame(
            val sheet: Sheet,
            val cut: SheetBox,
            val at: At,
            val seeThrough: Boolean,
            override val sounds: List<TrackIndex>,
            override val holds: Ticks,
        ) : Step

        /** [at] starts above the view, so only the rows from [NOTHING_ABOVE] down are drawn. */
        data class PaneDrops(
            val at: At,
            override val sounds: List<TrackIndex>,
            override val holds: Ticks,
        ) : Step

        /** The pane stays where the last drop left it. */
        data class Rest(override val sounds: List<TrackIndex>, override val holds: Ticks) : Step
    }

    /** What is visible at a step, bottom first; [pane] is absent until it starts to fall. */
    data class Showing(val frames: List<Step.Frame>, val pane: At?)

    data class Drawing(val showing: Showing, val dying: Cps, val crumbling: Cps, val glass: Cps) {
        fun sheet(which: Sheet) = when (which) {
            Sheet.DYING -> dying
            Sheet.CRUMBLING -> crumbling
            Sheet.GLASS -> glass
        }
    }

    private val WHERE_HE_STOOD = At(32, 10)

    /** The pane, cut from [Sheet.GLASS], colour nought see-through. */
    val PANE = SheetBox(176, 0, 128, 95)
    private const val PANE_LEFT = 24

    const val NOTHING_ABOVE = 8

    private val A_FRAME = Ticks(4)
    private val A_DROP = Ticks(2)

    private val CRUMBLING_CUTS = listOf(
        SheetBox(0, 0, 112, 88), SheetBox(0, 0, 112, 88),
        SheetBox(112, 88, 112, 88), SheetBox(112, 88, 112, 88),
    )

    private fun heardAt(frame: Int): List<TrackIndex> {
        val first = when (frame) {
            2 -> 72
            4, 6 -> 54
            else -> 34
        }
        return listOfNotNull(TrackIndex(first), TrackIndex(42).takeIf { frame >= 6 })
    }

    val STEPS: List<Step> = buildList {
        for (frame in 0 until 6) {
            val cut = SheetBox((frame % 3) * 104, (frame / 3) * 88, 104, 88)
            add(Step.Frame(Sheet.DYING, cut, WHERE_HE_STOOD, seeThrough = false, heardAt(frame), A_FRAME))
        }
        CRUMBLING_CUTS.forEachIndexed { i, cut ->
            add(Step.Frame(Sheet.CRUMBLING, cut, WHERE_HE_STOOD, seeThrough = true, heardAt(6 + i), A_FRAME))
        }
        for (drop in 0 until 19) {
            add(Step.PaneDrops(At(PANE_LEFT, NOTHING_ABOVE + drop * 5 - 90), listOf(TrackIndex(119)), A_DROP))
        }
        add(Step.Rest(listOf(TrackIndex(5)), Ticks(60)))
    }

    fun showingAt(step: Int): Showing {
        val drawn = STEPS.take(step + 1).filterIsInstance<Step.Frame>()
        val laidDownLast = drawn.indexOfLast { !it.seeThrough }
        val pane = STEPS.take(step + 1).filterIsInstance<Step.PaneDrops>().lastOrNull()?.at
        return Showing(drawn.drop(laidDownLast), pane)
    }
}
