package pl.pelotasplus.eyeofbeholder.data

import kotlinx.serialization.json.Json
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.SpellPages
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The first game's spells, by its own numbers, levels and names. */
class Eob1SpellListTest {

    private val list = SpellList.EOB1

    @Test
    fun `the first game's numbers are its own`() {
        EOB1_NUMBERS.forEach { (number, spell) ->
            assertEquals(spell, list.of(number), "number $number")
            assertEquals(number, list.indexOf(spell), "$spell")
        }
    }

    @Test
    fun `clerics start at twenty-five`() {
        assertEquals(Spell.BLESS, list.spellNumbered(Discipline.CLERIC, 1))
        assertEquals(1, list.numberOf(Spell.BLESS, Discipline.CLERIC))
        assertEquals(Spell.LAY_ON_HANDS, list.spellNumbered(Discipline.CLERIC, 24))
        assertEquals(Spell.HOLD_MONSTER, list.spellNumbered(Discipline.MAGE, 25))
        assertEquals(Discipline.CLERIC, list.disciplineOf(Spell.CURE_LIGHT_WOUNDS))
        assertEquals(Discipline.MAGE, list.disciplineOf(Spell.STONESKIN))
    }

    @Test
    fun `levels`() {
        assertEquals(3, list.levelOf(Spell.FLAME_ARROW))
        assertEquals(4, list.levelOf(Spell.STONESKIN))
        assertEquals(5, list.levelOf(Spell.CLOUDKILL))
        assertEquals(1, list.levelOf(Spell.LAY_ON_HANDS))
        assertEquals(5, list.levelOf(Spell.RAISE_DEAD))
        assertEquals(2, list.levelOf(Spell.INVISIBILITY))
        assertEquals(4, list.levelOf(Spell.PROTECTION_FROM_LIGHTNING))
    }

    @Test
    fun `menu names`() {
        assertEquals(MAGE_MENU, list.of(Discipline.MAGE).map { list.menuNameOf(it) })
        assertEquals(CLERIC_MENU, list.of(Discipline.CLERIC).map { list.menuNameOf(it) })
    }

    @Test
    fun `the second game's spells are not on the first game's list`() {
        assertNull(list.indexOf(Spell.BLUR))
        assertNull(list.indexOf(Spell.TURN_UNDEAD))
        assertNull(list.indexOf(Spell.HEAL))
        assertNull(list.disciplineOf(Spell.HEAL))
    }

    @Test
    fun `an EoB1 book with a spell of its own survives a save`() {
        val pages = SpellPages.NONE.with(0, SpellSlot.Ready(Spell.STONESKIN)).with(10, SpellSlot.Learning(Spell.FLAME_ARROW))
        val json = Json.encodeToString(SpellPages.serializer(), pages)
        assertEquals(pages, Json.decodeFromString(SpellPages.serializer(), json))
    }

    private companion object {
        /** The first game's spell numbers, mage from one and cleric from twenty-six. */
        val EOB1_NUMBERS = mapOf(
            1 to Spell.ARMOUR, 2 to Spell.BURNING_HANDS, 3 to Spell.DETECT_MAGIC, 4 to Spell.MAGIC_MISSILE,
            5 to Spell.READ_MAGIC, 6 to Spell.SHIELD, 7 to Spell.SHOCKING_GRASP, 8 to Spell.INVISIBILITY,
            9 to Spell.KNOCK, 10 to Spell.MELFS_ACID_ARROW, 11 to Spell.STINKING_CLOUD, 12 to Spell.DISPEL_MAGIC,
            13 to Spell.FIREBALL, 14 to Spell.FLAME_ARROW, 15 to Spell.HASTE, 16 to Spell.HOLD_PERSON,
            17 to Spell.INVISIBILITY_TEN_FEET, 18 to Spell.LIGHTNING_BOLT, 19 to Spell.VAMPIRIC_TOUCH, 20 to Spell.FEAR,
            21 to Spell.ICE_STORM, 22 to Spell.STONESKIN, 23 to Spell.CLOUDKILL, 24 to Spell.CONE_OF_COLD,
            25 to Spell.HOLD_MONSTER,
            26 to Spell.BLESS, 27 to Spell.CURE_LIGHT_WOUNDS, 28 to Spell.CAUSE_LIGHT_WOUNDS,
            29 to Spell.A_CLERICS_DETECT_MAGIC, 30 to Spell.PROTECTION_FROM_EVIL, 31 to Spell.AID,
            32 to Spell.FLAME_BLADE, 33 to Spell.A_CLERICS_HOLD_PERSON, 34 to Spell.SLOW_POISON,
            35 to Spell.CREATE_FOOD, 36 to Spell.A_CLERICS_DISPEL_MAGIC, 37 to Spell.MAGICAL_VESTMENT,
            38 to Spell.PRAYER, 39 to Spell.REMOVE_PARALYSIS, 40 to Spell.CURE_SERIOUS_WOUNDS,
            41 to Spell.CAUSE_SERIOUS_WOUNDS, 42 to Spell.NEUTRALIZE_POISON, 43 to Spell.PROTECTION_FROM_EVIL_TEN_FEET,
            44 to Spell.PROTECTION_FROM_LIGHTNING, 45 to Spell.CURE_CRITICAL_WOUNDS, 46 to Spell.CAUSE_CRITICAL_WOUNDS,
            47 to Spell.FLAME_STRIKE, 48 to Spell.RAISE_DEAD, 49 to Spell.LAY_ON_HANDS,
            51 to Spell.A_DEATH_SPELL, 52 to Spell.A_DISINTEGRATION,
        )

        val MAGE_MENU = listOf(
            "Armor", "Burning Hands", "Detect Magic", "Magic Missile", "Read Magic", "Shield", "Shocking Grasp",
            "Invisibility", "Knock", "M's Acid Arrow", "Stinking Cloud", "Dispel Magic", "Fireball", "Flame Arrow",
            "Haste", "Hold Person", "Invisibility 10'", "Lightning Bolt", "Vampiric Touch", "Fear", "Ice Storm",
            "Stoneskin", "Cloudkill", "Cone of Cold", "Hold Monster",
        )

        val CLERIC_MENU = listOf(
            "Bless", "Cure Light Wnds", "Cause Light Wnds", "Detect Magic", "Protect-Evil", "Aid", "Flame Blade",
            "Hold Person", "Slow Poison", "Create Food", "Dispel Magic", "Magical Vestment", "Prayer",
            "Remove Paralysis", "Cure Serious", "Cause Serious", "Neutral-Poison", "Protect-Evil 10'",
            "Protect-Lightning", "Cure Critical", "Cause Critical", "Flame Strike", "Raise Dead", "Lay on Hands",
        )
    }
}
