package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Alignment
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.Eob1Npc
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.Race
import pl.pelotasplus.eyeofbeholder.data.model.Sex
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.laidOut
import pl.pelotasplus.eyeofbeholder.data.model.madeReady
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The nine people the first game can take along, as its table of them has
 * them, and what making one ready to join does to the item table.
 */
@Category(NeedsGameData::class)
class Eob1NpcsTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)
    private val itemsDat = runBlocking { ItemsRepositoryImpl(resources).loadItems().getOrThrow() }.items
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, GameTitle.EOB1).loadItemTypes().getOrThrow() }
    private val world = GameState(
        party = PartyState(GameTitle.EOB1.startingAt, GameTitle.EOB1.startingFacing),
        items = laidOut(itemsDat),
    )

    private fun made(who: Eob1Npc) = world.madeReady(who, types)

    @Test
    fun `the nine are numbered as the scripts and the bones number them`() {
        assertEquals(
            listOf("Anya", "Beohram", "Kirath", "Ileria", "Tyrra", "Tod Uphill", "Taghor", "Dohrum", "Keirgar"),
            (0..8).map { made(assertNotNull(Eob1Npc.of(NpcId(it)))).champion.name },
        )
    }

    @Test
    fun `each is who the table says`() {
        fun row(who: Eob1Npc) = made(who).champion.run {
            listOf(portrait.value, hitPoints, food.value, race, sex, characterClass, alignment, levels.single().level, levels.single().experience)
        }

        assertEquals(
            listOf(
                listOf(-1, HitPoints(45, 45), 100, Race.HUMAN, Sex.FEMALE, CharacterClass.FIGHTER, Alignment.CHAOTIC_GOOD, 4, XpPoints(8000)),
                listOf(-2, HitPoints(55, 55), 100, Race.HUMAN, Sex.MALE, CharacterClass.FIGHTER, Alignment.LAWFUL_GOOD, 7, XpPoints(78000)),
                listOf(-3, HitPoints(20, 20), 100, Race.HALF_ELF, Sex.MALE, CharacterClass.MAGE, Alignment.TRUE_NEUTRAL, 7, XpPoints(70000)),
                listOf(-4, HitPoints(52, 52), 100, Race.HALF_ELF, Sex.MALE, CharacterClass.CLERIC, Alignment.LAWFUL_GOOD, 6, XpPoints(20000)),
                listOf(-5, HitPoints(45, 45), 100, Race.HUMAN, Sex.FEMALE, CharacterClass.RANGER, Alignment.CHAOTIC_GOOD, 6, XpPoints(53000)),
                listOf(-6, HitPoints(32, 32), 100, Race.HALFLING, Sex.MALE, CharacterClass.THIEF, Alignment.CHAOTIC_NEUTRAL, 5, XpPoints(11583)),
                listOf(-7, HitPoints(3, 45), 25, Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.NEUTRAL_GOOD, 5, XpPoints(16234)),
                listOf(-8, HitPoints(28, 28), 100, Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.LAWFUL_GOOD, 3, XpPoints(5024)),
                listOf(-9, HitPoints(3, 45), 25, Race.DWARF, Sex.MALE, CharacterClass.FIGHTER, Alignment.NEUTRAL_GOOD, 5, XpPoints(8000)),
            ),
            Eob1Npc.entries.map(::row),
        )
        assertTrue(Eob1Npc.entries.all { made(it).champion.inTheParty })
    }

    @Test
    fun `abilities, with a fighter's percentile where there is one`() {
        fun scores(who: Eob1Npc) = made(who).champion.abilities.run {
            listOf(strength.max, strengthPercentile.max, intelligence.max, wisdom.max, dexterity.max, constitution.max, charisma.max)
        }

        assertEquals(
            listOf(
                listOf(18, 59, 5, 11, 14, 16, 9),
                listOf(17, 0, 9, 15, 13, 18, 17),
                listOf(11, 0, 17, 13, 18, 8, 12),
                listOf(10, 0, 12, 9, 15, 17, 17),
                listOf(16, 0, 14, 16, 18, 17, 7),
                listOf(17, 0, 11, 14, 19, 18, 16),
                listOf(17, 0, 11, 15, 15, 19, 9),
                listOf(18, 29, 13, 11, 16, 17, 14),
                listOf(18, 92, 15, 15, 12, 19, 17),
            ),
            Eob1Npc.entries.map(::scores),
        )
    }

    @Test
    fun `Taghor carries fresh copies of the axe, the chainmail and the dwarf helmet`() {
        val (after, taghor) = made(Eob1Npc.TAGHOR)

        val kit = listOf(CarrySlot(0) to AXE, CarrySlot(17) to CHAINMAIL, CarrySlot(19) to DWARF_HELMET)
        kit.forEach { (slot, pattern) ->
            val carried = taghor.holding(slot)
            assertNotEquals(pattern, carried, "slot ${slot.index} holds the pattern itself")
            val copy = after.items[carried.value]
            assertEquals(itemsDat[pattern.value].type, copy.type, "slot ${slot.index}")
            assertEquals(Item.CARRIED, copy.location)
            assertEquals(world.items[pattern.value], after.items[pattern.value], "the pattern was moved")
        }
        assertEquals(kit.size, taghor.carrying.count { it.isSomething })
    }

    /**
     * Ten, less what dexterity gives (15 is one, 16 two, 12 nothing), less the
     * chainmail's five. A helmet is worn where armour class does not look.
     */
    @Test
    fun `armour class is worked out afresh, not taken from the table`() {
        assertEquals(ArmorClass(4), made(Eob1Npc.TAGHOR).champion.armorClass)
        assertEquals(ArmorClass(3), made(Eob1Npc.DOHRUM).champion.armorClass)
        assertEquals(ArmorClass(10), made(Eob1Npc.KEIRGAR).champion.armorClass)
    }

    @Test
    fun `Dohrum carries fresh copies of his six things`() {
        val (after, dohrum) = made(Eob1Npc.DOHRUM)

        val kit = listOf(0 to AXE, 2 to POTION, 3 to RATIONS, 4 to RATIONS, 17 to CHAINMAIL, 19 to DWARF_HELMET)
        kit.forEach { (slot, pattern) ->
            val carried = dohrum.holding(CarrySlot(slot))
            assertNotEquals(pattern, carried, "slot $slot holds the pattern itself")
            assertEquals(itemsDat[pattern.value].type, after.items[carried.value].type, "slot $slot")
        }
        assertEquals(kit.size, dohrum.carrying.count { it.isSomething })
        assertNotEquals(dohrum.holding(CarrySlot(3)), dohrum.holding(CarrySlot(4)), "two rations, not one twice")
    }

    @Test
    fun `nobody else brings anything`() {
        listOf(Eob1Npc.ANYA, Eob1Npc.BEOHRAM, Eob1Npc.KIRATH, Eob1Npc.ILERIA, Eob1Npc.TYRRA, Eob1Npc.TOD_UPHILL, Eob1Npc.KEIRGAR)
            .forEach { who ->
                val (after, champion) = made(who)
                assertTrue(champion.carrying.none { it.isSomething }, who.name)
                assertEquals(world.items, after.items, who.name)
            }
    }

    @Test
    fun `Kirath's book holds the first game's spells its word names`() {
        assertEquals(
            setOf(
                Spell.ARMOUR, Spell.BURNING_HANDS, Spell.MAGIC_MISSILE, Spell.SHIELD, Spell.SHOCKING_GRASP,
                Spell.MELFS_ACID_ARROW, Spell.FIREBALL, Spell.INVISIBILITY_TEN_FEET, Spell.LIGHTNING_BOLT,
                Spell.ICE_STORM, Spell.STONESKIN, Spell.CONE_OF_COLD,
            ),
            made(Eob1Npc.KIRATH).champion.knownMageSpells,
        )
    }

    @Test
    fun `the cleric's book holds no mage spells`() {
        assertEquals(emptySet(), made(Eob1Npc.ILERIA).champion.knownMageSpells)
    }

    @Test
    fun `kind 8 is one type, the one bones are told by`() {
        val ofKind8 = generateSequence(0) { it + 1 }.map(::ItemTypeId).takeWhile { types[it] != null }
            .filter { types[it]?.extraProperties?.kind == ItemKind.BONES }
            .toList()

        assertEquals(listOf(BONES), ofKind8)
    }

    /**
     * Six piles lie on the floors. One more of their kind lies on no level at
     * all: the pattern new bones are copied from.
     */
    @Test
    fun `the bones lying about are Tod's, Anya's, Ileria's, Beohram's, Tyrra's and Kirath's`() {
        val piles = listOf(64, 338, 339, 340, 341, 342).map(::ItemIndex)
        val carrying = world.copy(
            champions = listOf(
                Champion.NOBODY.copy(
                    flags = ChampionFlags.JUST_JOINED,
                    carrying = CarrySlot.NOTHING_IN_ANY.toMutableList().also { pack ->
                        val packed = piles.dropLast(1)
                        packed.forEachIndexed { at, pile -> pack[CarrySlot.ALL_OF_THEM - packed.size + at] = pile }
                    },
                ),
            ),
            inHand = piles.last(),
        )

        assertEquals(
            piles,
            world.items.indices
                .filter { types.kindOf(world.items[it]) == ItemKind.BONES && world.items[it].level > 0 }
                .map(::ItemIndex),
        )
        assertEquals(
            listOf(Eob1Npc.TOD_UPHILL, Eob1Npc.ANYA, Eob1Npc.ILERIA, Eob1Npc.BEOHRAM, Eob1Npc.TYRRA, Eob1Npc.KIRATH),
            carrying.bonesCarried.map { assertNotNull(Eob1Npc.of(it)) },
        )
    }

    @Test
    fun `nothing but bones is taken for bones`() {
        val notBones = world.items.indices.filter { at ->
            val item = world.items[at]
            item.exists && types.kindOf(item) != ItemKind.BONES
        }
        val holder = Champion.NOBODY.copy(flags = ChampionFlags.JUST_JOINED)
        val foundInFullPacks = notBones.chunked(CarrySlot.ALL_OF_THEM).flatMap { some ->
            val pack = some.map(::ItemIndex) + List(CarrySlot.ALL_OF_THEM - some.size) { ItemIndex(ItemIndex.NOTHING) }
            world.copy(champions = listOf(holder.copy(carrying = pack))).bonesCarried
        }

        assertEquals(emptyList(), foundInFullPacks)
    }

    @Test
    fun `there is no tenth`() {
        assertNull(Eob1Npc.of(NpcId(9)))
    }

    private companion object {
        val AXE = ItemIndex(36)
        val CHAINMAIL = ItemIndex(41)
        val DWARF_HELMET = ItemIndex(43)
        val POTION = ItemIndex(48)
        val RATIONS = ItemIndex(55)
        val BONES = ItemTypeId(33)
    }
}
