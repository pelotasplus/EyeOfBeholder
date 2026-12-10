package pl.pelotasplus.eyeofbeholder.data.model

import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace.NORTH_EAST
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace.NORTH_WEST
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace.SOUTH_EAST
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace.SOUTH_WEST

/**
 * Where the two games treat their monsters differently. Each field is one
 * rule, and its value for a game is what that game does.
 *
 * @property recoloursBySlot whether a monster is drawn in one of its sheet's
 *   recolourings, picked by its slot; otherwise every monster wears the
 *   sheet's own colours.
 * @property mediumStandsLower how far down a medium monster seen face-on is
 *   drawn, by how many steps it is shrunk. Null where medium monsters stand
 *   two to a square and are drawn as a pair instead.
 * @property evenColumnsOnly whether a monster's left edge is drawn on an
 *   even column only.
 * @property turnsToAPartyBeside whether a walk ends only at the party: with
 *   them on the square straight along its way it turns a quarter towards
 *   them, and steps onto anywhere else it is going. Otherwise a walk ends
 *   beside wherever it was going, facing it at once, and a square off its
 *   shoulder is sidled onto.
 * @property fearWearsOff whether a frightened monster gets over it after
 *   so many walks; otherwise it runs for good.
 * @property onlySmallShare whether a square with anything on it is closed to
 *   all but the small ones; otherwise two medium ones may pair up too.
 * @property cornersFacing which corner of a crowded square a small monster
 *   takes, by the way it faces, best first.
 * @property bigOnesReachFromAnyCorner whether anything bigger than the small
 *   ones reaches the party from any corner of its square; otherwise it must
 *   stand in the middle or on the side it faces, as the small ones must.
 * @property toHitSteps how a champion's chance of hitting a monster improves
 *   with level, by class. Transcribed data: the first game's fighter gains
 *   two points every three levels and its cleric one a level, which reads
 *   backwards and is not.
 * @property enchantmentAimsOnlyFor the item types whose enchantment counts
 *   towards hitting; null where every weapon's does.
 * @property weaponDropsOneTimeIn the odds a slain monster leaves the weapon it
 *   might carry; what it always carries it always leaves.
 * @property peaceful the kinds whose waiting camps a level's script watches,
 *   and the global flags it watches them with.
 * @property spawnMindsTheParty whether a script's monster is refused the
 *   square the party stand on.
 * @property spawnShares whether a script's monster joins others on a square
 *   with room beside them; otherwise any monster there refuses it, so a
 *   script asking for four on one square gets the first.
 * @property spawnEvicts whether a script's monster on a full floor takes the
 *   place of one far off; otherwise it is not made.
 * @property cullsWhenFull whether a floor with no slot free after its step
 *   script runs kills the first monster more than three squares off, paid
 *   for and searched as if the party had.
 * @property shotReadiness how long a monster that may shoot waits between shots.
 * @property killingItWinsTheGame the kind whose death, however it comes, is
 *   the end of the game; null where the game is won some other way.
 */
data class MonsterRules(
    val recoloursBySlot: Boolean,
    val mediumStandsLower: List<Int>?,
    val evenColumnsOnly: Boolean,
    val turnsToAPartyBeside: Boolean,
    val fearWearsOff: Boolean,
    val onlySmallShare: Boolean,
    val cornersFacing: List<List<SquarePlace>>,
    val bigOnesReachFromAnyCorner: Boolean,
    val toHitSteps: Map<ToHitProgression, ToHitSteps>,
    val enchantmentAimsOnlyFor: Set<ItemTypeId>?,
    val weaponDropsOneTimeIn: Int,
    val peaceful: Map<MonsterTypeId, PeacefulCamp>,
    val spawnMindsTheParty: Boolean,
    val spawnShares: Boolean,
    val spawnEvicts: Boolean,
    val cullsWhenFull: Boolean,
    val shotReadiness: ShotReadiness,
    val killingItWinsTheGame: MonsterTypeId?,
) {
    /**
     * The global flags a level reads about one kind's waiting camp: [killed]
     * when the first blow struck at it killed, [turned] when it only roused
     * them.
     */
    data class PeacefulCamp(val killed: FlagBit, val turned: FlagBit)

    /** When a monster that may shoot is ready to, counted in its chances. */
    sealed interface ShotReadiness {
        /** The wait a monster starts with as it is placed. */
        fun firstWait(dice: Dice): Int

        fun ready(waited: Int, dice: Dice): Boolean

        /** A die of three raced against how long it has waited. */
        data object RaceAD3 : ShotReadiness {
            override fun firstWait(dice: Dice) = dice.roll(1, 3, 0)
            override fun ready(waited: Int, dice: Dice) = dice.roll(1, 3, 0) <= waited
        }

        /** Every so many chances and no sooner; a monster just placed is ready at once. */
        data class EveryNth(val waits: Int) : ShotReadiness {
            override fun firstWait(dice: Dice) = waits
            override fun ready(waited: Int, dice: Dice) = waited >= waits
        }
    }

    /** What [weapon]'s enchantment adds to the roll to hit. */
    fun aimGivenBy(weapon: Item?): Int =
        weapon?.takeIf { enchantmentAimsOnlyFor?.contains(it.type) != false }?.value ?: 0

    companion object {
        val EOB1 = MonsterRules(
            recoloursBySlot = false,
            mediumStandsLower = listOf(20, 12, 4),
            evenColumnsOnly = true,
            turnsToAPartyBeside = true,
            fearWearsOff = false,
            onlySmallShare = true,
            cornersFacing = cornersFacing(west = listOf(SOUTH_EAST, NORTH_EAST, SOUTH_WEST, NORTH_WEST)),
            bigOnesReachFromAnyCorner = false,
            toHitSteps = mapOf(
                ToHitProgression.AS_A_FIGHTER to ToHitSteps(everyLevels = 3, byPoints = 2),
                ToHitProgression.AS_A_MAGE to ToHitSteps(everyLevels = 2, byPoints = 1),
                ToHitProgression.AS_A_CLERIC to ToHitSteps(everyLevels = 1, byPoints = 1),
                ToHitProgression.AS_A_THIEF to ToHitSteps(everyLevels = 3, byPoints = 1),
            ),
            enchantmentAimsOnlyFor = setOf(ItemTypeId(1), ItemTypeId(2), ItemTypeId(3)),
            weaponDropsOneTimeIn = 2,
            peaceful = mapOf(
                MonsterTypeId(7) to PeacefulCamp(killed = FlagBit(2), turned = FlagBit(18)),
                MonsterTypeId(12) to PeacefulCamp(killed = FlagBit(11), turned = FlagBit(27)),
            ),
            spawnMindsTheParty = false,
            spawnShares = false,
            spawnEvicts = false,
            cullsWhenFull = true,
            shotReadiness = ShotReadiness.EveryNth(waits = 5),
            killingItWinsTheGame = MonsterTypeId(21),
        )
        val EOB2 = MonsterRules(
            recoloursBySlot = true,
            mediumStandsLower = null,
            evenColumnsOnly = false,
            turnsToAPartyBeside = false,
            fearWearsOff = true,
            onlySmallShare = false,
            cornersFacing = cornersFacing(west = listOf(NORTH_WEST, SOUTH_WEST, NORTH_EAST, SOUTH_EAST)),
            bigOnesReachFromAnyCorner = true,
            toHitSteps = mapOf(
                ToHitProgression.AS_A_FIGHTER to ToHitSteps(everyLevels = 1, byPoints = 1),
                ToHitProgression.AS_A_MAGE to ToHitSteps(everyLevels = 3, byPoints = 1),
                ToHitProgression.AS_A_CLERIC to ToHitSteps(everyLevels = 3, byPoints = 2),
                ToHitProgression.AS_A_THIEF to ToHitSteps(everyLevels = 2, byPoints = 1),
            ),
            enchantmentAimsOnlyFor = null,
            weaponDropsOneTimeIn = 10,
            peaceful = emptyMap(),
            spawnMindsTheParty = true,
            spawnShares = true,
            spawnEvicts = true,
            cullsWhenFull = false,
            shotReadiness = ShotReadiness.RaceAD3,
            killingItWinsTheGame = null,
        )

        /**
         * Transcribed data, by facing in [Direction]'s order. The first two of
         * a row are the corners an arm reaches from, so one squeezing onto an
         * occupied square still ends up able to fight if there is any way to —
         * except facing west in the first game, which shares east's row and
         * puts it at the back.
         */
        private fun cornersFacing(west: List<SquarePlace>) = listOf(
            listOf(NORTH_WEST, NORTH_EAST, SOUTH_WEST, SOUTH_EAST),
            listOf(NORTH_EAST, SOUTH_EAST, NORTH_WEST, SOUTH_WEST),
            listOf(SOUTH_WEST, SOUTH_EAST, NORTH_WEST, NORTH_EAST),
            west,
        )
    }
}
