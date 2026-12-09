package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.SpellRules
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.TurningUndead
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * In the first game nobody casts turn undead: a cleric or paladin with a holy
 * symbol in hand turns what stands ahead by themselves, on two floors only.
 *
 * The numbers to beat are the turn-undead table's row for a resistance of
 * two — 16, 13, 10, 7, 4, 0, 0, then destroyed — read at the turner's level.
 */
@Category(NeedsGameData::class)
class Eob1TurningUndeadTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources, game).loadItems().getOrThrow() }.items
    private val types = runBlocking { ItemTypesRepositoryImpl(resources, game).loadItemTypes().getOrThrow() }
    private val kinds = Eob1MonsterKinds.all

    private val skeleton = kinds.first { it.isUndead && it.tuResist == 2 }
    private val holySymbol = ItemIndex(dungeon.indexOfFirst { it.exists && types.kindOf(it) == ItemKind.HOLY_SYMBOL })

    private fun champion(characterClass: CharacterClass, level: Int, inHand: ItemIndex = holySymbol) = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(20, 20),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = characterClass,
        levels = listOf(ClassLevel(level, XpPoints(0))),
        carrying = listOf(inHand) + List(26) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    private val standingAhead = MonsterInstance(
        index = MonsterSlot(0),
        unit = 0,
        location = Location(5, 5),
        place = SquarePlace.MIDDLE,
        direction = Direction.SOUTH,
        type = MonsterTypeId(skeleton.id),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
        hitPoints = HitPoints(20, 20),
    )

    private fun facingASkeleton(vararg champions: Champion) = GameState(
        party = PartyState(Location(5, 6), Direction.NORTH),
        champions = champions.toList(),
        monsters = listOf(standingAhead),
        items = dungeon,
    )

    private fun onFloor(floor: Int, twenty: Int) =
        TurningUndead(kinds, level = floor, dice = Dice { times, pips, modifier -> if (pips == 20) twenty else times * pips + modifier })

    private fun TurningUndead.unbidden(world: GameState) = unbidden(world, SpellRules.EOB1, types)

    @Test
    fun `turn undead is not offered and comes by itself on the second floor`() {
        assertNull(SpellList.EOB1.indexOf(Spell.TURN_UNDEAD))
        assertEquals(setOf(2, 7), SpellRules.EOB1.turnsUndeadUnbidden)
        assertEquals(emptySet(), SpellRules.EOB2.turnsUndeadUnbidden)

        val came = assertNotNull(onFloor(2, twenty = 7).unbidden(facingASkeleton(champion(CharacterClass.CLERIC, 3))))

        assertEquals(PartySlot(0), came.by)
        assertTrue(came.cast.reachedAny)
        val turned = came.cast.world.monsters.single()
        assertTrue(turned.afraid)
        assertTrue(turned.askedToTurn)
    }

    @Test
    fun `a creature is tried once ever`() {
        val failed = assertNotNull(onFloor(2, twenty = 6).unbidden(facingASkeleton(champion(CharacterClass.CLERIC, 3))))
        assertFalse(failed.cast.reachedAny)
        assertTrue(failed.cast.world.monsters.single().askedToTurn)

        val again = onFloor(2, twenty = 20).unbidden(failed.cast.world)
        assertFalse(again?.cast?.reachedAny ?: false)
        assertFalse(again?.cast?.world?.monsters?.single()?.afraid ?: false)
    }

    @Test
    fun `not on the third floor`() {
        assertNull(onFloor(3, twenty = 20).unbidden(facingASkeleton(champion(CharacterClass.CLERIC, 3))))
    }

    @Test
    fun `a symbol in the pack turns nothing`() {
        val packed = champion(CharacterClass.CLERIC, 3, inHand = ItemIndex(ItemIndex.NOTHING))
            .let { it.copy(carrying = it.carrying.toMutableList().also { slots -> slots[5] = holySymbol }) }

        assertNull(onFloor(2, twenty = 20).unbidden(facingASkeleton(packed)))
    }

    @Test
    fun `a paladin turns as a cleric two levels lower, and the strongest holder turns`() {
        // a cleric of two needs ten; a paladin of six turns as a cleric of four, who needs four
        val came = assertNotNull(
            onFloor(2, twenty = 4).unbidden(
                facingASkeleton(champion(CharacterClass.CLERIC, 2), champion(CharacterClass.PALADIN, 6)),
            ),
        )

        assertEquals(PartySlot(1), came.by)
        assertTrue(came.cast.reachedAny)
    }

    @Test
    fun `a ninth-level cleric destroys it outright`() {
        val came = assertNotNull(onFloor(7, twenty = 1).unbidden(facingASkeleton(champion(CharacterClass.CLERIC, 9))))

        assertTrue(came.cast.reachedAny)
        assertTrue(came.cast.world.monsters.none { it.index == standingAhead.index && it.type == standingAhead.type })
    }
}
