package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The first game writes its palettes with the top two bits of every byte set
 * at random. A palette read with them in has colours far out of range, and
 * the level's palette no longer matches the title's, which it nearly is.
 */
@Category(NeedsGameData::class)
class Eob1PaletteTest {

    private val palettes = PalRepositoryImpl(ResourceRepositoryImpl(GameTitle.EOB1))
    private val brick = runBlocking { palettes.loadPal("BRICK.PAL").getOrThrow() }
    private val title = runBlocking { palettes.loadPal("EOBPAL.COL").getOrThrow() }

    @Test
    fun `every colour is a colour`() {
        brick.colors.forEach { assertTrue(it.red in 0..255 && it.green in 0..255 && it.blue in 0..255, "$it") }
    }

    @Test
    fun `the level palette is the title palette but for a few entries`() {
        val differ = (0 until 256).filter {
            val a = brick.colors[it]
            val b = title.colors[it]
            a.red != b.red || a.green != b.green || a.blue != b.blue
        }
        assertEquals(listOf(41, 104, 106, 208, 209, 210), differ)
    }
}
