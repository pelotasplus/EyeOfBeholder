package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.ThePlayField
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.features.view_cone_debug.ViewConeDebugViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What an agent playing is told, at places the goldens already show — so
 * what to expect is what is on those pictures, read off them.
 */
@Category(NeedsGameData::class)
class WhatTheAgentIsToldTest {

    private fun toldAt(level: String, at: Location, facing: Direction): Observation = runBlocking {
        val field = ThePlayField()
        field.opened(level, at, facing)
        field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
        requireNotNull(field.viewModel.observation())
    }

    /** `level12-plate-7x13-north`: a guardian two squares off, facing the party, on a plate, a wall behind it. */
    @Test
    fun `a monster in sight is told as it is drawn`() {
        val told = toldAt("LEVEL12.INF", Location(7, 13), Direction.NORTH)
        val itsSquare = told.inSight.single { it.monsters.isNotEmpty() }

        assertEquals(2, itsSquare.ahead)
        assertEquals(0, itsSquare.across)
        assertEquals(listOf(SeenMonster(looksLike = "guardian", facing = "towards you", standing = "middle")), itsSquare.monsters)
        assertTrue(itsSquare.floor != null, "the plate under it was not told")
        assertEquals("wall", told.inSight.single { it.ahead == 3 }.near)
    }

    /** `level5-10x8-east`: a wall straight in front, and nothing beyond it is told. */
    @Test
    fun `nothing behind a wall is told`() {
        val told = toldAt("LEVEL5.INF", Location(10, 8), Direction.EAST)

        assertEquals("wall", told.inSight.single { it.ahead == 1 }.near)
        assertTrue(told.inSight.none { it.ahead > 1 }, "it was told what is behind the wall")
    }

    /** `level1-door`: a shut door fills the view, and nothing beyond it is told. */
    @Test
    fun `nothing behind a shut door is told`() {
        val told = toldAt("LEVEL1.INF", Location(9, 13), Direction.WEST)

        assertTrue(told.inSight.single { it.ahead == 1 && it.across == 0 }.near!!.startsWith("shut door"))
        assertTrue(told.inSight.none { it.ahead > 1 }, "it was told what is behind the door: ${told.inSight}")
    }

    /** The quick start party as the panel shows them: who is in each hand, what they could cast. */
    @Test
    fun `the party is told as the panel shows them`() {
        val told = toldAt("LEVEL5.INF", Location(10, 8), Direction.EAST)
        val laurann = told.party.single { it.name == "LAURANN" }

        assertEquals(4, told.party.size)
        assertEquals(listOf("+1 Dagger", "Spellbook"), laurann.hands)
        assertEquals(listOf("Turn undead"), told.party.single { it.name == "WOLFSPIRIT" }.spells)
    }

    /** The old woman in the forest, as the screen shows her: her greeting, and three buttons. */
    @Test
    fun `a dialogue is told with its words and buttons`() = runBlocking {
        val field = ThePlayField()
        field.opened("LEVEL4.INF", Location(18, 10), Direction.EAST)
        field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
        field.viewModel.onEvent(ViewConeDebugViewModel.Event.MoveForward)
        field.until("the woman to ask") { field.viewModel.state.value.dialog?.scene?.buttons?.isNotEmpty() == true }

        val dialogue = assertNotNull(field.viewModel.observation()?.dialogue)
        assertEquals(listOf("INQUIRE", "ATTACK", "LEAVE"), dialogue.buttons)
        assertTrue(dialogue.says.joinToString(" ").contains("old, haggard woman", ignoreCase = true), "said ${dialogue.says}")
    }
}
