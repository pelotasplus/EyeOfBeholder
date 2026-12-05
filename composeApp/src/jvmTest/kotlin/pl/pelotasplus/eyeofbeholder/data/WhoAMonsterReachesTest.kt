package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.WhoTheMonsterReaches
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * Which of the party a monster's arm comes down on.
 *
 * A monster in a corner of its square reaches the same champion first every
 * time, across its own body. One standing in the middle
 * is on neither side, and which way it swings is decided afresh for every
 * blow.
 *
 * Getting that wrong is not subtle in play: a single large thing in a
 * doorway hits the same champion over and over until they fall, and then the
 * same next one, instead of spreading its blows across the front rank.
 */
class WhoAMonsterReachesTest {

    /** `rollDice(1, 2, -1)` comes out 0 on the low roll and 1 on the high. */
    private val swingsLeft = Dice { times, _, modifier -> times + modifier }
    private val swingsRight = Dice { times, pips, modifier -> times * pips + modifier }

    private fun reaches(place: SquarePlace, dice: Dice) = WhoTheMonsterReaches.inOrder(
        partyFacing = Direction.NORTH,
        monsterFacing = Direction.SOUTH,
        monsterPlace = place,
        dice = dice,
    )

    @Test
    fun `one in the middle swings either way`() {
        assertNotEquals(
            reaches(SquarePlace.MIDDLE, swingsLeft),
            reaches(SquarePlace.MIDDLE, swingsRight),
            "it reached the same champion whichever way the roll went",
        )
    }

    @Test
    fun `and reaches a different champion first each way`() {
        assertNotEquals(
            reaches(SquarePlace.MIDDLE, swingsLeft).first(),
            reaches(SquarePlace.MIDDLE, swingsRight).first(),
            "both rolls put the blow on the same champion",
        )
    }

    /** A monster in a corner is on that side and does not roll for it. */
    @Test
    fun `one in a corner reaches the same champion whatever it rolls`() {
        SquarePlace.entries.filter { it.onTheFloor }.forEach { corner ->
            assertEquals(
                reaches(corner, swingsLeft),
                reaches(corner, swingsRight),
                "a monster in $corner rolled for which side it was on",
            )
        }
    }

    /** Read off the game's tables, not reasoned from where the monster stands. */
    @Test
    fun `a corner reaches across the monster's body first`() {
        assertEquals(PartySlot(1), reaches(SquarePlace.SOUTH_WEST, swingsLeft).first())
        assertEquals(PartySlot(0), reaches(SquarePlace.SOUTH_EAST, swingsLeft).first())
    }

    @Test
    fun `one at the party's left side reaches the back row first from the forward corner`() {
        fun fromTheLeft(place: SquarePlace) = WhoTheMonsterReaches.inOrder(
            partyFacing = Direction.NORTH,
            monsterFacing = Direction.EAST,
            monsterPlace = place,
            dice = swingsLeft,
        )
        assertEquals(listOf(4, 2, 0, 5, 3, 1).map(::PartySlot), fromTheLeft(SquarePlace.NORTH_EAST))
        assertEquals(listOf(0, 2, 4, 1, 3, 5).map(::PartySlot), fromTheLeft(SquarePlace.SOUTH_EAST))
    }

    /** Whichever way it swings, it can still reach all six of them. */
    @Test
    fun `every champion is reachable either way`() {
        listOf(swingsLeft, swingsRight).forEach { dice ->
            assertEquals(
                6,
                reaches(SquarePlace.MIDDLE, dice).distinct().size,
                "the order it reaches them in does not name all six",
            )
        }
    }
}
