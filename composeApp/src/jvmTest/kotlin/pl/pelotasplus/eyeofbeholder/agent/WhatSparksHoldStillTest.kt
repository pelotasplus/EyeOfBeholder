package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.ThePlayField
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.Location
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A spell's show is played with the world stopped: nothing walks, swings,
 * flies or bites until it is over and the spell has done what it does.
 */
@Category(NeedsGameData::class)
class WhatSparksHoldStillTest {

    @Test
    fun `a thing in the air hangs still while sparks are up, and flies on once they are over`() =
        heldStillWhile(spell = "detect magic", page = 0) { it.sparklingOverTheParty != null }

    @Test
    fun `a thing in the air hangs still while a cone of cold swirls, and flies on once it is over`() =
        heldStillWhile(spell = "cone of cold", page = 4) { it.vortex != null }

    /** A dagger thrown down the fourth floor's corridor, and Laurann's [spell] cast before it lands. */
    private fun heldStillWhile(spell: String, page: Int, showing: (GameState) -> Boolean): Unit = runBlocking {
        val field = ThePlayField()
        try {
            field.opened("LEVEL4.INF", Location(18, 14), Direction.NORTH)
            field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
            assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = spell)))
            assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
            field.until("the book to open") { field.viewModel.observation()?.book != null }
            assertNull(field.viewModel.act(AgentAction.BookTab(page)))
            val world = { field.viewModel.state.value.game }

            assertNull(field.viewModel.setUp(QaSetup.GiveItem("dagger")))
            assertNull(field.viewModel.act(AgentAction.Throw(AgentAction.Side.LEFT)))
            assertNull(field.viewModel.act(AgentAction.BookLine(0)))
            field.until("the $spell to show") { showing(world()) }
            val inTheAir = world().inFlight
            assertTrue(inTheAir.isNotEmpty(), "the dagger was down before the $spell showed")

            withTimeout(SHOWS_FOR_AT_MOST) {
                while (true) {
                    val now = world()
                    if (!showing(now)) break
                    assertEquals(inTheAir, now.inFlight, "the dagger flew on while the $spell showed")
                    delay(10)
                }
            }

            field.until("the dagger to land") { world().inFlight.isEmpty() }
        } finally {
            field.leave()
        }
    }

    private companion object {
        const val SHOWS_FOR_AT_MOST = 10_000L
    }
}
