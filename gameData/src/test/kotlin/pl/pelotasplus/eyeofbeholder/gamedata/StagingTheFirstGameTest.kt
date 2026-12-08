package pl.pelotasplus.eyeofbeholder.gamedata

import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StagingTheFirstGameTest {

    private val root = createTempDirectory("staging").toFile()
    private val game = File(root, "EOB1").apply { mkdirs() }
    private val files = File(root, "files")

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    /** A PAK as the game packs one: offset and name pairs, then the members. */
    private fun pak(vararg members: Pair<String, String>, trailing: ByteArray = byteArrayOf()): ByteArray {
        val tableSize = members.sumOf { 4 + it.first.length + 1 } + trailing.size
        val out = ByteArrayOutputStream()
        var offset = tableSize
        members.forEach { (name, contents) ->
            out.write(le32(offset))
            out.write(name.toByteArray())
            out.write(0)
            offset += contents.length
        }
        out.write(trailing)
        members.forEach { (_, contents) -> out.write(contents.toByteArray()) }
        return out.toByteArray()
    }

    private fun le32(value: Int) = byteArrayOf(
        value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte(),
    )

    private fun staged(name: String) = File(files, "eob1/$name")

    @Test
    fun `each member comes out whole`() {
        File(game, "EOBDATA3.PAK").writeBytes(pak("LEVEL1.INF" to "level one", "LEVEL1.MAZ" to "maze"))

        stageFirstGame(game, files)

        assertEquals("level one", staged("LEVEL1.INF").readText())
        assertEquals("maze", staged("LEVEL1.MAZ").readText())
    }

    @Test
    fun `the last member runs to the end of the file`() {
        File(game, "EOBDATA1.PAK").writeBytes(pak("ADLIB.DAT" to "a", "TEXT.CMP" to "the rest of it"))

        stageFirstGame(game, files)

        assertEquals("the rest of it", staged("TEXT.CMP").readText())
    }

    @Test
    fun `a table ending in something that is not a name stops there`() {
        // four bytes that would be an offset, then a name that is no name
        val garbage = le32(0) + byteArrayOf(0x81.toByte(), 0x35, 0x04, 0)
        File(game, "EOBDATA2.PAK").writeBytes(pak("EOBPAL.COL" to "palette", trailing = garbage))

        stageFirstGame(game, files)

        assertEquals(listOf("EOBPAL.COL", "manifest.txt"), File(files, "eob1").list()!!.sorted())
    }

    @Test
    fun `a file in two archives is taken once`() {
        File(game, "EOBDATA2.PAK").writeBytes(pak("EOBPAL.COL" to "palette"))
        File(game, "EOBDATA4.PAK").writeBytes(pak("EOBPAL.COL" to "palette", "BLUE.PAL" to "blue"))

        stageFirstGame(game, files)

        assertEquals(listOf("BLUE.PAL", "EOBPAL.COL"), staged("manifest.txt").readLines())
    }

    @Test
    fun `a file packed twice with different bytes is refused`() {
        File(game, "EOBDATA2.PAK").writeBytes(pak("EOBPAL.COL" to "palette"))
        File(game, "EOBDATA4.PAK").writeBytes(pak("EOBPAL.COL" to "another"))

        assertFailsWith<IllegalStateException> { stageFirstGame(game, files) }
    }

    @Test
    fun `loose files come too, but not the programs, the archives or a player's save`() {
        File(game, "EOBDATA3.PAK").writeBytes(pak("LEVEL1.INF" to "level one"))
        listOf("FONT6.FNT", "EOB.EXE", "MCGA.OVL", "EOBDATA.SAV").forEach { File(game, it).writeText(it) }

        stageFirstGame(game, files)

        assertTrue(staged("FONT6.FNT").isFile)
        listOf("EOB.EXE", "MCGA.OVL", "EOBDATA.SAV", "EOBDATA3.PAK").forEach {
            assertFalse(staged(it).exists(), "$it should not be staged")
        }
        assertEquals(listOf("FONT6.FNT", "LEVEL1.INF"), staged("manifest.txt").readLines())
    }
}
