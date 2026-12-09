package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The names in ITEM.DAT, which every item in the game is called through — an
 * item carries the number of its name and not the name, and a save carries no
 * names at all.
 *
 * Not every name is in the file. A magical thing has none of its own: it is
 * called what kind of thing it is and then what it does, and what it does is
 * a number that points into one of the lists below.
 */
data class ItemNames(
    private val names: List<String>,
    private val words: MagicWords = MagicWords.EOB2,
) {

    operator fun get(id: ItemNameId): String = names.getOrNull(id.value)?.trim().orEmpty()

    /**
     * What to call [item].
     *
     * Until the party know what a thing is they call it what it looks like.
     * Once they know, it is called what it is — except that a plain enchanted
     * weapon has no name of its own, only a number, so it is called what it
     * looks like with the number added — see [MagicWords.withABonus].
     *
     * @param types what kind of thing it is, which decides what the number
     *   means. On a weapon or a piece of armour it is a bonus; on a potion, a
     *   ring or a wand it picks the effect out of a list; on a scroll it is
     *   the spell written on it.
     * @param evenIfUnknown answers with the true name for a thing the party
     *   have not identified, which is for searching a pack rather than for
     *   playing.
     */
    fun of(item: Item, types: ItemTypes?, evenIfUnknown: Boolean = false): String {
        val looksLike = get(item.nameUnidentified)
        if (!item.identified && !evenIfUnknown) return looksLike

        val known = get(item.nameIdentified)
        if (known.isNotEmpty()) return known

        val value = item.value
        val kind = types?.kindOf(item) ?: return looksLike

        return when (kind) {
            in NUMBER_IS_A_BONUS -> if (value == 0) looksLike else words.withABonus(looksLike, value)

            ItemKind.MAGE_SCROLL -> named(MAGE_SCROLL_NAME, words.onAScroll(kind, value))
            ItemKind.CLERIC_SCROLL -> named(CLERIC_SCROLL_NAME, words.onAScroll(kind, value))
            ItemKind.POTION -> named(POTION_NAME, words.inAPotion(value))
            ItemKind.RING -> named(RING_NAME, ringEffects.getOrNull(value))

            ItemKind.WAND -> if (value == words.wandCalledByItsEffect) {
                words.onAWand(value).orEmpty()
            } else {
                named(WAND_NAME, words.onAWand(value))
            }

            else -> looksLike
        }
    }

    /** A magical thing is called what it is and then what it does. */
    private fun named(kind: String, effect: String?): String {
        if (effect.isNullOrBlank()) return kind
        return "$kind of $effect"
    }

    private companion object {
        /** The kinds whose value is a plain bonus: weapons and armour. */
        val NUMBER_IS_A_BONUS = setOf(
            ItemKind.ARMOUR,
            ItemKind.SWUNG_BY_HAND,
            ItemKind.THROWN,
            ItemKind.A_LAUNCHER,
        )

        const val MAGE_SCROLL_NAME = "Mage Scroll"
        const val CLERIC_SCROLL_NAME = "Cleric Scroll"
        const val POTION_NAME = "Potion"
        const val RING_NAME = "Ring"
        const val WAND_NAME = "Wand"
    }
}

/** What a potion's value says is in it. */
private val potionEffects = listOf(
    "Giant Strength", "Healing", "Extra Healing", "Poison",
    "Vitality", "Speed", "Invisibility", "Cure Poison",
)

private val ringEffects = listOf("Adornment", "Wizardry", "Sustenance", "Feather Fall")

/**
 * The words one game finishes the name of a magical thing with: the spell on
 * a scroll, what is in a potion, what a wand does. The lists are the games'
 * own text.
 *
 * @property wandCalledByItsEffect the one wand called by what it does rather
 *   than by what it is, in a game that has one
 */
class MagicWords(
    private val spells: SpellList,
    /** The spell names, by place in the game's run of spells; blank where no scroll names one. */
    private val onScrolls: List<String>,
    private val onWands: List<String>,
    val wandCalledByItsEffect: Int?,
    private val bonusAfterTheName: Boolean,
) {
    /**
     * A weapon or armour called by its bonus: "+1 Long Sword" and "-1 Cursed
     * Long Sword" in the second game, "Long Sword +1" and "Cursed Long Sword
     * -1" in the first.
     */
    fun withABonus(name: String, bonus: Int): String = when {
        bonusAfterTheName && bonus < 0 -> "Cursed $name $bonus"
        bonusAfterTheName -> "$name +$bonus"
        bonus < 0 -> "$bonus Cursed $name"
        else -> "+$bonus $name"
    }

    fun onAScroll(kind: ItemKind, value: Int): String? =
        spells.scrollIndex(kind, value)?.let { onScrolls.getOrNull(it) }

    fun inAPotion(value: Int): String? = spells.potionOf(value)?.let { potionEffects[it.ordinal] }

    fun onAWand(value: Int): String? = onWands.getOrNull(value)

    companion object {
        /**
         * The first game's list leaves out read magic and knock, which no
         * scroll carries, so their two places are blank and every name after
         * each is one further on than its place in the list.
         */
        val EOB1 = MagicWords(
            spells = SpellList.EOB1,
            onScrolls = run {
                val unwritten = setOf(5, 9)
                var next = 0
                List(firstGameSpellNames.size + unwritten.size) { place ->
                    if (place in unwritten) "" else firstGameSpellNames.getOrElse(next++) { "" }
                }
            },
            onWands = listOf("Stick", "Lightning", "Frost", "Curing", "Fireball", "Silvias", "Magic Missile"),
            wandCalledByItsEffect = null,
            bonusAfterTheName = true,
        )

        /**
         * One wand goes by its effect alone. There is a word for it in the
         * data — "Stick" — that the English text never reaches, so whether it
         * is meant to read "Stick of Starfire" or just "Starfire" cannot be
         * settled from what is there. This is the latter.
         */
        val EOB2 = MagicWords(
            spells = SpellList.EOB2,
            onScrolls = List(spellNames.size + 2) { place -> spellNames.getOrNull(writtenOn(place)).orEmpty() },
            onWands = listOf(
                "Stick", "Lightning", "Frost", "Curing",
                "Fireball", "Starfire", "Magic Missile", "Dispel Magic",
            ),
            wandCalledByItsEffect = 5,
            bonusAfterTheName = false,
        )

        /**
         * Which line of the second game's list the spell numbered [value] is on.
         *
         * The spells are numbered in one run across both kinds of scroll, and
         * that run is not the list. It is the list with a blank put in front of
         * it and a second blank where the cleric spells begin, so a number has
         * drifted one line off the mage spells and two off the cleric ones.
         * Reading the list at the number itself gives the spell after the one
         * the scroll casts, which is a name that looks perfectly reasonable: a
         * scroll of disintegrate reads as flesh to stone.
         *
         * Both blanks are answered with nothing, and a scroll of nothing is
         * called only what it is.
         */
        private fun writtenOn(value: Int): Int = when {
            value <= 0 -> NOTHING_WRITTEN
            value < WHERE_THE_CLERIC_SPELLS_START -> value - 1
            value == WHERE_THE_CLERIC_SPELLS_START -> NOTHING_WRITTEN
            else -> value - 2
        }

        /**
         * Which number the second blank sits on: the mage spells and the
         * blank in front of them come to thirty-three.
         */
        private const val WHERE_THE_CLERIC_SPELLS_START = 33

        private const val NOTHING_WRITTEN = -1
    }
}

/** The first game's spell names, a blank first, the mage's and then the cleric's. */
private val firstGameSpellNames = listOf(
    "", "armor", "burning hands", "detect magic", "magic missile", "shield",
    "shocking grasp", "invisibility", "melf's acid arrow", "stinking cloud", "dispel magic",
    "fireball", "flame arrow", "haste", "hold person", "invisibility 10' radius",
    "lightning bolt", "vampiric touch", "fear", "ice storm", "stoneskin",
    "cloudkill", "cone of cold", "hold monster",
    "bless", "cure light wounds", "cause light wounds", "detect magic", "protection from evil",
    "aid", "flame blade", "hold person", "slow poison", "create food",
    "dispel magic", "magical vestment", "prayer", "remove paralysis", "cure serious wounds",
    "cause serious wounds", "neutralize poison", "protection from evil 10' radius",
    "protection from lightning", "cure critical wounds", "cause critical wounds",
    "flame strike", "raise dead", "lay on hands", "", "", "",
)

/**
 * What a second-game scroll's value says is written on it. One list for both
 * kinds of scroll: the cleric spells follow the mage ones, and a scroll's
 * value points into the whole of it. The blanks at the end are the game's own.
 */
private val spellNames = listOf(
    "armor", "burning hands", "detect magic", "magic missile", "shield",
    "shocking grasp", "blur", "detect invisibility", "improved identify",
    "invisibility", "melf's acid arrow", "dispel magic", "fireball", "haste",
    "Hold Person", "invisibility 10' radius", "lightning bolt",
    "vampiric touch", "fear", "ice storm", "improved invisibility",
    "remove curse", "cone of cold", "hold monster", "wall of force",
    "disintegrate", "flesh to stone", "stone to flesh", "true seeing",
    "finger of death", "power word stun", "bigby's clenched fist",
    "bless", "cause light wounds", "cure light wounds", "detect magic",
    "protection from evil", "aid", "flame blade", "hold person",
    "slow poison", "create food", "dispel magic", "magical vestment",
    "prayer", "remove paralysis", "cause serious wounds",
    "cure serious wounds", "neutralize poison",
    "protection from evil 10' radius", "cause critical wounds",
    "cure critical wounds", "flame strike", "raise dead", "slay living",
    "true seeing", "harm", "heal",
    // spelled as the game spells it; correcting it would not match its data
    "ressurection",
    "lay on hands", "turn undead", "", "mystic defense", "", "", "", "", "",
)

/** What ITEM.DAT says: the items the dungeon starts with, and every name. */
data class ItemDefinitions(
    val items: List<Item>,
    val names: ItemNames,
)

/**
 * The dungeon as a new first game finds it: ITEM.DAT entry for entry, every
 * one that names a level and a square lying there. The rest are patterns
 * that things are made from, on level zero where nothing is drawn, or empty
 * slots; they stay, since a thing carried or made is known by its index. Only
 * the low ten bits of a square name it; the bits above are set on some
 * entries and mean nothing here.
 */
fun laidOut(definitions: List<Item>): List<Item> =
    definitions.map { item ->
        val square = (item.location.y * MAZE_WIDTH + item.location.x) and SQUARE_BITS
        if (item.level > 0 && square > 0) item.copy(location = Location.ofBlock(square)) else item
    }

private const val MAZE_WIDTH = 32
private const val SQUARE_BITS = 0x3FF

/** The lines the game writes along the bottom when things are moved about. */
object ItemMessages {
    fun taken(name: String) = "$name taken."

    /**
     * What a monster's blow took, which nobody gets to pick up again. The
     * champion is named and the thing is theirs, so the line is worded the way
     * the game words it rather than as a thing that happened to an item.
     */
    fun ruined(whose: String, sex: Sex?, name: String) =
        "$whose has lost ${if (sex == Sex.FEMALE) "her" else "his"} $name."

    const val WILL_NOT_GO_THERE = "You can't put that item there."

    /** Only the small shapes fit on a shelf set into a wall. */
    const val TOO_LARGE_TO_FIT = "The item is too large to fit."

    /**
     * What a hand says when it is asked to use what it holds and that is not
     * something to be used that way. The three of them are the whole of what
     * is ever said about it.
     *
     * This one refuses rather than warns: a champion told they cannot use a
     * thing does not then use it, and the wall in front is not offered it
     * either.
     */
    fun cannotUse(whose: String) = "$whose can not use this item."

    /** Armour, a ring: worn, and doing its work by being worn. */
    const val WORKS_BY_BEING_WORN = "This item automatically used when worn."

    /** A gem, a key, a set of bones, the lock picks. */
    const val NOT_USED_THIS_WAY = "This item is not used in this way."

    /** What a wand with nothing left in it says, which is not that it is spent. */
    const val NO_APPARENT_EFFECT = "The wand has no apparent magical effect"

    /** What the wand that pushes says when nothing could be pushed. */
    const val NO_EFFECT = "no effect."

    /**
     * What the plate says to anything that is not rations — a potion among
     * them, which is drunk from the hand it is in and not from the plate.
     */
    const val ONLY_FOOD = "You may only eat food!"

    /** And to rations that have gone off, which are offered but not eaten. */
    const val ROTTEN = "That food is rotten!  You don't want to eat that!"

    /** And to a champion who is in no state to be fed. */
    fun cannotEat(whose: String) = "$whose isn't capable of eating food!"
}

/** What is said about a champion rather than about a thing. Transcribed. */
object ChampionMessages {
    /**
     * Said once, when a blow leaves something behind. One line serves all
     * three — the venom, the grip and the stone — with the word the thing
     * calls itself dropped into it.
     */
    fun nowIs(whose: String, what: String) = "$whose is $what!"

    /** Said again every time the venom costs them something. */
    fun feelsThePoison(whose: String) = "$whose feels the effects of poison!"

    /** And said when a grip lets go, which only paralysis does by itself. */
    fun isNoLongerParalysed(whose: String) = "$whose is no longer paralyzed!"
}

/**
 * What is said when a spell reaches the party.
 *
 * Three of the ones a monster casts have a line and the rest have none, which
 * is why a beholder's ray is so hard to read: two of the four announce
 * themselves and two arrive in silence.
 *
 * [seriousWounds] calls the spell serious where every other name for it says
 * critical. Leave it: the wording is what a player sees.
 */
object SpellMessages {
    fun disintegrated(whose: String) = "$whose has been disintegrated!"

    const val FREE_HAND_WANTED = "You must have a free hand for this spell."

    const val ONE_CHARGE_AT_A_TIME = "You can't have two of this spell type active."

    /** A spell for one creature cast at a square with nobody on it. */
    const val NO_MONSTER_WITHIN_REACH = "No monster within reach!"

    /** What is left of a monster turned to stone and struck by hand. */
    const val CRUMBLES_TO_DUST = "The monster crumbles to dust!"

    /** Said whenever anybody casts anything, before whatever comes of it. */
    fun casts(whose: String, spell: String) = "$whose casts $spell."

    /** The one attack with nothing to see: it is heard, read, and felt. */
    const val A_MIND_BLAST = "The party is hit with a psychic mind blast!"

    /** The one that names nobody, however many of them it takes. */
    const val A_DEATH_SPELL = "The party has been hit by a death spell!"

    fun seriousWounds(whose: String) = "$whose has been hit by cause serious wounds."

    fun alreadyOnTheParty(spell: String) = "The party is already under the effect of a $spell spell."

    /** Put up while a mending waits to be told which of the six it is for. */
    fun castOnWhom(spell: String) = "Cast $spell on whom?"

    /** A wound laid on by hand from the back rank. */
    fun mustBeInTheFront(whose: String) = "$whose must be in the front ranks to hit!"

    /**
     * A wound laid on by hand with nothing in front to lay it on. The game's
     * own words, though nothing was there to miss.
     */
    fun missedTheMonster(whose: String) = "$whose missed the monster."

    fun mended(whose: String) = "$whose feels better."

    /** Somebody who needed nothing, which turns the casting down rather than spending it. */
    fun alreadyWhole(whose: String) = "$whose is already unhurt."

    fun castOnNobody() = "Nobody is chosen, and the spell goes uncast."

    /** The scroll put away while the question stood, which unasks it. */
    fun nothingLeftToReadFrom() = "There is nothing left to read the spell from."

    /** Too far gone for a mending; raising them is a spell of its own. */
    fun beyondMending(whose: String) = "$whose is beyond the reach of this spell."

    fun notPoisoned(whose: String) = "$whose has not been poisoned."

    fun notStone(whose: String) = "$whose is not made of stone."

    fun nothingCursed(whose: String) = "$whose carries nothing cursed."

    fun notDead(whose: String) = "$whose is not beyond raising."

    fun noElfIsRaised(whose: String) = "$whose is an elf, and no elf is raised."

    fun liftedFrom(whose: String, spell: String) = "The $spell lifts from $whose."

    fun raised(whose: String) = "$whose is raised from the dead."

    fun dispelledFrom(whom: String) = "All spells on $whom are dispelled."

    fun turnsUndead(whose: String) = "$whose uses the power to turn undead!"

    fun hitByCauseSeriousWounds(whose: String) = "$whose is hit by a cause serious wounds spell!"

    fun expires(whose: String, spell: String) = "$whose's $spell spell expires."

    /** What is said when a casting cannot happen where it was aimed — a wall of force with nowhere to stand. */
    fun theSpellFails() = "The spell fails!"

    /** Already carrying this one, so a second would be spent on nothing. */
    fun alreadyUnder(whose: String, spell: String) =
        "$whose is already under the effect of a $spell spell."

    /** And nothing of them left for it to help. */
    fun ofNoUseTo(whose: String) = "The spell has no effect on $whose."

    /**
     * Said when a suit of conjured armour is laid on somebody already better
     * armoured than it: the spell is spent all the same, and this is the
     * only warning that it bought nothing.
     */
    fun alreadyBetterArmoured(whose: String, than: ArmorClass) =
        "$whose already has an armor class better than AC ${than.value}."
}
