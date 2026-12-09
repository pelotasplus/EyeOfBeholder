package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HandUse
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.Potion
import pl.pelotasplus.eyeofbeholder.data.model.Scribing
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.WandCasts
import pl.pelotasplus.eyeofbeholder.data.model.WhatCastingCosts
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.model.pushedBack
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the first game's scrolls, wands and potions do, as its own numbers say. */
@Category(NeedsGameData::class)
class Eob1ItemsThatCastTest {

    private val game = GameTitle.EOB1
    private val list = SpellList.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val definitions = runBlocking { ItemsRepositoryImpl(resources, game).loadItems().getOrThrow() }
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
    )
    private val levelOne = runBlocking { infs.loadInf("LEVEL1.INF").getOrThrow() }.subLevels.single()

    private fun anItem(type: Int, value: Int): Item =
        definitions.items.first { it.exists && it.type == ItemTypeId(type) && it.value == value }

    @Test
    fun `a cleric scroll casts the cleric spell`() {
        val scroll = anItem(type = 35, value = 2)

        assertEquals(HandUse.Cast(Spell.CURE_LIGHT_WOUNDS), types.whatAHandDoesWith(scroll, list))
        assertEquals(
            "Cleric Scroll of cure light wounds",
            definitions.names.of(scroll, types, evenIfUnknown = true),
        )
    }

    @Test
    fun `a mage scroll casts by the first game's number`() {
        val scroll = anItem(type = 34, value = 6)

        assertEquals(HandUse.Cast(Spell.SHIELD), types.whatAHandDoesWith(scroll, list))
        assertEquals("Mage Scroll of shield", definitions.names.of(scroll, types, evenIfUnknown = true))
    }

    @Test
    fun `scribing offers a scroll as the spell it is`() {
        val party = eob1StartingParty(definitions.items, types)
        val laurann = PartySlot(3)
        val scroll = party.items.indexOfFirst { it.exists && it.type == ItemTypeId(34) && it.value == 6 }
        val world = GameState(
            party = PartyState(game.startingAt, game.startingFacing),
            champions = party.champions.mapIndexed { slot, it ->
                if (slot == laurann.index) it.copy(knownMageSpells = it.knownMageSpells - Spell.SHIELD) else it
            },
            items = party.items,
        ).carrying(laurann, CarrySlot(IN_THE_PACK), ItemIndex(scroll))

        val scrolls = Scribing.scrollsIn(world, types, list)

        assertEquals(laurann, scrolls.single { it.spell == Spell.SHIELD }.carriedBy)
        assertTrue(Scribing.offeredTo(world.champions[laurann.index], scrolls).any { it.spell == Spell.SHIELD })
    }

    @Test
    fun `the first game's wands`() {
        assertEquals(WandCasts.Nothing, list.wands[0])
        assertEquals(WandCasts.ASpell(Spell.LIGHTNING_BOLT), list.wands[1])
        assertEquals(WandCasts.ASpell(Spell.CONE_OF_COLD), list.wands[2])
        assertEquals(WandCasts.ASpell(Spell.CURE_SERIOUS_WOUNDS), list.wands[3])
        assertEquals(WandCasts.ASpell(Spell.FIREBALL), list.wands[4])
        assertEquals(WandCasts.PushesBack, list.wands[5])
        assertEquals(WandCasts.ASpell(Spell.MAGIC_MISSILE), list.wands[6])
    }

    @Test
    fun `the wand of Silvias is waved to push back`() {
        val silvias = definitions.items.first { it.exists && types.kindOf(it) == ItemKind.WAND && it.value == 5 }

        assertEquals(HandUse.PushBack, types.whatAHandDoesWith(silvias, list))
    }

    @Test
    fun `Silvias pushes the monsters on the square ahead back one square, and spends no charge`() {
        val (at, way) = aLine { it == Maz.WallType.NoWall }
        val ahead = way.oneStepFrom(at)
        val world = facing(at, way, aKoboldOn(ahead))

        val after = assertNotNull(world.pushedBack(level = 1, subLevel = levelOne))

        assertEquals(way.oneStepFrom(ahead), after.monsters.single().location)
        assertEquals(world.items, after.items)
    }

    @Test
    fun `Silvias does nothing against a wall`() {
        val (at, way) = aLine { it is Maz.WallType.FixedWall }
        val world = facing(at, way, aKoboldOn(way.oneStepFrom(at)))

        assertNull(world.pushedBack(level = 1, subLevel = levelOne))
    }

    @Test
    fun `Silvias does nothing with nothing ahead`() {
        val (at, way) = aLine { it == Maz.WallType.NoWall }

        assertNull(facing(at, way, monster = null).pushedBack(level = 1, subLevel = levelOne))
    }

    @Test
    fun `an EoB1 potion is one past the second game's`() {
        val dwarven = definitions.items[52]

        assertEquals("Dwarven Healing Potion", definitions.names.of(dwarven, types, evenIfUnknown = true))
        assertEquals(Potion.CURE_POISON, list.potionOf(dwarven.value))
        assertEquals(Potion.GIANT_STRENGTH, list.potionOf(1))
        assertNull(list.potionOf(0))
    }

    @Test
    fun `only type-48 wands spend charges`() {
        val wand = definitions.items.first { it.exists && types.kindOf(it) == ItemKind.WAND && it.value == 1 }

        assertEquals(WhatCastingCosts.OneCharge, types.whatCastingCosts(wand.copy(type = ItemTypeId(48)), list))
        assertEquals(WhatCastingCosts.Nothing, types.whatCastingCosts(wand.copy(type = ItemTypeId(62)), list))
        assertEquals(
            WhatCastingCosts.OneCharge,
            types.whatCastingCosts(wand.copy(type = ItemTypeId(62)), SpellList.EOB2),
        )
    }

    @Test
    fun `an EoB1 enchanted weapon carries its number after its name`() {
        val sword = definitions.items.first {
            it.level > 0 && types.kindOf(it) == ItemKind.SWUNG_BY_HAND && definitions.names[it.nameIdentified].isEmpty()
        }
        val looksLike = definitions.names[sword.nameUnidentified]

        assertEquals("$looksLike +2", definitions.names.of(sword.copy(value = 2), types, evenIfUnknown = true))
        assertEquals(
            "Cursed $looksLike -1",
            definitions.names.of(sword.copy(value = -1), types, evenIfUnknown = true),
        )
    }

    @Test
    fun `a wand that casts no spell spends no charge`() {
        val wand = definitions.items.first { it.exists && types.kindOf(it) == ItemKind.WAND }
            .copy(type = ItemTypeId(48))

        assertEquals(WhatCastingCosts.Nothing, types.whatCastingCosts(wand.copy(value = 5), list))
        assertEquals(WhatCastingCosts.Nothing, types.whatCastingCosts(wand.copy(value = 0), list))
    }

    /**
     * A square of level one and a way to face from it, with the square ahead
     * open and the side of the square beyond it facing back answering [beyond].
     */
    private fun aLine(beyond: (Maz.WallType) -> Boolean): Pair<Location, Direction> {
        val world = GameState(party = PartyState(Location(1, 1), Direction.NORTH), mazes = mapOf(1 to levelOne.maz))
        return (0 until 32).flatMap { y -> (0 until 32).map { x -> Location(x, y) } }.firstNotNullOf { at ->
            Direction.entries.firstOrNull { way ->
                val ahead = way.oneStepFrom(at)
                val beyondThat = way.oneStepFrom(ahead)
                beyondThat.x in 0 until 32 && beyondThat.y in 0 until 32 &&
                    world.wall(1, ahead, way.wallSideFacingBack) == Maz.WallType.NoWall &&
                    beyond(world.wall(1, beyondThat, way.wallSideFacingBack))
            }?.let { at to it }
        }
    }

    private fun aKoboldOn(at: Location) = GameState(party = PartyState(Location(1, 1), Direction.NORTH))
        .arrivingAt(level = 1, places = runBlocking { infs.loadInf("LEVEL1.INF").getOrThrow() }.monsterInstances,
            maz = levelOne.maz, kinds = Eob1MonsterKinds.all)
        .monsters.first { it.type == MonsterTypeId(KOBOLD) }
        .copy(location = at, place = SquarePlace.MIDDLE)

    private fun facing(at: Location, way: Direction, monster: MonsterInstance?) = GameState(
        party = PartyState(at, way),
        mazes = mapOf(1 to levelOne.maz),
        monsters = listOfNotNull(monster),
        items = definitions.items,
    )

    private companion object {
        const val IN_THE_PACK = 10
        const val KOBOLD = 0
    }
}
