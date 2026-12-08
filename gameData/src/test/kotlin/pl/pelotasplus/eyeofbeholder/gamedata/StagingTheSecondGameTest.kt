package pl.pelotasplus.eyeofbeholder.gamedata

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StagingTheSecondGameTest {

    private val root = createTempDirectory("staging").toFile()
    private val game = File(root, "EOB2").apply { mkdirs() }
    private val files = File(root, "files")

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun gameFile(name: String, contents: String = name) = File(game, name).writeText(contents)

    @Test
    fun `the game's own files are copied as they are`() {
        gameFile("LEVEL1.INF", "level one")
        gameFile("START.EXE")

        stageSecondGame(game, files)

        assertEquals("level one", File(files, "eob2/LEVEL1.INF").readText())
        assertTrue(File(files, "eob2/START.EXE").isFile)
    }

    @Test
    fun `the quick start party comes but a player's own saves do not`() {
        gameFile("EOBDATA0.SAV")
        gameFile("EOBDATA5.SAV")

        stageSecondGame(game, files)

        assertTrue(File(files, "eob2/EOBDATA0.SAV").isFile)
        assertFalse(File(files, "eob2/EOBDATA5.SAV").exists())
    }

    @Test
    fun `what is not one of the game's files is left behind`() {
        gameFile("LEVEL1.INF")
        gameFile("run.sh")
        gameFile("8E2183B8594E7C051F8548B1169E58C5BAA8F81238D1FA29BC06999B7A709EB1")
        File(game, "logs").mkdirs()

        stageSecondGame(game, files)

        assertEquals(listOf("LEVEL1.INF", "manifest.txt"), File(files, "eob2").list()!!.sorted())
    }

    @Test
    fun `the manifest names every staged file in order`() {
        gameFile("ZOMBIE.CPS")
        gameFile("AZURE.PAL")
        gameFile("EOBDATA5.SAV")

        stageSecondGame(game, files)

        assertEquals(listOf("AZURE.PAL", "ZOMBIE.CPS"), File(files, "eob2/manifest.txt").readLines())
    }

    @Test
    fun `the rendered sounds already there are kept`() {
        File(files, "eob2/audio").mkdirs()
        File(files, "eob2/audio/clips.json").writeText("{}")
        gameFile("LEVEL1.INF")

        stageSecondGame(game, files)

        assertEquals("{}", File(files, "eob2/audio/clips.json").readText())
    }
}
