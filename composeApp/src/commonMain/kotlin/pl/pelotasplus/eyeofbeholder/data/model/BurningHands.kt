package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Burning hands: a sheet of flame over the square in front of the party.
 *
 * Nothing flies and nothing rolls to hit. Every creature standing on that
 * square is burned for a die of three and two over for each of the caster's
 * levels, halved for one that makes its throw against a spell. One quick
 * enough is out of the way of it, and one that shrugs off magic or fire takes
 * none. The square is the one ahead whatever lies between, as a cone of cold's
 * are: the flame is laid over the map rather than travelling across it.
 */
class BurningHands(
    private val kinds: List<MonsterProperty>,
    private val dice: Dice = Dice.random,
    // Where a slain monster's belongings land.
    private val level: Int = 0,
) {
    data class Struck(
        val world: GameState,
        val burned: List<MonsterSlot> = emptyList(),
    )

    fun castBy(world: GameState, casterLevel: Int): Struck {
        val ahead = world.party.facing.oneStepFrom(world.party.position)
        val there = world.monsters.filter { it.x == ahead.x && it.y == ahead.y }

        val burned = REACHES[world.party.facing.ordinal].mapNotNull { place ->
            there.firstOrNull { it.place == place }
        }

        return burned.fold(Struck(world)) { struck, monster ->
            // A creature already killed by an earlier sheet is not burned again.
            val target = struck.world.monsters.firstOrNull { it.index == monster.index }
                ?: return@fold struck
            Struck(hurt(struck.world.rousedBy(target.index), target, dealtTo(target, casterLevel)), struck.burned + target.index)
        }
    }

    private fun dealtTo(target: MonsterInstance, casterLevel: Int): Damage {
        val kind = kinds.firstOrNull { it.id == target.type.value }
        if (kind?.immunities?.shrugsOff(HURTS_BY) == true) return Damage(0)

        var points = dice.roll(1, DIE, casterLevel * PER_LEVEL).coerceAtLeast(0)
        if (kind == null) return Damage(points)

        if (kind.saves(SavingThrow.A_SPELL, dice)) points /= 2
        val dealt = kind.immunities.softened(Damage(points), DealtBy.Magic)
        return if (dice.roll(1, 100, 0) < kind.dmgModifierEvade) Damage(0) else dealt
    }

    private fun hurt(world: GameState, target: MonsterInstance, dealt: Damage): GameState {
        if (dealt.points <= 0) return world
        val after = world.monsterHurt(target.index, dealt, kinds, null, dice)
        val left = after.monsters.firstOrNull { it.index == target.index }
        val killed = left == null || left.type != target.type
        return if (killed) after.paidForAndSearched(target, kinds, level, dice) else after
    }

    companion object {
        /** Fire, and magic as every spell is. Anything immune to either takes none. */
        val HURTS_BY = setOf(HarmKind.MAGIC, HarmKind.FIRE)

        private const val DIE = 3
        private const val PER_LEVEL = 2

        /**
         * Which places on the square ahead are burned, in order, for each way
         * the party can face. This is data and cannot be reasoned out: facing
         * north it misses the far left corner and burns the near left twice,
         * where the other three facings burn all five places once. That is
         * deliberate — "tidying" north into the others' shape changes the
         * spell. `TheBurningHandsTest` holds every row to the game's.
         */
        val REACHES: List<List<SquarePlace>> = listOf(
            listOf(SquarePlace.SOUTH_WEST, SquarePlace.SOUTH_EAST, SquarePlace.MIDDLE, SquarePlace.NORTH_EAST, SquarePlace.SOUTH_WEST),
            listOf(SquarePlace.NORTH_WEST, SquarePlace.SOUTH_WEST, SquarePlace.MIDDLE, SquarePlace.NORTH_EAST, SquarePlace.SOUTH_EAST),
            listOf(SquarePlace.NORTH_WEST, SquarePlace.NORTH_EAST, SquarePlace.MIDDLE, SquarePlace.SOUTH_WEST, SquarePlace.SOUTH_EAST),
            listOf(SquarePlace.NORTH_EAST, SquarePlace.SOUTH_EAST, SquarePlace.MIDDLE, SquarePlace.NORTH_WEST, SquarePlace.SOUTH_WEST),
        )
    }
}
