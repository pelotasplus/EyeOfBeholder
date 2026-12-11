package pl.pelotasplus.eyeofbeholder.agentserver

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which refusals a batch waits out rather than stopping on, as the game words them. */
class WhatPassesOfItselfTest {

    @Test
    fun `a swing, a step and a spell's show each pass of themselves`() {
        assertTrue(passesOfItself("Not done: the party are being swung at."))
        assertTrue(passesOfItself("Not done: the last step is still being taken."))
        assertTrue(passesOfItself("Not done: a spell is still being cast."))
    }

    @Test
    fun `a menu, a dialogue or a wall does not`() {
        assertFalse(passesOfItself("Not done: a menu is open."))
        assertFalse(passesOfItself("Not done: a dialogue is up."))
        assertFalse(passesOfItself("The step went nowhere: wall ahead."))
    }
}
