package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.BurningHands
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.HarmKind
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterImmunities
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterProperty
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSize
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import kotlin.test.Test
import kotlin.test.assertEquals

/** Burning hands: the square ahead, every creature on it, and nothing else. */
class TheBurningHandsTest {

    /**
     * Which places on the square ahead the game burns, eight bytes to a
     * facing of which the first six are read. Transcribed, so nothing here may
     * be tidied: a digit changed by eye would agree with itself and with
     * nothing else. A 5 names no place a monster can stand on.
     */
    private val asTheGameKeepsThem = listOf(
        listOf(2, 3, 4, 1, 2, 5),
        listOf(0, 2, 4, 1, 3, 5),
        listOf(0, 1, 4, 2, 3, 5),
        listOf(1, 3, 4, 0, 2, 5),
    )

    @Test
    fun `the places burned are the game's, facing each way`() {
        Direction.entries.forEach { facing ->
            val wanted = asTheGameKeepsThem[facing.ordinal]
                .filter { it != NO_PLACE }
                .map { SquarePlace.of(it) }
            assertEquals(wanted, BurningHands.REACHES[facing.ordinal], "facing $facing")
        }
    }

    private fun aMonster(slot: Int, at: Location, place: SquarePlace = SquarePlace.MIDDLE) = MonsterInstance(
        index = MonsterSlot(slot),
        unit = 1,
        location = at,
        place = place,
        direction = Direction.SOUTH,
        type = MonsterTypeId(0),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
        hitPoints = HitPoints(200, 200),
    )

    private fun world(facing: Direction, vararg monsters: MonsterInstance) = GameState(
        party = PartyState(Location(10, 10), facing),
        monsters = monsters.toList(),
    )

    private fun aKind(immunities: MonsterImmunities = MonsterImmunities(0)) = MonsterProperty(
        id = 0,
        armorClass = 9, hitChance = 13, level = 1,
        hpDcTimes = 0, hpDcPips = 0, hpDcBase = 1,
        attacksPerRound = 1, dmgDc = emptyList(),
        immunities = immunities, capsFlags = 0, typeFlags = 2, experience = 120,
        size = MonsterSize.FILLS_THE_SQUARE,
        sound1 = 0, sound2 = 0,
        numRemoteAttacks = 0, remoteWeaponChangeMode = null, numRemoteWeapons = null,
        remoteWeapons = emptyList(), tuResist = -1, dmgModifierEvade = 0,
        decorations = emptyList(),
    )

    /** Every die at its most, which makes every throw too. */
    private val atItsWorst = Dice { times, pips, modifier -> times * pips + modifier }

    /** Every die at its most but the twenty-sided one, so no throw is made. */
    private val noThrowMade = Dice { times, pips, modifier -> if (pips == 20) 1 else times * pips + modifier }

    private fun burn(world: GameState, dice: Dice, kind: MonsterProperty = aKind(), casterLevel: Int = 5) =
        BurningHands(kinds = listOf(kind), dice = dice).castBy(world, casterLevel)

    @Test
    fun `it burns for a die of three and two over per level`() {
        val struck = burn(world(Direction.NORTH, aMonster(0, Location(10, 9))), noThrowMade)

        assertEquals(200 - (3 + 2 * 5), struck.world.monsters.single().hitPoints?.current)
    }

    @Test
    fun `a throw against a spell halves it`() {
        val struck = burn(world(Direction.NORTH, aMonster(0, Location(10, 9))), atItsWorst)

        assertEquals(200 - (3 + 2 * 5) / 2, struck.world.monsters.single().hitPoints?.current)
    }

    @Test
    fun `only the square ahead is burned`() {
        val struck = burn(
            world(
                Direction.EAST,
                aMonster(0, Location(11, 10)),
                aMonster(1, Location(12, 10)),
                aMonster(2, Location(10, 9)),
            ),
            noThrowMade,
        )

        assertEquals(listOf(MonsterSlot(0)), struck.burned)
    }

    @Test
    fun `facing north, the far left is missed and the near left burned twice`() {
        val ahead = Location(10, 9)
        val struck = burn(
            world(
                Direction.NORTH,
                aMonster(0, ahead, SquarePlace.NORTH_WEST),
                aMonster(1, ahead, SquarePlace.SOUTH_WEST),
            ),
            noThrowMade,
        )

        val left = struck.world.monsters.associate { it.index to it.hitPoints?.current }
        assertEquals(200, left[MonsterSlot(0)])
        assertEquals(200 - 2 * (3 + 2 * 5), left[MonsterSlot(1)])
    }

    @Test
    fun `a creature that shrugs fire off takes none of it`() {
        val immune = MonsterImmunities(HarmKind.FIRE.asACreatureTurnsItAside ?: 0)
        val struck = burn(world(Direction.NORTH, aMonster(0, Location(10, 9))), noThrowMade, aKind(immune))

        assertEquals(200, struck.world.monsters.single().hitPoints?.current)
    }

    private companion object {
        const val NO_PLACE = 5
    }
}
