package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.TheFirstEnding
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The first game's ending: the last of TEXT.DAT's texts, read in the box held
 * over the view a boxful at a time, to a sound of its own.
 */
@Category(NeedsGameData::class)
class TheFirstEndingTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val font = runBlocking { FontRepositoryImpl(resources).loadFont("FONT6.FNT").getOrThrow() }
    private val text = runBlocking { DialogueTextRepositoryImpl(resources).text(TheFirstEnding.TEXT).getOrThrow() }

    @Test
    fun `it is text 51, heard as sound 20`() {
        assertEquals(DialogueTextId(51), TheFirstEnding.TEXT)
        assertEquals(TrackIndex(20), TheFirstEnding.HEARD)
    }

    @Test
    fun `it opens on the remains of Xanathar and ends in congratulations`() {
        val pages = TheFirstEnding.pages(text, font).map { words(it).joinToString(" ") }
        assertTrue(pages.first().startsWith("As the party picks through the remains of Xanathar"), pages.first())
        assertTrue(pages.last().endsWith("Congratulations on your successful quest!\""), pages.last())
    }

    /** The box is 156 pixels of writing, and a line of this font is 6 high. */
    @Test
    fun `it takes two boxfuls of 26 lines`() {
        assertEquals(26, DialogueScene.ReadOff.APageOverTheView.linesThatFit(font))
        assertEquals(2, TheFirstEnding.pages(text, font).size)
    }

    @Test
    fun `no page holds more than the box does`() {
        val fits = DialogueScene.ReadOff.APageOverTheView.linesThatFit(font)
        TheFirstEnding.pages(text, font).forEachIndexed { at, page ->
            val lines = DialogueScene.linesOf(page, font, DialogueScene.ReadOff.APageOverTheView)
            assertTrue(lines <= fits, "page $at runs to $lines lines, and the box holds $fits")
        }
    }

    @Test
    fun `every word is read once, in order`() {
        val pages = TheFirstEnding.pages(text, font)
        assertTrue(pages.size > 1, "the whole of it fitted one box")
        assertEquals(words(text.pages.joinToString("\n")), pages.flatMap(::words))
    }

    private fun words(of: String) = of.split(Regex("\\s+")).filter { it.isNotEmpty() }
}
