package pl.pelotasplus.eyeofbeholder.agentserver

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which hand `drink` puts a potion into, and how it tells the potion got there. */
class DrinkingTest {

    private fun champion(vararg hands: String): JsonObject =
        Games.json.parseToJsonElement(
            """{"name":"PERICLES","hands":[${hands.joinToString { "\"$it\"" }}]}""",
        ).jsonObject

    @Test
    fun `an empty hand at rest is used, so nothing has to be set aside`() {
        assertEquals(0, handToDrinkWith(champion("empty", "Shield")))
        assertEquals(0, handToDrinkWith(champion("empty (last: 6)", "Shield")))
        assertEquals(1, handToDrinkWith(champion("Long sword", "empty")))
    }

    @Test
    fun `an empty hand still recovering is used before one that holds something`() {
        assertEquals(1, handToDrinkWith(champion("empty (recovering)", "empty")))
        assertEquals(0, handToDrinkWith(champion("empty (recovering, last: 6)", "Shield")))
        assertEquals(0, handToDrinkWith(champion("empty (6, recovering)", "Shield")))
    }

    @Test
    fun `with both hands full the off hand is used, keeping the weapon`() {
        assertEquals(1, handToDrinkWith(champion("Long sword", "Shield")))
    }

    @Test
    fun `a hand holds a thing when it shows that thing, whatever it reports`() {
        val drinker = champion("Long sword", "Potion of Healing (recovering)")

        assertTrue(holdsIn(drinker, 1, "Potion of Healing"))
        assertFalse(holdsIn(drinker, 0, "Potion of Healing"))
        assertFalse(holdsIn(champion("Long sword", "Potion of Healing Extra"), 1, "Potion of Healing"))
    }
}
