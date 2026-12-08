package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import kotlin.test.Test
import kotlin.test.assertEquals

class MonsterRulesTest {

    @Test
    fun `each game plays by its own rules`() {
        assertEquals(MonsterRules.EOB1, GameTitle.EOB1.monsterRules)
        assertEquals(MonsterRules.EOB2, GameTitle.EOB2.monsterRules)
    }
}
