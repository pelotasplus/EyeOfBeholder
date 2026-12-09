package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Damage
import pl.pelotasplus.eyeofbeholder.data.model.DamageDice
import pl.pelotasplus.eyeofbeholder.data.model.DealtBy
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSize
import pl.pelotasplus.eyeofbeholder.data.model.RemoteWeaponChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The first game's twenty-two kinds of monster, as one table for the whole game. */
class Eob1MonsterKindsTest {

    private val all = Eob1MonsterKinds.all

    @Test
    fun `there are twenty-two kinds, numbered by type`() {
        assertEquals((0..21).toList(), all.map { it.id })
    }

    @Test
    fun `a kobold`() {
        val kobold = all[0]
        assertEquals(7, kobold.armorClass)
        assertEquals(18, kobold.hitChance)
        assertEquals(-1, kobold.level)
        assertEquals(1, kobold.attacksPerRound)
        assertEquals(DamageDice(1, 4, 0), kobold.dmgDc.first())
        assertEquals(15, kobold.experience)
        assertEquals(MonsterSize.FOUR_TO_A_SQUARE, kobold.size)
        assertEquals(2, kobold.sound1)
        assertEquals(75, kobold.sound2)
        assertEquals(-1, kobold.tuResist)
    }

    @Test
    fun `hit points come from the level`() {
        assertEquals(listOf(1, 4, 0), all[0].hitDice())
        assertEquals(listOf(8, 8, 0), all[17].hitDice())
        assertEquals(listOf(35, 8, 0), all[21].hitDice())
    }

    @Test
    fun `a skeleton's blades are halved`() {
        listOf(2, 8).forEach { type ->
            val sword = DealtBy.AWeapon(enchantment = 0, edged = true)
            assertEquals(Damage(5), all[type].immunities.softened(Damage(10), sword), "type $type")
            assertFalse(all[type].changesRatherThanDying, "type $type")
        }
        assertEquals(Damage(10), all[0].immunities.softened(Damage(10), DealtBy.AWeapon(0, edged = true)))
    }

    @Test
    fun `undead are undead`() {
        assertEquals(listOf(2, 3, 8), all.filter { it.isUndead }.map { it.id })
    }

    @Test
    fun `a kind that may not shoot does not`() {
        assertEquals(0, all[0].numRemoteAttacks)
        assertEquals(4, all[4].numRemoteAttacks)
        assertEquals(255, all[17].numRemoteAttacks)
    }

    @Test
    fun `each shooter fires what the first game gives it`() {
        assertEquals(
            mapOf(
                4 to listOf(9),
                14 to listOf(0, 0, 0, 0, 0, 2, 2, 5, 6, 0),
                15 to listOf(-60),
                16 to listOf(0),
                17 to listOf(20),
                21 to listOf(2, 10, 11, 21),
            ),
            all.filter { it.remoteWeapons.isNotEmpty() }.associate { it.id to it.remoteWeapons },
        )
        assertEquals(RemoteWeaponChoice.ByShotsLeft, all[14].remoteWeaponChoice)
        assertEquals(RemoteWeaponChoice.AtRandom, all[21].remoteWeaponChoice)
    }

    private fun pl.pelotasplus.eyeofbeholder.data.model.MonsterProperty.hitDice() =
        listOf(hpDcTimes, hpDcPips, hpDcBase)
}
