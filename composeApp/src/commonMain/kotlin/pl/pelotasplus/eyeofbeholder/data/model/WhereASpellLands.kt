package pl.pelotasplus.eyeofbeholder.data.model

/**
 * What a spell does where it comes down.
 *
 * On the party's own square and nowhere else. A spell crossing the room is a
 * picture and nothing more: it does not touch what it passes over, and asking
 * it what it has hit before it arrives is asking too early.
 *
 * Whom it reaches is not the same question as whom a blow reaches. An arm
 * comes down on whoever is nearest the side it swings from; a spell starts
 * counting at a champion picked at random and works round the party from
 * there, so the front rank are no likelier to take it than the back.
 */
class WhereASpellLands(
    private val dice: Dice = Dice.random,
    // Nobody casts these, so there is no caster to ask how practised they are.
    // The floor answers instead, and answers the same thing it answers for a
    // trap: what is thrown at a party this deep is thrown by something this
    // good at it.
    private val level: Int = 1,
) {

    /** The world afterwards, and what has to be said about it. */
    data class Landed(
        val world: GameState,
        /** Whoever lost hit points, so the numbers go up on the portraits. */
        val hurt: List<PartySlot> = emptyList(),
        /** And whatever took hold, which is only what took: a save leaves nothing. */
        val left: List<Left> = emptyList(),
    )

    data class Left(val whose: PartySlot, val what: WhatABlowLeaves)

    /**
     * @param from the quarter it came down on, which is how the spells that
     *   pick one champion pick them. Ignored by the rest.
     */
    fun of(
        spell: MonsterSpell,
        world: GameState,
        from: SquarePlace = SquarePlace.MIDDLE,
    ): Landed = when (spell) {
        MonsterSpell.HOLD_PERSON, MonsterSpell.HOLD_MONSTER -> held(world)
        MonsterSpell.MONSTER_DEATH_SPELL -> struckDead(world)
        MonsterSpell.MONSTER_DISINTEGRATE -> disintegrated(world)
        MonsterSpell.MONSTER_CAUSE_CRITICAL_WOUNDS -> wounded(world)
        MonsterSpell.MONSTER_FLESH_TO_STONE -> turnedToStone(world)

        MonsterSpell.FLAME_STRIKE -> everybodyTakes(world, FLAME_STRIKE)
        MonsterSpell.MONSTER_FIREBALL -> dragonsFire(world)
        MonsterSpell.MONSTER_LESSER_FIREBALL -> everybodyTakes(world, A_LESSER_FIREBALL)

        MonsterSpell.FIREBALL, MonsterSpell.ICE_STORM -> everybodyTakes(world, A_DIE_OF_SIX, times = castAt)

        // The two that pick somebody out. A missile is the one thing in the
        // game there is no throwing off at all.
        MonsterSpell.LIGHTNING_BOLT ->
            oneOfThemTakes(world, from, A_DIE_OF_SIX, times = castAt, against = SavingThrow.A_SPELL)

        MonsterSpell.MAGIC_MISSILE ->
            oneOfThemTakes(world, from, A_MISSILE, times = missiles, against = null, stoppedBy = Spell::stopsAMagicMissile)

        // Flat: how deep the floor is changes nothing.
        MonsterSpell.A_FLAT_LIGHTNING ->
            oneOfThemTakes(world, from, A_FLAT_TWELVE, times = 1, against = SavingThrow.A_SPELL)

        else -> Landed(world)
    }

    /**
     * How practised whatever cast it is, which nothing about the monster says
     * — the floor says it, and says the same for a trap.
     */
    private val castAt get() = Projectile.trapStrength(level)

    /** And how many missiles come of that, which is one for every two levels. */
    private val missiles get() = (castAt - 1) / 2

    /**
     * A dragon's fire, which a mystic defence takes most of. The shield is
     * used up by the blast reaching anybody at all, whatever the throws.
     */
    private fun dragonsFire(world: GameState): Landed {
        if (!world.partyShielded) return everybodyTakes(world, A_DRAGONS_FIREBALL)

        val turned = everybodyTakes(world, MysticDefence.A_DRAGONS_FIREBALL_TURNED)
        if (world.champions.none { it.inTheParty }) return turned
        return turned.copy(world = turned.world.mysticDefenceSpent())
    }

    /**
     * Everybody in the party hurt, each rolled for separately and each given
     * their own throw.
     *
     * A throw made halves it rather than turning it aside, which is the whole
     * difference between this and the spells that pick somebody: there is
     * nowhere to stand on your own square that is out of the way of a burning
     * one, so the best anybody manages is to take less of it.
     *
     * Everyone counts, including whoever is already down — this is what
     * finishes off a champion lying at the party's feet.
     */
    private fun everybodyTakes(world: GameState, dealing: DamageDice, times: Int = 1): Landed {
        var after = world
        val hurt = mutableListOf<PartySlot>()

        world.champions.forEachIndexed { slot, who ->
            if (!who.inTheParty) return@forEachIndexed

            val rolled = dice.roll(dealing.times, dealing.pips, dealing.base) * times
            val taken = if (who.saves(SavingThrow.A_SPELL, dice)) rolled / 2 else rolled
            if (taken <= 0) return@forEachIndexed

            val whose = PartySlot(slot)
            after = after.championHurt(whose, Damage(taken))
            hurt += whose
        }

        return Landed(after, hurt)
    }

    /**
     * One champion hurt, chosen by the quarter the thing came down on.
     *
     * The quarter names one of the four in front. A thing arriving on the far
     * right can carry past them to the back rank instead, half the time and
     * only where somebody is standing there — which is the one way anybody at
     * the back is reached by something that picks a single champion.
     *
     * [against] is the throw they get, or none: a missile cannot be thrown off
     * at all, and is the only thing in the game that cannot. [stoppedBy] is
     * the other side of that — the one spell that stops a missile outright,
     * asked of whoever it picked rather than of the party, so standing behind
     * somebody else's shield is no shelter.
     */
    private fun oneOfThemTakes(
        world: GameState,
        from: SquarePlace,
        dealing: DamageDice,
        times: Int,
        against: SavingThrow?,
        stoppedBy: (Spell) -> Boolean = { false },
    ): Landed {
        val quarter = from.onAQuarter().asSeenFacing(world.party.facing) ?: return Landed(world)
        var slot = quarter.ordinal

        val anybodyBehind = world.champions.getOrNull(BACK_LEFT)?.inTheParty == true ||
            world.champions.getOrNull(BACK_RIGHT)?.inTheParty == true

        if (slot > FRONT_OF_THE_FOUR && anybodyBehind && dice.roll(1, 2, -1) == 1) {
            slot += BEHIND_THEM
        }

        val who = world.champions.getOrNull(slot)?.takeIf { it.inTheParty } ?: return Landed(world)

        if (world.running.over(PartySlot(slot)).any { stoppedBy(it.spell) }) return Landed(world)

        val rolled = dice.roll(dealing.times, dealing.pips, dealing.base) * times
        val taken = if (against != null && who.saves(against, dice)) rolled / 2 else rolled
        if (taken <= 0) return Landed(world)

        val whose = PartySlot(slot)
        return Landed(world.championHurt(whose, Damage(taken)), listOf(whose))
    }

    /**
     * A quarter of the party held where they stand, or as many of them as are
     * on their feet.
     *
     * The count is rolled before anybody is looked at, so a party with three
     * standing can be told to hold four and hold three.
     */
    private fun held(world: GameState): Landed {
        var after = world
        val left = mutableListOf<Left>()
        val many = dice.roll(1, HOW_MANY, 0)

        inTheOrderItFinds(world).take(many).forEach { whose ->
            after = after.championLeftWith(
                whose = whose,
                what = WhatABlowLeaves.PARALYSIS,
                dice = dice,
                against = SavingThrow.A_SPELL,
            )?.also { left += Left(whose, WhatABlowLeaves.PARALYSIS) } ?: after
        }

        return Landed(after, left = left)
    }

    /**
     * A quarter of the party killed outright, and only those with some way to
     * go: a champion of the eighth level or better is passed over, and passing
     * over one does not use up the spell's count.
     */
    private fun struckDead(world: GameState): Landed {
        var after = world
        val hurt = mutableListOf<PartySlot>()
        var many = dice.roll(1, HOW_MANY, 0)

        inTheOrderItFinds(world).forEach { whose ->
            if (many == 0) return@forEach
            val who = after.championIn(whose) ?: return@forEach
            if ((who.levels.firstOrNull()?.level ?: 1) >= TOO_SEASONED_TO_DIE) return@forEach

            after = after.championHurt(whose, ENOUGH_TO_KILL)
            hurt += whose
            many--
        }

        return Landed(after, hurt)
    }

    /**
     * The one champion it happens upon destroyed, unless they shrug it off.
     *
     * It asks only that one. A party who watch somebody go this way have no
     * reason to think the next of them was ever in danger.
     */
    private fun disintegrated(world: GameState): Landed {
        val whose = inTheOrderItFinds(world).firstOrNull() ?: return Landed(world)
        val who = world.championIn(whose) ?: return Landed(world)
        if (who.saves(SavingThrow.A_SPELL, dice)) return Landed(world)

        return Landed(world.championHurt(whose, ENOUGH_TO_KILL), listOf(whose))
    }

    /** One champion badly hurt, with nothing to be thrown against it. */
    private fun wounded(world: GameState): Landed {
        val whose = inTheOrderItFinds(world).firstOrNull() ?: return Landed(world)
        val taken = Damage(dice.roll(WOUNDS_TIMES, WOUNDS_PIPS, WOUNDS_BASE))

        return Landed(world.championHurt(whose, taken), listOf(whose))
    }

    /**
     * The first champion who fails the throw turned to stone.
     *
     * This one walks the party rather than asking a single champion, and stops
     * at the first it takes — so a party of six is not six chances to escape
     * it, only six chances for it to find somebody. Stone is on no clock and
     * no rest lifts it.
     */
    private fun turnedToStone(world: GameState): Landed {
        inTheOrderItFinds(world).forEach { whose ->
            val after = world.championLeftWith(
                whose = whose,
                what = WhatABlowLeaves.PETRIFICATION,
                dice = dice,
                against = SavingThrow.A_SPELL,
            ) ?: return@forEach

            return Landed(after, left = listOf(Left(whose, WhatABlowLeaves.PETRIFICATION)))
        }

        return Landed(world)
    }

    /**
     * The party in the order a spell finds them: from a champion picked at
     * random, round to the left, skipping whoever is past being hurt.
     */
    private fun inTheOrderItFinds(world: GameState): List<PartySlot> {
        val from = dice.roll(1, ALL_OF_THEM, -1)

        return (0 until ALL_OF_THEM)
            .map { PartySlot((from + it) % ALL_OF_THEM) }
            .filter { world.championIn(it)?.canBeHurt == true }
    }

    private companion object {
        /** How many champions there are to work round. */
        const val ALL_OF_THEM = 6

        /** How many a spell that takes several of them takes: one die of four. */
        const val HOW_MANY = 4

        /** What the death spell passes over, being no challenge to it. */
        const val TOO_SEASONED_TO_DIE = 8

        /** Three hundred, which is more than anybody has. */
        val ENOUGH_TO_KILL = Damage(300)

        const val WOUNDS_TIMES = 3
        const val WOUNDS_PIPS = 8
        const val WOUNDS_BASE = 3

        val FLAME_STRIKE = DamageDice(times = 6, pips = 8, base = 0)

        /** The heaviest thing anything throws, and only one creature has it. */
        val A_DRAGONS_FIREBALL = DamageDice(times = 12, pips = 10, base = 6)

        /** And the hell hounds', which rolls nothing: eighteen, every time. */
        val A_LESSER_FIREBALL = DamageDice(times = 0, pips = 0, base = 18)

        /** What a fireball and a bolt of lightning both roll, once per level. */
        val A_DIE_OF_SIX = DamageDice(times = 1, pips = 6, base = 0)

        /** And what one magic missile is worth, before it is counted out. */
        val A_MISSILE = DamageDice(times = 1, pips = 4, base = 1)

        val A_FLAT_TWELVE = DamageDice(times = 0, pips = 0, base = 12)

        /** The last of the four in front, and the only one carried past. */
        const val FRONT_OF_THE_FOUR = 2

        const val BEHIND_THEM = 2
        const val BACK_LEFT = 4
        const val BACK_RIGHT = 5
    }
}
