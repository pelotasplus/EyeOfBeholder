package pl.pelotasplus.eyeofbeholder.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Something in flight down a corridor.
 *
 * One shape covers every way a thing comes to be flying: a trap in the wall
 * spitting a fireball, a monster loosing an arrow, a champion throwing a
 * dagger. What differs between them is who is blamed for it, which is
 * [thrownBy], and none of the flying is written twice.
 *
 * A projectile is an item like any other. It lies on the square it is passing
 * over, so a party looking down the corridor see it on the floor the way they
 * would see anything dropped there, and it stops being in flight by simply
 * being left where it landed.
 *
 * It goes into a save whole. The game keeps a shorter record and builds the
 * rest back from the kind of thing it was, which we could do too — but a
 * conjured thing's strength is the caster's and is not written on its kind, so
 * rebuilding would need that saved anyway, and would then have to agree with
 * whatever loosed it. Writing out what is actually flying is the shorter way
 * to be sure a save comes back as the room the party left.
 */
@Serializable
data class Projectile(
    /**
     * The thing itself, where there is one.
     *
     * An arrow or a thrown dagger is a real item and lands as one. A bolt a
     * trap conjures is nothing you could pick up afterwards, and has none.
     */
    val what: ItemIndex? = null,

    /**
     * What loosed it, where a launcher did rather than a hand.
     *
     * A shot is rolled against the bow and not the arrow, so the bow has to
     * travel with it: an arrow comes down on a floor long after the champion
     * who shot it has turned away, and what it does on arriving is still the
     * bow's business. A thrown dagger has none.
     */
    val shotFrom: ItemIndex? = null,

    /** The square it is over now. */
    val at: Location,

    /** And whereabouts on that square, which decides who it can hit. */
    val place: SquarePlace,

    val going: Direction,

    /**
     * How many more squares it has in it, or half squares for a spell — see
     * [countsHalfSquares].
     *
     * Twelve is the game's own number and is a long corridor, not a limit
     * anybody meets by accident. It is here so that a thing loosed down an
     * empty passage stops rather than flying to the edge of the map and back
     * on the next level.
     */
    val squaresLeft: Int = REACH,

    val thrownBy: Thrower,

    /** What it does where it arrives. */
    val harm: Harm = Harm.ofAThrownThing,

    /**
     * Ticks still to run before its next step.
     *
     * A thing in flight is not on the clock the rest of the world is: it steps
     * in its own time, and counting down to the next step is what keeps it
     * from crossing a corridor faster than the eye follows it.
     *
     * A step is half a square, not a whole one — see [A_STEP].
     */
    val untilItSteps: Int = A_STEP,

    /**
     * Whether it is still on the square it was loosed from.
     *
     * What this spares it is being asked what it has hit: a thing is not
     * thrown into the thrower, and something loosed on a square the party are
     * standing on would otherwise strike them where it lay. It is dropped the
     * moment the thing tries to leave, so it says nothing about the wall it
     * is thrown at — that stops it like any other.
     */
    val leaving: Boolean = true,

    /**
     * Which spell this is, where somebody cast one.
     *
     * A trap's bolt is nobody's spell and has none: it is conjured by the
     * level itself, which knows no spells. What this is for is the things a
     * spell is that its picture is not — the sound of the casting, and a name
     * to say it by.
     */
    val spell: MonsterSpell? = null,

    /**
     * Which of the conjured bolts this is drawn as, where it is one of them
     * rather than a thing somebody threw.
     *
     * Ignored entirely for anything with a [what]: a thrown hammer is drawn
     * as a hammer.
     */
    val looksLike: ConjuredBolt = spell?.looksLike ?: ConjuredBolt.LIKE_FIRE,

    /**
     * And in what colours it goes off, for the ones that do.
     *
     * A separate choice from [looksLike] rather than the same one twice: a
     * bolt of lightning and a storm of ice cross the view as different things
     * and burst as the same one.
     */
    val burstsLike: List<Int> = spell?.burstsLike ?: Burst.LIKE_FIRE,

    /**
     * Whether it is drawn down the middle of the view rather than over the
     * quarter it is crossing — see [MonsterSpell.downTheMiddle].
     *
     * A thing somebody threw never is: a dagger goes down the side it was
     * thrown from. A conjured one nearly always is, a trap's fireball
     * included, which is why this is what a bolt with no spell behind it
     * falls back to.
     */
    val downTheMiddle: Boolean = what == null && spell?.downTheMiddle != false,

    /**
     * The monsters already rolled against on the square it is over now.
     *
     * A thing in the air asks what it has come to on every turn of the clock,
     * because anything can walk under it between one of its own steps and the
     * next. Asking is a roll, though, and rolling twice at the same monster
     * over the same square would be two chances at it for standing still. So
     * each is asked once a square, and the list is dropped on crossing to the
     * next one.
     */
    val alreadyTried: Set<MonsterSlot> = emptySet(),

    /**
     * Whether it has already come through the party on the square it is over
     * now, for one that goes on after a hit. Like [alreadyTried], once a
     * square: a party standing under a bolt is struck by it, not by every
     * turn of the clock it spends there.
     */
    val struckTheParty: Boolean = false,
) {
    /**
     * What it has left after crossing one more square.
     *
     * [UNTIL_IT_HITS] is not a count but a standing exemption from counting,
     * and has to be left alone rather than worn down: a bolt carrying it is
     * stopped by what it meets and by nothing else. Spend it like a number
     * and a floor built to keep one going for ever — the twelfth turns a pair
     * back at every corner — quietly empties itself after a few dozen laps,
     * with nobody hit and nothing to see.
     */
    val squaresLeftAfterOneMore: Int
        get() = if (squaresLeft == UNTIL_IT_HITS) UNTIL_IT_HITS else squaresLeft - 1

    /**
     * Whether [squaresLeft] counts half squares, which anything conjured's
     * does, a trap's as much as a caster's: it is worn down by every step,
     * across a square as well as onto the next, so a spell of six goes three
     * squares where a thrown thing of six goes six.
     */
    val countsHalfSquares: Boolean get() = what == null

    /**
     * Whether it has nothing left in it. A spell takes one more step on an
     * empty count before it gives out, a thrown thing none.
     */
    val spent: Boolean get() = if (countsHalfSquares) squaresLeft < 0 else squaresLeft <= 0

    /** Who answers for the damage, which decides whether anybody aims. */
    @Serializable
    sealed interface Thrower {
        @Serializable
        @SerialName("champion")
        data class AChampion(val slot: PartySlot) : Thrower

        @Serializable
        @SerialName("monster")
        data class AMonster(val slot: MonsterSlot) : Thrower

        /**
         * The level itself: a trap, loosed by a script.
         *
         * Nobody aims a trap, so nothing rolls to hit — what it strikes, it
         * strikes. It is the only one of the three that can hit the party
         * without a monster being in the room.
         */
        @Serializable
        @SerialName("the level")
        data object TheLevel : Thrower
    }

    /**
     * What a thing in flight costs whoever it reaches.
     *
     * A thrown weapon hurts the one it hits and rolls its own damage, the way
     * it would in a hand. A burst does not: it goes off where it arrives and
     * everybody standing there takes it, each rolled for separately, and there
     * is nothing to duck behind on your own square.
     */
    @Serializable
    data class Harm(
        /** Rolled once per victim, or null to let a thrown item roll its own. */
        val dice: DamageDice? = null,

        /**
         * What the roll is multiplied by, which for a spell is the strength of
         * whoever cast it. A trap is nobody, and the game gives it a flat
         * five below the seventh floor and nine from there down.
         */
        val times: Int = 1,

        /** Whether it takes the whole square rather than one of the people on it. */
        val everybody: Boolean = false,

        /**
         * What kinds of harm it does, where it is of a kind at all. A thrown
         * rock is none of them and nothing shrugs it off.
         */
        val hurting: Set<HarmKind> = emptySet(),

        /**
         * Whether it takes the side that loosed it as well as the other.
         *
         * Nearly nothing does, and a spell that does not simply passes through
         * whoever cast it: walking into your own missile costs nothing. Two of
         * the party's own are the exception — a fireball and a bolt of
         * lightning burn the party as readily as what they were aimed at,
         * which is what makes casting one down a short corridor a mistake.
         */
        val takesEitherSide: Boolean = false,

        /**
         * Whether it goes on after finding something rather than being spent
         * on it.
         *
         * Nearly nothing does. A bolt of lightning goes the length of the
         * corridor and takes whatever else is standing in it, which is what
         * makes it worth loosing down a line of monsters rather than at the
         * front of one. Nothing is struck twice for standing still: a square
         * remembers what has already been rolled against on it.
         */
        val carriesOn: Boolean = false,

        /**
         * Whether it takes the four squares beside the one it came down on as
         * well as that one.
         *
         * One spell settles rather than stopping, and it is what makes that
         * one worth casting into a room instead of down a passage. It reaches
         * the four through whatever stands between — a wall does not keep it
         * out — and only where it found something on the square itself: one
         * that comes down on an empty square spreads nothing.
         */
        val spreads: Boolean = false,

        /**
         * Whether a spell is rolled to hit, as a thrown weapon is, by whoever
         * cast it. Nearly every spell lands on whatever it reaches; one that
         * misses flies on past it.
         */
        val aimed: Boolean = false,

        /**
         * The hold it lays on what it finds, where it holds rather than hurts.
         *
         * A spell is one or the other. One that holds rolls no damage at all,
         * so what it does to a creature is decided entirely by [AHold] and the
         * throw that creature makes — and it does nothing whatever to the
         * party, who are held by their own spells and not by this.
         */
        val holds: AHold? = null,

        /** What may be thrown against it, or nothing where none is allowed. */
        val thrownOff: SavingThrow? = null,

        /** And what making that throw is worth. */
        val aMadeThrowIsWorth: WhatAMadeThrowIsWorth = WhatAMadeThrowIsWorth.HALF_OF_IT,
    ) {
        companion object {
            /** A dart or a rock: it hurts what it hits, and rolls as itself. */
            val ofAThrownThing = Harm()

            /**
             * A trap's fireball: a die of six for each level of the thing that
             * cast it, taken by everyone on the square it bursts on.
             */
            fun ofABurst(times: Int) = Harm(
                dice = DamageDice(times = 1, pips = 6, base = 0),
                times = times,
                everybody = true,
            )

            /**
             * A monster's spell, which costs nothing yet: what each of the
             * fourteen does where it arrives is a table of its own and none of
             * it is written. Rolling a die in the meantime would be a number
             * from nowhere, so it rolls none.
             *
             * One that bursts still takes the square whole, because that is
             * what makes it go off at all rather than merely stop.
             */
            fun ofASpell(bursts: Boolean) = Harm(
                dice = DamageDice(times = 0, pips = 0, base = 0),
                everybody = bursts,
            )
        }
    }

    companion object {
        /** How many squares anything loosed will cross before it drops. */
        const val REACH = 12

        /**
         * How long a thing waits between one step and the next.
         *
         * The game moves what is in the air every three ticks, and a move
         * takes it half a square: to the far end of the one it is over, or
         * off that one and onto the near end of the next.
         */
        const val A_STEP = 3

        /** Which makes a whole square two of them. */
        const val ACROSS_A_SQUARE = A_STEP * 2

        /**
         * How far a burst carries, which is as far as the corridor goes: it is
         * stopped by hitting something rather than by tiring.
         *
         * A number in the same field rather than a flag beside it, so it is
         * only a distance where nothing is counting — see
         * [squaresLeftAfterOneMore].
         */
        const val UNTIL_IT_HITS = 255

        /**
         * What a trap counts as, having nobody behind it. The game reads its
         * own depth: five down to the sixth floor, nine below that.
         */
        fun trapStrength(level: Int) = if (level < DEEP) 5 else 9

        private const val DEEP = 7
    }
}
