package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The one thing a hand does with what it holds.
 *
 * A hand does one thing and not several: a potion is drunk, a ration eaten, a
 * horn blown, and only what is left over is swung. Deciding each of those
 * separately and then offering the swing as well drinks the potion and hits
 * with the flask in the same breath, which is what used to happen.
 *
 * So the kinds are read once, here, and the answer is one of these. Every kind
 * of thing has an answer — the ones with nothing to do still have something to
 * say about it — and adding a kind means adding it to this list rather than
 * remembering to exclude it somewhere else.
 */
sealed interface HandUse {

    /** Swung at whatever stands in front. An empty hand is a fist, and swings. */
    data object Swing : HandUse

    /**
     * Thrown down the corridor, and the wall in front is not offered it: the
     * thing is in the air, and what it meets there is the flight's business.
     */
    data object Throw : HandUse

    /** Shot from, which looses what it shoots rather than the thing in the hand. */
    data object Shoot : HandUse

    /** Drunk, out of the hand it is in. */
    data object Drink : HandUse

    /** Eaten, out of the hand it is in. */
    data object Eat : HandUse

    /** Blown, which is heard; what the sound is for is the wall's business. */
    data class Blow(val horn: Horn) : HandUse

    /**
     * Read, which puts a page up.
     *
     * Alone among these it is the whole of what the click does: the wall in
     * front is not asked what it makes of it, though the game asks for
     * everything else. Asking runs a script that ends by clearing the box,
     * which closes the page the instant it opens.
     */
    data class Read(val what: OnAParchment) : HandUse

    /**
     * Read aloud, which casts the spell written on it.
     *
     * A scroll carries the number of one spell and nothing else, so reading it
     * needs none of the apparatus a champion casting from memory needs — no
     * book, no slots, no night's sleep spent preparing. [spell] is that
     * number, and the two kinds of scroll number their spells separately, so
     * the same number means one thing off a mage's scroll and another off a
     * cleric's.
     *
     * What the spell then does is between the square the party stand on and
     * whatever is written there.
     */
    data class Cast(val spell: Spell) : HandUse

    /**
     * A mage's book or a cleric's holy symbol, opened over the compass on the
     * holder's spells of that kind — see [SpellBook]. Whoever holds one can
     * open it; a champion with nothing learned finds it empty.
     */
    data class OpenTheBook(val discipline: Discipline) : HandUse

    /**
     * Waved at whatever stands on the square ahead, which is pushed one square
     * further on if the way is clear, and says "no effect" if not. It spends
     * nothing.
     */
    data object PushBack : HandUse

    /** A wand with nothing left in it, which says so and does nothing. */
    data object NothingLeftInIt : HandUse

    /** Nothing, and says so: it is worn to work, not used. */
    data object WorksByBeingWorn : HandUse

    /** Nothing, and says so: it is not a thing used this way at all. */
    data object NotUsedThisWay : HandUse

    /**
     * Nothing, and says nothing. A kind the game does something with that
     * nothing here has been written for yet — a scroll, a wand, a spellbook.
     * Distinct from [NotUsedThisWay], which is the game's own refusal.
     */
    data object NotWrittenYet : HandUse
}
