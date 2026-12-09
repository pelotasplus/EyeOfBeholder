package pl.pelotasplus.eyeofbeholder.data.model

/**
 * A monster striking back.
 *
 * The mirror of [Fighting] and a simpler thing: a monster has no weapon and no
 * strength, only what its kind is worth. It needs `1d20` at or above its own
 * to-hit number less the champion's armour, and a twenty always lands however
 * well armoured they are.
 */
class MonstersTurn(
    private val kinds: List<MonsterProperty>,
    private val dice: Dice = Dice.random,
    // What a champion carries is only perishable by its kind, so nothing is
    // ruined by a monster on a turn taken without the table that says which
    // kinds those are.
    private val itemTypes: ItemTypes? = null,
    // Shifting feet to reach the party is not walking across the floor, so a
    // monster does it whether or not the floor lets it walk. Kept apart from
    // [MonsterPathing] for that reason.
    private val stepping: MonsterStepping? = null,
    // Only a monster hunting the party ever shoots. One wandering the floor
    // does not stop and loose down a corridor however squarely it is standing
    // in one, so this is asked on the hunting turn and nowhere else.
    private val shooting: TakingAShot? = null,
    private val rules: MonsterRules = MonsterRules.EOB2,
) {

    /**
     * What the monsters did with their turn, and the world they leave behind.
     *
     * A blow that did not land is in [missed] and not in [struck]: a miss takes
     * nothing off anybody, and something that reports it as a hit for no damage
     * will sooner or later flash, sound or bleed on a swing that touched air.
     */
    data class Taken(
        val struck: List<Struck>,
        val world: GameState,
        val missed: List<MonsterSlot> = emptyList(),
        val ruined: List<Ruined> = emptyList(),
        /**
         * What the blows left behind, which is only what took hold: a throw
         * made, or a champion already in that state, leaves nothing to say.
         */
        val left: List<Left> = emptyList(),
    )

    /** Something a blow left on a champion besides the wound. */
    data class Left(val whose: PartySlot, val what: WhatABlowLeaves)

    /**
     * What the turns came to: the world afterwards, and anything that reached
     * the party without crossing the room to do it.
     *
     * [world] is what nearly every caller wants. The rest is for the attacks
     * that have no projectile behind them, and so have nothing in the air to
     * be noticed arriving.
     */
    data class Turned(
        val world: GameState,
        val blasted: List<TakingAShot.Unflown> = emptyList(),
    )

    /** One monster's blow at one champion. */
    data class Struck(
        val monster: MonsterSlot,
        val at: PartySlot,
        val damage: Damage,
        val heard: TrackIndex?,
    )

    /** Something a blow destroyed, which is gone rather than dropped. */
    data class Ruined(val whose: PartySlot, val what: ItemIndex)

    /**
     * Every monster that can reach the party starts its swing.
     *
     * Starting it is all this does. The arm goes back, and only when it has
     * come down again — [landed] — does anybody get hurt: the wind-up is the
     * warning a player reads, and a blow resolved at the moment it begins is
     * no warning at all.
     *
     * Only a monster that has been roused: the pair on level 5 stand talking
     * until somebody hits one of them, and one nobody has provoked is scenery.
     *
     * Given [walking], one that cannot reach the party comes after them, and
     * one that has not been roused takes up the hunt when it notices them.
     * Without it a monster fights only from where it was placed, which is not
     * the game but is what every scene so far was built and frozen against.
     *
     * Only the monsters of one [group] take a turn. Turns are staggered across
     * the four rather than taken together, which is what keeps a pair from
     * moving as one body — see [MonsterInstance.turnGroup]. Null is every
     * monster at once, which is only ever what a test wants.
     */
    fun begun(
        world: GameState,
        walking: MonsterPathing? = null,
        wayRound: MonsterPathing.WayRound = MonsterPathing.WayRound.RIGHT_FIRST,
        group: Int? = null,
    ): Turned {
        // One swing at a time. A blow coming down at the party holds the rest
        // of the floor still until it lands, so a second monster cannot start
        // its own swing over the top of the first — without this a pair in
        // front take turns swinging and never leave a gap to move in.
        if (world.pinnedByASwing) return Turned(world)

        // Anything that walks also notices, and whatever it was doing before it
        // is now hunting, making for the square it saw the party on. One
        // already hunting looks again, so it follows them for as long as they
        // stay in sight. What is standing by is deaf until it is hit, which is
        // the whole of level 5's encounter.
        val noticing = if (walking == null) world else world.copy(
            monsters = world.monsters.map {
                val sees = !it.stone && it.whatItDoes.noticesTheParty && it.notices(world.party)
                when {
                    !sees -> it
                    it.huntsForGood -> it.takingUpTheHunt()
                    else -> it.sawTheParty(world.party.position)
                }
            },
        )

        val taking = noticing.monsters
            .filter {
                // Stone takes no turn of any kind — not a step, not a swing,
                // not a hold running down.
                if (it.stone) return@filter false
                if (it.striking != null) return@filter false
                if (group != null && it.turnGroup != group) return@filter false

                // A held one takes its turn whatever else is true, because
                // running the hold down is what its turn is for. Without this
                // a hold laid on something that was never roused would never
                // expire.
                if (it.isHeld) return@filter true

                // Rooted, only a fight is going on at all. Once monsters walk,
                // everything with somewhere to be takes its turn.
                it.provoked || (walking != null && it.whatItDoes.wanders)
            }
            .map { it.index }

        val blasted = mutableListOf<TakingAShot.Unflown>()

        // One at a time, and read back out of the world each time: an earlier
        // monster's step may have taken the square this one was making for.
        val after = taking.fold(noticing) { world, slot ->
            world.monsters.firstOrNull { it.index == slot }
                ?.let { takenBy(world, it, walking, wayRound, blasted::add) }
                ?: world
        }

        return Turned(after, blasted)
    }

    /**
     * One monster's turn: shoot at the party, or swing at them if it is
     * already facing them, or else go to them.
     *
     * The order is the point, and it is strict — whichever of the three it
     * gets to first is the whole of its turn. Swinging is only ever at the
     * square a monster already faces, so arriving and striking are different
     * turns, except for the kinds that carry the flag for it, which land a
     * blow in the turn they moved in and so cannot be escaped by stepping
     * aside.
     */
    private fun takenBy(
        world: GameState,
        monster: MonsterInstance,
        walking: MonsterPathing?,
        wayRound: MonsterPathing.WayRound,
        blasted: (TakingAShot.Unflown) -> Unit,
    ): GameState {
        // A hold is the whole of the turn. Nothing below this happens: it
        // neither steps nor swings nor shoots, and it is not woken by being
        // stood over.
        if (monster.isHeld) return world.holding(monster.theHoldRunningDown())

        if (walking != null && !monster.provoked) {
            return wandering(world, monster, walking)
        }

        val shot = shooting?.taken(world, monster)

        // Loosing is the whole of the turn: what shoots does not also swing or
        // step.
        if (shooting != null && shot is TakingAShot.Shot.Looses) {
            val loosed = shooting.loosed(world.holding(shot.monster), shot)
            loosed.unflown?.let(blasted)
            return loosed.world
        }

        // Waiting for a shot is not spending the turn on one. All a refused
        // shot leaves behind is the waiting it did, and the monster goes on to
        // fight or to walk as it would have — otherwise anything with a bow
        // would stand still for as long as its wait ran.
        val waited = (shot as? TakingAShot.Shot.StillWaiting)?.monster
        val hunting = waited ?: monster
        val now = waited?.let { world.holding(it) } ?: world

        swungBy(now, hunting, walking)?.let { return it }

        // A fright runs down a walk at a time where it runs down at all, and
        // only here: a turn that ended
        // in a swing or a shot never got this far. The last walk of it is the
        // one the monster turns back on.
        val walker = if (hunting.afraid && rules.fearWearsOff) hunting.aWalkLessAfraid() else hunting
        val ready = if (walker === hunting) now else now.holding(walker)

        if (walker.afraid) {
            if (walking == null) return ready
            return walking.awayFrom(ready, walker, ready.party.position, wayRound).worldOr(ready)
        }

        if (walking == null) {
            // Rooted, all a monster out of reach can do is turn towards the
            // party. It reaches only the square it faces, so without this it
            // is dangerous from one side and harmless from the other three.
            return walker.facingThe(ready.party)
                ?.let { ready.monsterTurned(walker.index, it) }
                ?: ready
        }

        // Come to where the party were and found nobody: it gives up and
        // strays, which is how a party breaks off a chase. One they have hit
        // never gets this far, since it goes after them rather than a square.
        if (!walker.huntsForGood && walker.cameToNothing(ready.party)) {
            val strays = if (dice.roll(1, 2, 0) == 1) MonsterMode.STRAYING_LEFT else MonsterMode.STRAYING_RIGHT
            return ready.holding(walker.lostTheParty(strays))
        }

        val after = when (
            val went = walking.towards(ready, walker, walker.makingFor(ready.party), wayRound)
        ) {
            is MonsterStepping.Stepped.Moved -> went.world
            is MonsterStepping.Stepped.Turned -> went.world
            MonsterStepping.Stepped.Refused -> ready
        }

        if (kinds.firstOrNull { it.id == walker.type.value }?.hitsAsItMoves != true) return after

        val moved = after.monsters.firstOrNull { it.index == walker.index } ?: return after
        return swungBy(after, moved, walking) ?: after
    }

    /** The world with this monster as it now is. */
    private fun GameState.holding(monster: MonsterInstance) = copy(
        monsters = monsters.map { if (it.index == monster.index) monster else it },
    )

    /**
     * A monster going about its own business, having not noticed the party.
     *
     * There is no route: it walks straight on, and turns by a fixed amount
     * when the way shuts. The amount is the whole difference between pacing a
     * corridor and following a wall.
     */
    private fun wandering(
        world: GameState,
        monster: MonsterInstance,
        walking: MonsterPathing,
    ): GameState {
        val mode = monster.whatItDoes
        val towards = mode.straysTowards
            ?: return walking.onwards(world, monster, mode.turnsBy).worldOr(world)

        return strayingOn(world, monster, walking, towards)
    }

    /**
     * The same, but also turning off into an opening it walks past rather than
     * only when something stops it — which is the only reason two monsters
     * given the same corridor do not end up in the same place.
     *
     * The one byte it remembers is where it is in that loop: having just moved
     * forward it is worth a glance to the side, having just turned it is not.
     */
    private fun strayingOn(
        world: GameState,
        monster: MonsterInstance,
        walking: MonsterPathing,
        towards: Int,
    ): GameState {
        var after = world
        var now = monster

        if (now.straying != Straying.SETTLED) {
            if (now.straying == Straying.TURNED_AWAY) {
                after = walking.onwards(after, now, -towards).worldOr(after)
                now = after.monsters.firstOrNull { it.index == monster.index } ?: return after
            }

            val aside = now.direction.turnedBy(towards)
            val open = walking.opensOnto(after, now, aside)

            if (now.straying == Straying.TURNED_AWAY) {
                return if (open) after else after.monsterStrayed(now.index, Straying.SETTLED)
            }

            if (open) {
                return walking.turning(after, now, aside).worldOr(after)
                    .monsterStrayed(now.index, Straying.SETTLED)
            }
        }

        val ahead = now.direction.oneStepFrom(Location(now.x, now.y))
        val stepped = walking.stepping(after, now, ahead)

        return if (stepped is MonsterStepping.Stepped.Moved) {
            stepped.world.monsterStrayed(now.index, Straying.WENT_FORWARD)
        } else {
            walking.turning(after, now, now.direction.turnedBy(-towards)).worldOr(after)
                .monsterStrayed(now.index, Straying.TURNED_AWAY)
        }
    }

    /**
     * What a monster facing the party's square does about it, or null when it
     * is facing somewhere else and has walking to do.
     *
     * Facing them is not the same as touching them: an arm reaches from only
     * two corners of a square, and one standing on the wrong corner spends the
     * turn shifting its feet. Nor is every turn one it swings on — the count
     * belongs to the attack itself, so a monster that spent turns walking is
     * not owed a free blow for them.
     */
    private fun swungBy(
        world: GameState,
        monster: MonsterInstance,
        walking: MonsterPathing?,
    ): GameState? {
        if (!monster.facesTheSquareOf(world.party)) return null

        if (!monster.reaches(world.party)) {
            stepping?.let { return it.shuffleOn(world, monster) }
            return walking?.shuffling(world, monster) ?: world
        }

        val counted = monster.turnCameRound()
        val after = world.holding(counted)

        return if (counted.readyToStrike) {
            after.monstersStriking(listOf(monster.index))
        } else {
            after
        }
    }

    /**
     * What the monsters whose arms have just come down do to the party.
     *
     * Whom each reaches is worked out now rather than when the arm went back,
     * so a party who have turned on the spot are hit as they now stand.
     */
    fun landed(world: GameState, byWhom: List<MonsterSlot>): Taken {
        var after = world
        val struck = mutableListOf<Struck>()
        val missed = mutableListOf<MonsterSlot>()
        val ruined = mutableListOf<Ruined>()
        val left = mutableListOf<Left>()

        world.monsters.filter { it.index in byWhom }.forEach { monster ->
            val (stoneskinsWorn, blows) = blowsFrom(after, monster)
            after = stoneskinsWorn
            if (blows.isEmpty()) return@forEach

            if (blows.none { it.damage.landed }) {
                missed += monster.index
                return@forEach
            }

            for (blow in blows) {
                if (!blow.damage.landed) continue

                struck += blow

                // What it ruins, it ruins on the way in: a champion the same
                // blow finishes still loses it.
                ruins(after, monster, blow.at)?.let {
                    after = it.first
                    ruined += it.second
                }

                after = after.championHurt(blow.at, blow.damage)

                // Venom, a grip, stone: all three go with a blow that drew
                // blood and none of them with one that did not, and each is
                // thrown against on its own before it takes hold.
                kinds.firstOrNull { it.id == monster.type.value }
                    ?.whatItsBlowLeaves
                    .orEmpty()
                    .forEach { what ->
                        val took = after.championLeftWith(blow.at, what, dice) ?: return@forEach
                        after = took
                        left += Left(blow.at, what)
                    }
            }
        }

        return Taken(struck, after, missed, ruined, left)
    }

    /**
     * What one landed blow destroys of the champion's, and the world without
     * it, or null where nothing goes.
     *
     * Three blows in four of a monster that ruins things: the fourth spares
     * whatever it would have taken. Where it starts looking is random and it
     * takes the first perishable thing from there, so nothing about a slot
     * makes it safer than any other — a sword in the hand goes as readily as
     * one at the bottom of the pack.
     */
    private fun ruins(
        world: GameState,
        monster: MonsterInstance,
        whose: PartySlot,
    ): Pair<GameState, Ruined>? {
        val kind = kinds.firstOrNull { it.id == monster.type.value } ?: return null
        if (!kind.ruinsSomethingItHits) return null
        val types = itemTypes ?: return null
        if (dice.roll(1, IN_FOUR, 0) == IN_FOUR) return null

        val champion = world.championIn(whose) ?: return null
        val from = dice.roll(1, CarrySlot.ALL_OF_THEM, -1)

        repeat(CarrySlot.ALL_OF_THEM) { step ->
            val slot = CarrySlot((from + step) % CarrySlot.ALL_OF_THEM)
            val held = champion.carrying.getOrNull(slot.index) ?: return@repeat
            val item = world.item(held) ?: return@repeat
            if (!types.perishes(item)) return@repeat

            // Told what the champion now carry, so that armour eaten off them
            // is armour they no longer have the benefit of.
            val without = world.carrying(whose, slot, ItemIndex(ItemIndex.NOTHING), types)
            return without to Ruined(whose, held)
        }

        return null
    }

    /** Whether its arm gets to the party, which its kind's size has a say in. */
    private fun MonsterInstance.reaches(party: PartyState): Boolean {
        val size = kinds.firstOrNull { it.id == type.value }?.size ?: return false
        return canReach(party, size, rules)
    }

    /**
     * What one swing comes to: a blow at each champion it falls on, in the
     * order the monster reaches them.
     *
     * Nearly always that is one champion and the rest of the party are behind
     * a wall of their own front rank. A monster that strikes everyone it
     * reaches turns the same swing into six, each rolled to hit and rolled for
     * damage on its own, so the party's order stops protecting anybody.
     *
     * The world comes back with whatever stoneskin the landed blows wore down.
     */
    private fun blowsFrom(world: GameState, monster: MonsterInstance): Pair<GameState, List<Struck>> {
        if (!monster.reaches(world.party)) return world to emptyList()

        val kind = kinds.firstOrNull { it.id == monster.type.value } ?: return world to emptyList()
        val reached = whoItReaches(world, monster)
            .let { if (kind.strikesEveryoneItReaches) it else it.take(1) }

        var worn = world
        val struck = reached.mapIndexedNotNull { nth, whom ->
            val champion = world.championIn(whom) ?: return@mapIndexedNotNull null

            // Taken off the roll rather than added to the champion's armour,
            // which is what leaves a natural twenty landing on a blurred
            // champion the way it lands on anybody.
            val harderToSee = world.running.hindranceStriking(whom)

            var damage = 0
            repeat(kind.attacksPerRound) { attack ->
                val rolled = dice.roll(1, 20, 0)
                val roll = if (rolled == NATURALLY_ALWAYS) rolled else rolled - harderToSee
                val lands = rolled == NATURALLY_ALWAYS ||
                    roll >= kind.hitChance - world.armourClassOf(whom).value

                if (lands) {
                    kind.dmgDc.getOrNull(attack)
                        ?.let { damage += dice.roll(it.times, it.pips, it.base) }

                    // Turned aside whole, and what this swing's earlier
                    // attacks did with it.
                    val (after, turnedAside) = worn.blowTakenByStoneskin(whom)
                    worn = after
                    if (turnedAside) damage = 0
                }
            }

            Struck(
                monster = monster.index,
                at = whom,
                damage = Damage(damage),
                // One swing is one sound, however many it falls on, and it is
                // heard whether or not it connects — the one sound a monster
                // has ever been given.
                heard = TrackIndex(kind.sound1).takeIf { nth == 0 && kind.sound1 > 0 },
            )
        }

        return worn to struck
    }

    /**
     * The champions the blow can fall on, in the order this monster reaches
     * them from where it is.
     *
     * Not the ones still standing — see [Champion.canStillBeStruck]. One who
     * has already gone down is beaten on where they lie, and is passed over
     * only once there is nothing left to raise.
     *
     * Somebody hidden is mostly passed over too, and the blow goes on to
     * whoever stands behind them — so hiding the front rank moves the
     * beating rather than stopping it. Rolled once for each champion the
     * monster considers, which is why it happens here and not at the blow:
     * a monster that gets as far as swinging has already decided whom at.
     */
    private fun whoItReaches(world: GameState, monster: MonsterInstance): List<PartySlot> =
        WhoTheMonsterReaches
            .inOrder(world.party.facing, monster.direction, monster.place, dice)
            .filter { world.championIn(it)?.canStillBeStruck == true }
            .filter { world.whoAMonsterCanSee(it, dice) }

    private companion object {
        /** A twenty lands on anything, however well armoured. */
        const val NATURALLY_ALWAYS = 20

        /** How often a monster that ruins things does: three of these. */
        const val IN_FOUR = 4
    }
}

/**
 * Which champion a monster's arm comes down on, in the order it reaches them.
 *
 * Three transcribed tables, and the shape of them is: the party's facing
 * against the monster's picks one of four groups of twelve; where the monster
 * stands on its own square picks which half of that twelve; and the six that
 * are left are champion slots, nearest first.
 */
object WhoTheMonsterReaches {

    fun inOrder(
        partyFacing: Direction,
        monsterFacing: Direction,
        monsterPlace: SquarePlace,
        dice: Dice = Dice.random,
    ): List<PartySlot> {
        val group = GROUPS[partyFacing.ordinal * SIDES + monsterFacing.ordinal] * (SLOTS * 2)
        val half = if (takesTheFirstHalf(monsterFacing, monsterPlace, dice)) 0 else SLOTS

        return REACHED_IN_ORDER.subList(group + half, group + half + SLOTS).map(::PartySlot)
    }

    /**
     * Which of the two orders a monster reaches the party in.
     *
     * A corner decides it, the same way every blow, and the arm comes down
     * across the monster's body: one on the party's left reaches the right of
     * them first. That looks backwards and is not a slip — the order is data,
     * and turning it round moves which champion a cornered monster grinds down.
     * Something standing in the middle is on neither side, and it is decided
     * afresh for every blow.
     */
    private fun takesTheFirstHalf(facing: Direction, place: SquarePlace, dice: Dice): Boolean {
        if (place == SquarePlace.MIDDLE) return dice.roll(1, 2, -1) == 0
        if (!place.onTheFloor) return true
        return HALF[facing.ordinal * SIDES + place.ordinal] == 1
    }

    /**
     * Whether a monster on that corner can reach the party's square at all.
     * A separate table from [HALF], and the one that keeps something
     * tucked into a far corner out of the fight.
     */
    fun armIsLongEnough(facing: Direction, place: SquarePlace): Boolean =
        !place.onTheFloor || CAN_REACH[facing.ordinal * SIDES + place.ordinal] == 1

    /** Which corners reach, by the monster's facing. Transcribed. */
    private val CAN_REACH = listOf(
        1, 1, 0, 0,
        0, 1, 0, 1,
        0, 0, 1, 1,
        1, 0, 1, 0,
    )

    /** Which group of twelve, by the party's facing against the monster's. */
    private val GROUPS = listOf(
        2, 3, 0, 1,
        1, 2, 3, 0,
        0, 1, 2, 3,
        3, 0, 1, 2,
    )

    /** Which half of it, by the monster's facing against where it stands: 1 is the first. */
    private val HALF = listOf(
        0, 1, 0, 1,
        0, 0, 1, 1,
        1, 0, 1, 0,
        1, 1, 0, 0,
    )

    /** And the six champions of each half, in the order they are reached. */
    private val REACHED_IN_ORDER = listOf(
        1, 0, 3, 2, 5, 4, /**/ 0, 1, 2, 3, 4, 5,
        5, 3, 1, 4, 2, 0, /**/ 1, 3, 5, 0, 2, 4,
        4, 5, 2, 3, 0, 1, /**/ 5, 4, 3, 2, 1, 0,
        0, 2, 4, 1, 3, 5, /**/ 4, 2, 0, 5, 3, 1,
    )

    private const val SIDES = 4
    private const val SLOTS = 6
}
