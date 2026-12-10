package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.SheetBox
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath.At
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath.Showing
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath.Sheet
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class XanatharsDeathTest {

    private val steps = XanatharsDeath.STEPS
    private val frames = steps.filterIsInstance<Step.Frame>()
    private val drops = steps.filterIsInstance<Step.PaneDrops>()

    @Test
    fun `ten frames, then nineteen steps of the pane falling, then a rest`() {
        assertEquals(30, steps.size)
        assertEquals(10, frames.size)
        assertEquals(19, drops.size)
        assertTrue(steps.last() is Step.Rest)
        assertEquals(frames + drops + steps.last(), steps)
    }

    @Test
    fun `the first six frames are cut from the dying sheet three to a row and laid down whole`() {
        frames.take(6).forEachIndexed { i, frame ->
            assertEquals(Sheet.DYING, frame.sheet)
            assertEquals(SheetBox((i % 3) * 104, (i / 3) * 88, 104, 88), frame.cut)
            assertEquals(At(32, 10), frame.at)
            assertEquals(false, frame.seeThrough)
        }
    }

    /** The second sheet holds four pictures in a square, but only two of them are ever shown, each twice. */
    @Test
    fun `the last four are drawn over them from the crumbling sheet`() {
        assertEquals(
            listOf(SheetBox(0, 0, 112, 88), SheetBox(0, 0, 112, 88), SheetBox(112, 88, 112, 88), SheetBox(112, 88, 112, 88)),
            frames.drop(6).map { it.cut },
        )
        frames.drop(6).forEach {
            assertEquals(Sheet.CRUMBLING, it.sheet)
            assertEquals(At(32, 10), it.at)
            assertEquals(true, it.seeThrough)
        }
    }

    @Test
    fun `each frame is heard and held`() {
        assertEquals(
            listOf(
                listOf(34), listOf(34), listOf(72), listOf(34), listOf(54), listOf(34),
                listOf(54, 42), listOf(34, 42), listOf(34, 42), listOf(34, 42),
            ).map { it.map(::TrackIndex) },
            frames.map { it.sounds },
        )
        assertEquals(List(10) { Ticks(4) }, frames.map { it.holds })
    }

    @Test
    fun `the pane drops five rows a step from above the view to rest at its top`() {
        assertEquals((0 until 19).map { At(24, 8 + it * 5 - 90) }, drops.map { it.at })
        assertEquals(At(24, 8), drops.last().at)
        drops.forEach {
            assertEquals(listOf(TrackIndex(119)), it.sounds)
            assertEquals(Ticks(2), it.holds)
        }
        assertEquals(SheetBox(176, 0, 128, 95), XanatharsDeath.PANE)
        assertEquals(8, XanatharsDeath.NOTHING_ABOVE)
    }

    @Test
    fun `a dying frame covers the one before it`() {
        (0 until 6).forEach { step ->
            assertEquals(Showing(listOf(frames[step]), pane = null), XanatharsDeath.showingAt(step))
        }
    }

    @Test
    fun `the crumbling frames gather over the last dying one`() {
        assertEquals(Showing(frames.subList(5, 7), pane = null), XanatharsDeath.showingAt(6))
        assertEquals(Showing(frames.subList(5, 10), pane = null), XanatharsDeath.showingAt(9))
    }

    @Test
    fun `the pane falls over everything the frames left`() {
        val left = frames.subList(5, 10)
        assertEquals(Showing(left, At(24, -82)), XanatharsDeath.showingAt(10))
        assertEquals(Showing(left, At(24, 8)), XanatharsDeath.showingAt(28))
        assertEquals(Showing(left, At(24, 8)), XanatharsDeath.showingAt(29))
    }

    @Test
    fun `and it rests on a last sound`() {
        val rest = steps.last() as Step.Rest
        assertEquals(listOf(TrackIndex(5)), rest.sounds)
        assertEquals(Ticks(60), rest.holds)
    }

    @Test
    fun `every cut lies inside its sheet`() {
        (frames.map { it.cut } + XanatharsDeath.PANE).forEach {
            assertTrue(it.left >= 0 && it.top >= 0 && it.left + it.width <= 320 && it.top + it.height <= 200, "$it")
        }
    }

    @Test
    fun `the sheets are the three death pictures`() {
        assertEquals(listOf("XDEATH1.CPS", "XDEATH2.CPS", "XDEATH3.CPS"), Sheet.entries.map { it.file })
    }
}
