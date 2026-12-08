package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A script is handed the world when it starts and gives it back when it ends,
 * and what happened to a champion in between has to survive the giving back.
 *
 * The game is driven on an agent's clock, so a script's pause lasts until the
 * test lets time pass: the change lands inside the pause every time, rather
 * than whenever the timing happens to put it there.
 */
@Category(NeedsGameData::class)
class WhatAScriptGivesBackTest {

    /**
     * Stepping onto 15x6 on the seventh floor runs a script that forbids
     * resting, shows the view, pauses for fifteen ticks without taking the
     * party, then puts up a speech and ends. Nothing in it touches a champion.
     */
    @Test
    fun `a spell learnt while a script pauses is kept when it ends`() = runBlocking {
        val field = ThePlayField()
        field.opened("LEVEL7.INF", at = Location(15, 7), facing = Direction.NORTH)
        field.until("the party") { field.viewModel.state.value.game.champions.isNotEmpty() }
        field.agentTime.takeOver()
        assertFalse(field.viewModel.state.value.game.preventRest, "resting was forbidden before the script")

        // Rest forbidden on screen is the view the script showed just before
        // its pause.
        assertNull(field.viewModel.act(AgentAction.Step(AgentAction.Way.FORWARD)))
        field.timeUntil("the script to reach its pause") { field.viewModel.state.value.game.preventRest }
        assertNull(field.told.dialogue, "the pause was over before the spell was given")

        assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = LAURANN, spell = "shield", ready = true)))

        // The box goes up a moment before its words and its button do, and an
        // answer in that moment answers nothing.
        field.timeUntil("the speech") { field.told.dialogue?.buttons?.isNotEmpty() == true }
        assertNull(field.viewModel.act(AgentAction.Answer(button = 0)))
        field.timeUntil("the speech to be taken down") { field.told.dialogue == null }

        // The speech comes down one instruction before the script ends and
        // gives its world back, and nothing on screen marks that last step.
        delay(A_MOMENT_FOR_THE_SCRIPT_TO_FINISH)
        field.agentTime.advance(A_MOMENT_FOR_THE_SCRIPT_TO_FINISH)

        val pages = requireNotNull(field.viewModel.state.value.game.championIn(PartySlot(LAURANN)))
            .spellsOf(Discipline.MAGE)
        assertTrue(SpellSlot.Ready(Spell.SHIELD) in pages.slots, "the script gave back the champion it started with")
    }

    private val ThePlayField.told get() = requireNotNull(viewModel.observation())

    /** Lets the game run a little at a time until [wanted], so it stops close after. */
    private suspend fun ThePlayField.timeUntil(what: String, wanted: () -> Boolean) =
        until(what) {
            wanted() || run {
                runBlocking { agentTime.advance(A_LITTLE_GAME_TIME) }
                false
            }
        }

    private companion object {
        const val LAURANN = 3

        const val A_LITTLE_GAME_TIME = 20L
        const val A_MOMENT_FOR_THE_SCRIPT_TO_FINISH = 500L
    }
}
