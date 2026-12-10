package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.TheBeholderBonus
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The page the first game adds to its ending for a party that found all
 * twelve of its hidden bonuses: who they were, and a password made of their
 * names.
 */
class TheBeholderBonusTest {

    private fun champion(name: String, inTheParty: Boolean = true) = Champion(
        name = name,
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10), constitution = Ability(10, 10)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        levels = listOf(ClassLevel(1, XpPoints(0))),
        carrying = List(CarrySlot.ALL_OF_THEM) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(if (inTheParty) 1 else 0),
    )

    /** A slot left empty, or a champion who has left the party and whose name is still kept: [GHOST]. */
    private fun party(vararg names: String?) =
        names.map { name ->
            when (name) {
                null -> champion("", inTheParty = false)
                GHOST -> champion(GHOST, inTheParty = false)
                else -> champion(name)
            }
        } + List(Champion.PARTY_SLOTS - names.size) { champion("", inTheParty = false) }

    private fun withBonuses(bits: IntRange) = bits.fold(GameState(party = PartyState(Location(0, 0), Direction.NORTH))) { world, bit ->
        world.globalFlagSet(FlagBit(bit))
    }

    @Test
    fun `it is earned with all twelve bonuses, global flags 1 to 12`() {
        assertTrue(TheBeholderBonus.isEarned(withBonuses(1..12)))
        assertTrue(TheBeholderBonus.isEarned(withBonuses(0..13)))
        assertFalse(TheBeholderBonus.isEarned(withBonuses(1..11)))
        assertFalse(TheBeholderBonus.isEarned(withBonuses(2..12)))
    }

    /** 'A' is 65 and 'b' is 98: 4225 + 9604 is 13829, which is 3605 in hex. */
    @Test
    fun `the password is the sum of the squares of the letters`() {
        assertEquals("3605", TheBeholderBonus.password(party("Ab")).written)
    }

    /**
     * Ab 13829, C 4489, Zed 8100 + 10201 + 10000, Yo 7921 + 12321: 66861.
     * Only its low sixteen bits are written: 1325, 052d.
     */
    @Test
    fun `all six slots count, only those in the party, and only the low sixteen bits are written`() {
        assertEquals("052d", TheBeholderBonus.password(party("Ab", GHOST, "C", null, "Zed", "Yo")).written)
    }

    /** '1' is 49, and 2401 is 961 in hex. */
    @Test
    fun `a short sum is written with four digits`() {
        assertEquals("0961", TheBeholderBonus.password(party("1")).written)
    }

    /** A name's byte is signed: 0xE9 counts as -23, 529, and not as 233. */
    @Test
    fun `a letter past the first 128 counts as a negative byte`() {
        assertEquals("0211", TheBeholderBonus.password(party("é")).written)
        assertEquals("0211", TheBeholderBonus.password(party("￩")).written)
    }

    /** Four lines of names, whoever stands in the last two slots; they still count in the password. */
    @Test
    fun `the page names the first four slots and gives the password`() {
        val page = TheBeholderBonus.text(party("Ab", GHOST, "C", null, "Zed", "Yo"))
        assertEquals(
            "Congratulations on completing all 12 Beholder Bonuses.\n\n" +
                "The names of the character in your winning Beholder Bonus party are:\n\n" +
                "\nAb\n\nC\n" +
                "\n\nPassword: 052d",
            page,
        )
    }

    private companion object {
        const val GHOST = "Ghost"
    }
}
