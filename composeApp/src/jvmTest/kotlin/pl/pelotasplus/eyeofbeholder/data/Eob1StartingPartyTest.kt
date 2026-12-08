package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The first game has no quick start party, so it starts with the second
 * game's four, made the way the first game's character creation makes anybody:
 * at its starting levels for 5000 experience, every hit die at its best, and
 * the kit it hands each class.
 */
@Category(NeedsGameData::class)
class Eob1StartingPartyTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val definitions = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, GameTitle.EOB1).loadItemTypes().getOrThrow() }
    private val party = eob1StartingParty(definitions.items, types)
    private val four = party.champions.filter { it.inTheParty }

    private val secondGames = runBlocking {
        OriginalSaveRepositoryImpl(ResourceRepositoryImpl(GameTitle.EOB2))
            .loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .getOrThrow()
            .champions
    }

    @Test
    fun `the four are who EoB2 starts with`() {
        assertEquals(Champion.PARTY_SLOTS, party.champions.size, "the panel draws a box for every slot")
        assertEquals(4, four.size)

        fun Champion.who() = listOf(name, race, sex, characterClass, alignment, portrait, abilities)
        assertEquals(secondGames.map { it.who() }, four.map { it.who() })
        assertEquals(listOf(2, 24, 0, 29), four.map { it.portrait.value })
    }

    /**
     * Levels by the start-level table: three for a single class, a thief's
     * four, a fighter/thief's two and three. 5000 split over each class.
     *
     * Hit points are each level's die at its most plus what constitution adds,
     * shared over the classes: a paladin's d10 with 17 (+3) for three levels,
     * a fighter/thief's (10+5)/2 twice and (6+5)/2 three times with 19 (+5),
     * a cleric's d8 with 16 (+2), a mage's d4 with 11 (nothing).
     */
    @Test
    fun `they start where EoB1 starts a character`() {
        assertEquals(
            listOf(
                listOf(ClassLevel(3, XpPoints(5000))),
                listOf(ClassLevel(2, XpPoints(2500)), ClassLevel(3, XpPoints(2500))),
                listOf(ClassLevel(3, XpPoints(5000))),
                listOf(ClassLevel(3, XpPoints(5000))),
            ),
            four.map { it.levels },
        )
        assertEquals(
            listOf(HitPoints(39, 39), HitPoints(29, 29), HitPoints(30, 30), HitPoints(12, 12)),
            four.map { it.hitPoints },
        )
        assertTrue(four.all { it.food.value == 100 })
    }

    /** The book a new mage is given, in the first game's book order. */
    @Test
    fun `the mage knows the five spells a new mage is given`() {
        assertEquals(
            setOf(Spell.DETECT_MAGIC, Spell.MAGIC_MISSILE, Spell.SHIELD, Spell.SHOCKING_GRASP, Spell.MELFS_ACID_ARROW),
            four[3].knownMageSpells,
        )
        assertTrue(four.take(3).all { it.knownMageSpells.isEmpty() })
    }

    /**
     * Rations in the fourth slot for everybody and the Letter of Marque in the
     * third for whoever leads; then each class's kit, a dwarf's sword being an
     * axe.
     */
    @Test
    fun `each carries rations and their class's kit`() {
        assertEquals(
            listOf(
                mapOf(0 to "Short sword", 2 to "Commission and Letter of Marque", 3 to "Iron Rations",
                    4 to "Paladin Holy Symbol", 17 to "Leather armor", 21 to "Leather boots"),
                mapOf(0 to "Axe", 2 to "Lock picks", 3 to "Iron Rations", 17 to "Leather armor", 21 to "Leather boots"),
                mapOf(0 to "Mace", 1 to "Cleric Holy symbol", 3 to "Iron Rations", 17 to "Leather armor"),
                mapOf(0 to "Dagger", 1 to "Spellbook", 3 to "Iron Rations", 17 to "Robe"),
            ),
            four.map { it.kit() },
        )
    }

    /**
     * What is carried are copies, each in a table slot of its own, made in
     * the slots ITEM.DAT leaves empty before any past its end; the patterns
     * they are copied from stay where they were.
     */
    @Test
    fun `what they carry are copies of their own`() {
        val carried = four.flatMap { it.carrying }.filter { it.isSomething }.map { it.value }

        assertEquals(6 + 5 + 4 + 4, carried.size)
        assertEquals(carried.size, carried.toSet().size)
        val free = definitions.items.indices.filter { !definitions.items[it].exists && it > 0 }
        assertEquals(free.take(carried.size).toSet(), carried.toSet())
        assertTrue(carried.all { party.items[it].location == Item.CARRIED && party.items[it].level == Item.CARRIED_LEVEL })
        assertEquals(definitions.items.size, party.items.size)
        definitions.items.indices.filter { it !in carried }.forEach { at ->
            assertEquals(definitions.items[at].level, party.items[at].level, "entry $at")
        }
    }

    /**
     * Ten, less what dexterity is worth, less leather armour's two: 15 (-1),
     * 17 (-3) and 16 (-2). A mage's robe turns nothing, and 19 is worth -4.
     */
    @Test
    fun `their armour class counts what they wear`() {
        assertEquals(listOf(7, 5, 6, 6), four.map { it.armorClass.value })
    }

    @Test
    fun `a new first-game world never asks for EOBDATA0_SAV`() = runBlocking {
        val field = ThePlayField(GameTitle.EOB1)
        try {
            field.opened(GameTitle.EOB1.startingLevel, GameTitle.EOB1.startingAt, GameTitle.EOB1.startingFacing)
            field.until("the party") { field.viewModel.state.value.game.champions.any { it.inTheParty } }

            val game = field.viewModel.state.value.game
            assertEquals(four.map { it.name }, game.champions.filter { it.inTheParty }.map { it.name })
            assertEquals(party.items, game.items)
            assertEquals(emptyList(), field.originalSavesRead)
        } finally {
            field.leave()
        }
    }

    private fun Champion.kit(): Map<Int, String> =
        CarrySlot.EVERY_ONE
            .filter { holding(it).isSomething }
            .associate { it.index to definitions.names[party.items[holding(it).value].nameUnidentified] }
}
