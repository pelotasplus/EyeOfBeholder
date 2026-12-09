package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Where one game's spells of the same name do different things.
 *
 * @property dispelIsLaidOnOne a dispel magic ends the spells on one champion,
 *   asked for like a cure, rather than nothing of its own
 * @property burningHandsReaches the places on the square ahead a burning
 *   hands reaches, in order, for a party facing each way — see
 *   [AFanOfFlame.REACHES]
 * @property fearNeedsAHoldableKind a fear passes over anything neither hold
 *   would take
 * @property elementsAreShrugged a creature immune to fire, cold and the rest
 *   takes nothing from a spell of that kind; where not, only the weapon rules
 *   and its quickness spare it
 * @property castingRunsTheSquare every casting asks the party's own square
 *   what it makes of the spell
 * @property usingRunsTheSquareAhead using a thing from a hand asks the wall
 *   ahead what it makes of it
 * @property turnsUndeadUnbidden the dungeon levels on which a holy symbol held
 *   in hand turns the undead ahead with nobody casting anything
 */
data class SpellRules(
    val dispelIsLaidOnOne: Boolean,
    val burningHandsReaches: Map<Direction, List<SquarePlace?>>,
    val fearNeedsAHoldableKind: Boolean,
    val elementsAreShrugged: Boolean,
    val castingRunsTheSquare: Boolean,
    val usingRunsTheSquareAhead: Boolean,
    val turnsUndeadUnbidden: Set<Int>,
) {
    /** What [spell] does to the champion it is pointed at, in this game, or null for one not pointed. */
    fun laidOn(spell: Spell): LaidOnAChampion? =
        if (dispelIsLaidOnOne && spell in DISPELS) LaidOnAChampion.Dispels else spell.laidOn

    /** Whether a creature with [immunities] takes nothing from harm of these [kinds]. */
    fun shrugsOff(immunities: MonsterImmunities?, kinds: Set<HarmKind>): Boolean =
        elementsAreShrugged && immunities?.shrugsOff(kinds) == true

    companion object {
        private val DISPELS = setOf(Spell.DISPEL_MAGIC, Spell.A_CLERICS_DISPEL_MAGIC)

        /** The two near corners of the square ahead and nothing else: what stands in the middle is clear of it. */
        val EOB1 = SpellRules(
            dispelIsLaidOnOne = true,
            burningHandsReaches = mapOf(
                Direction.NORTH to listOf(SquarePlace.SOUTH_WEST, SquarePlace.SOUTH_EAST),
                Direction.EAST to listOf(SquarePlace.NORTH_WEST, SquarePlace.SOUTH_WEST),
                Direction.SOUTH to listOf(SquarePlace.NORTH_WEST, SquarePlace.NORTH_EAST),
                Direction.WEST to listOf(SquarePlace.NORTH_EAST, SquarePlace.SOUTH_EAST),
            ),
            fearNeedsAHoldableKind = true,
            elementsAreShrugged = false,
            castingRunsTheSquare = false,
            usingRunsTheSquareAhead = false,
            turnsUndeadUnbidden = setOf(2, 7),
        )

        val EOB2 = SpellRules(
            dispelIsLaidOnOne = false,
            burningHandsReaches = AFanOfFlame.REACHES,
            fearNeedsAHoldableKind = false,
            elementsAreShrugged = true,
            castingRunsTheSquare = true,
            usingRunsTheSquareAhead = true,
            turnsUndeadUnbidden = emptySet(),
        )
    }
}
