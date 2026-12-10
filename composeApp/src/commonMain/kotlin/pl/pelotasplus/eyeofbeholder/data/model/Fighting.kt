package pl.pelotasplus.eyeofbeholder.data.model

/**
 * Striking with what is in a hand.
 *
 * Holds the three things a blow needs that the world does not carry: what each
 * kind of item is, what each species of monster is, and where the luck comes
 * from.
 *
 * @property kinds the sublevel's species, which say how well armoured each is
 *   and how big — a weapon rolls different dice against something bigger than
 *   a champion.
 * @property wallsThatGiveWay the sublevel's webs, which a blow takes down when
 *   there is nothing standing in front of them to hit instead.
 */
class Fighting(
    private val itemTypes: ItemTypes,
    private val kinds: List<MonsterProperty>,
    private val dice: Dice = Dice.random,
    // Where a slain monster's belongings land, on the level they land on.
    private val level: Int = 0,
    private val wallsThatGiveWay: Set<WallByte> = emptySet(),
    private val rules: MonsterRules = MonsterRules.EOB2,
    private val spellRules: SpellRules = SpellRules.EOB2,
) {

    /** A blow, and the world it leaves behind. */
    data class Struck(val blow: Blow, val world: GameState)

    /**
     * [whose] swings what is in [hand] at whatever is on the square in front
     * of the party.
     *
     * The square is the one ahead whether or not the party could walk onto it:
     * a monster in a doorway is struck through the doorway, and so is one
     * behind a grating.
     */
    fun strike(world: GameState, whose: PartySlot, hand: CarrySlot): Struck {
        if (world.isRecovering(whose, hand)) return Struck(Blow.StillRecovering, world)

        val blow = blowStruck(world, whose, hand)
        val came = WhatTheBlowCameTo.of(blow)

        // The arm is committed the moment it goes back, so the wait is paid
        // whether or not it found anything — swinging at thin air is how the
        // party would otherwise get a free look at what is round the corner.
        // An arm that never went costs the shorter wait, being only the time
        // the slot spends saying so.
        var after = world
        if (came != null) after = after.handSwung(whose, hand, came)

        // Swinging rouses whatever was swung at whether or not it connects,
        // and a miss is as much an answer to a greeting as a hit.
        when (blow) {
            is Blow.Hit -> {
                val struck = world.monsters.firstOrNull { it.index == blow.monster }
                after = after.rousedBy(blow.monster)
                    .monsterHurt(blow.monster, blow.damage, kinds, itemTypes, dice)

                // A charge goes into the first blow that does harm, and one
                // of the three hands it back: what the blow cost goes to
                // whoever struck, over their own maximum and all.
                world.running.chargeOn(whose, hand)?.let { charge ->
                    if (charge.givesWhatItTakes) after = after.championGiven(whose, blow.damage)
                    after = after.copy(running = after.running.chargeSpent(whose, hand))
                }

                // Gone from the list, or still standing there as something
                // else. The one creature that comes back from a killing blow
                // is paid for and searched all the same: what fell is the form
                // it was, whatever took its place.
                val left = after.monsters.firstOrNull { it.index == blow.monster }
                val killed = struck != null && (left == null || left.type != struck.type)
                if (killed) after = after.paidForAndSearched(struck)
                after = after.peaceBroken(world, blow.monster, rules.peaceful)
            }

            is Blow.Shattered -> {
                val broken = world.monsters.firstOrNull { it.index == blow.monster }
                after = after.monsterShattered(blow.monster)
                if (broken != null) after = after.paidForAndSearched(broken)
            }

            is Blow.Missed -> after = after.rousedBy(blow.monster).peaceBroken(world, blow.monster, rules.peaceful)

            is Blow.CutDown ->
                after = after.websCutOn(level, aheadOf(world), wallsThatGiveWay)

            else -> Unit
        }

        return Struck(blow, after)
    }

    private fun blowStruck(world: GameState, whose: PartySlot, hand: CarrySlot): Blow {
        if (!whose.inTheFrontRank) return Blow.OutOfReach

        val champion = world.championIn(whose) ?: return Blow.Nothing

        // Somebody down, or held where they stand, does not swing. Their slots
        // are drawn barred over to say so, and this is the same answer to
        // anything that asks them anyway — a click on the bars, or a key that
        // sets the whole front rank going.
        if (!champion.canAct) return Blow.Unable

        // A hand swings a weapon, or nothing at all. Anything else in it is
        // held rather than wielded, and asking it to strike is asking the
        // wrong question of it — before this, a shield rolled its own dice and
        // a set of lock picks hit for whatever the table said they were worth.
        //
        // This sits here rather than beside the click that starts a swing
        // because there is more than one such click, and the key that sets the
        // whole front rank going was not asking.
        val inHand = world.item(champion.holding(hand))
        if (inHand != null && !itemTypes.isSwungByHand(inHand)) return Blow.NotAWeapon

        // A web is swung at only when nothing is standing in front of it. The
        // blow takes it down without a roll — it is cut, not fought.
        val target = world.theMonsterNearestAhead(whose)
            ?: return if (facingAWallThatGivesWay(world)) {
                Blow.CutDown(edged = itemTypes.isEdged(inHand))
            } else {
                Blow.Nothing
            }

        // Stone is not fought. Whatever lands on it breaks it, so there is
        // nothing to roll for and no weapon it is too good for.
        if (target.stone) return Blow.Shattered(target.index)

        val kind = kinds.firstOrNull { it.id == target.type.value }

        val weapon = world.item(champion.holding(hand))

        // Some things are reached only by a weapon of a certain quality, and
        // that is settled before the die rather than by it: no roll can land a
        // plain blade on one, however long the party keep swinging. It is
        // reported as an ordinary miss and not as a refusal — the party are
        // never told the weapon is the problem, and working that out is the
        // point of it.
        if (kind != null && !kind.immunities.canBeHitBy(weapon?.value ?: 0)) {
            return Blow.Missed(target.index)
        }

        // What a spell on them is worth counts with strength and the weapon's
        // own enchantment rather than against the die, so it helps a champion
        // who needed a twenty as much as one who needed a two.
        val bonus = champion.abilities.strengthToHitBonus +
            rules.aimGivenBy(weapon) +
            world.running.helpStriking(whose)

        val needed = champion.needsToHit(kind?.armorClass ?: 0, rules) - bonus

        if (dice.roll(1, 20, 0).coerceIn(1, 20) < needed) return Blow.Missed(target.index)

        val charge = world.running.chargeOn(whose, hand) ?: return Blow.Hit(
            target.index,
            damageOf(weapon, champion, kind),
        )

        // A charged blow that does nothing is reported as the miss it comes to,
        // and keeps the charge for the next one.
        val charged = damageOf(charge, champion, kind)
        return if (charged.points > 0) Blow.Hit(target.index, charged) else Blow.Missed(target.index)
    }

    /**
     * A charged hand strikes for its charge, strength counted as for any blow
     * and softened as a plain weapon is. Landing is not the end of it: a
     * creature quick enough is out of the way of the charge itself, and takes
     * none of it though the blow found it.
     */
    private fun damageOf(charge: ChargedHand, champion: Champion, kind: MonsterProperty?): Damage {
        val rolled = charge.strikesFor.let { dice.roll(it.times, it.pips, it.base) }
        val dealt = Damage((rolled + champion.abilities.strengthDamageBonus).coerceAtLeast(0))
        val softened = kind?.immunities
            ?.softened(dealt, DealtBy.AWeapon(enchantment = 0, edged = false))
            ?: dealt

        // A charge is magic, and only magic. A creature that shrugs magic off
        // takes nothing from one; a creature that shrugs off fire takes a
        // flame blade in full, which reads like an oversight and is not —
        // what a spell looks like is not what a blow from it is made of, and
        // a kind of harm only reaches a creature from a spell that flies.
        if (spellRules.shrugsOff(kind?.immunities, setOf(HarmKind.MAGIC))) return Damage(0)

        if (kind != null && dice.roll(1, 100, 0) < kind.dmgModifierEvade) return Damage(0)
        return softened
    }

    /**
     * A weapon rolls its own dice; a bare hand rolls 1d2. Either way strength
     * is added and the whole thing is floored at nothing, so a weak champion
     * with a small knife does no healing.
     */
    private fun damageOf(weapon: Item?, champion: Champion, kind: MonsterProperty?): Damage {
        val rolled = weapon?.let { itemTypes[it.type]?.damageAgainst(kind, dice) }
            ?: dice.roll(1, 2, 0)

        val plus = weapon?.value ?: 0
        val dealt = Damage((rolled + champion.abilities.strengthDamageBonus + plus).coerceAtLeast(0))
        return kind?.immunities
            ?.softened(dealt, DealtBy.AWeapon(enchantment = plus, edged = itemTypes.isEdged(weapon)))
            ?: dealt
    }

    /** The square the party are looking at, which is the one a blow reaches. */
    private fun aheadOf(world: GameState): Location {
        val (dx, dy) = world.party.facing.transformCoordinates(0, -1)
        return Location(world.party.position.x + dx, world.party.position.y + dy)
    }

    /** Whether the face of the square ahead that looks back at the party is a web. */
    private fun facingAWallThatGivesWay(world: GameState): Boolean {
        val facingUs = world.party.facing.transformWallSide(WallSide.SOUTH)
        return world.wallByte(level, aheadOf(world), facingUs) in wallsThatGiveWay
    }

    private fun GameState.paidForAndSearched(killed: MonsterInstance): GameState =
        paidForAndSearched(killed, kinds, level, dice, rules)
}

/** What a monster killed outright is worth, and what it leaves behind on [level]. */
fun GameState.paidForAndSearched(
    killed: MonsterInstance,
    kinds: List<MonsterProperty>,
    level: Int,
    dice: Dice,
    rules: MonsterRules = MonsterRules.EOB2,
): GameState {
    val worth = kinds.firstOrNull { it.id == killed.type.value }?.experience ?: 0
    val searched = partyEarns(XpPoints(worth.toLong()), dice)
        .whatAMonsterDrops(killed, level, dice, rules.weaponDropsOneTimeIn)
    return if (killed.type == rules.killingItWinsTheGame) searched.copy(theEndingIsOwed = true) else searched
}

/**
 * The monster in [slot] hurt by [by], and paid for and searched if that
 * killed it, whatever did the hurting: a spell or a thing in the air pays
 * out the same as a blade.
 */
fun GameState.monsterHurtAndSearched(
    slot: MonsterSlot,
    by: Damage,
    kinds: List<MonsterProperty>,
    itemTypes: ItemTypes?,
    level: Int,
    dice: Dice,
    byTheParty: Boolean = true,
    rules: MonsterRules = MonsterRules.EOB2,
): GameState {
    val before = monsters.firstOrNull { it.index == slot } ?: return this
    val after = monsterHurt(slot, by, kinds, itemTypes, dice, byTheParty)
    val left = after.monsters.firstOrNull { it.index == slot }
    val killed = left == null || left.type != before.type
    return if (killed) after.paidForAndSearched(before, kinds, level, dice, rules) else after
}
