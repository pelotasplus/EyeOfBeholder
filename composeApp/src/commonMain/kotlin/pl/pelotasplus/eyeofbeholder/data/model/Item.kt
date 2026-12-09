package pl.pelotasplus.eyeofbeholder.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.pelotasplus.eyeofbeholder.data.ByteReader
import kotlin.jvm.JvmInline

/**
 * One item, wherever it happens to be: lying somewhere on a square, or in one
 * of a champion's slots.
 *
 * An item does not know who has it. Everything that can hold one — a
 * champion's [Champion.carrying], a square's floor — names it by its place in
 * the world's one table, as an [ItemIndex]. So the holder knows what it holds,
 * and the item only knows what it is.
 *
 * ## Binary layout, 12 bytes, the same record in ITEM.DAT and in a save
 * ```
 * 0  1  name while unidentified, an index into the name table
 * 1  1  name once identified
 * 2  1  flags; 0x20 stuck to its slot, 0x40 identified, 0x80 magical
 * 3  1  icon
 * 4  1  type
 * 5  1  where in its square
 * 6  2  the square it lies on, packed
 * 8  2  next in that square's chain
 * 10 2  previous in the chain
 * 12 1  which level it is on
 * 13 1  value
 * ```
 *
 * @property value what the number counts depends on the type — a magical
 *   bonus, charges left, which door a key opens
 */
@Serializable
data class Item(
    val nameUnidentified: ItemNameId,
    val nameIdentified: ItemNameId,
    val flags: Int,
    val icon: ItemIconId,
    val type: ItemTypeId,
    @SerialName("pos")
    @Serializable(with = SquarePlaceAsTheGameWritesIt::class)
    val place: SquarePlace,
    val location: Location,
    /**
     * The chain of items lying on one square, as a save keeps it.
     * Nothing here follows it — a square's items are found by asking every
     * item where it lies — so these are what was read and are not kept up.
     */
    val next: Int,
    val prev: Int,
    val level: Int,
    val value: Int,
) {
    /**
     * Whether this slot holds an item at all. A table has room for more items
     * than a game contains, and the spare slots are marked by being nowhere.
     */
    val exists: Boolean get() = location != NOWHERE

    /**
     * Whether this has gone off, which only rations do.
     *
     * A ration's value is how much of a stomach it fills, and one that has
     * spoiled carries less than nothing rather than a mark of its own.
     */
    val isRotten: Boolean get() = value == ROTTEN

    /** A cursed thing cannot be taken out of the slot it was put in. */
    val stuckToItsSlot: Boolean get() = flags and STUCK != 0

    /** Whether the party know what this really is, and so what to call it. */
    val identified: Boolean get() = flags and IDENTIFIED != 0

    /**
     * Whether there is magic on it, known or not.
     *
     * Marked on the thing itself rather than worked out from what it does, so
     * it is the one answer a detect magic can give: it says which things are
     * worth identifying without saying what any of them is.
     */
    val magical: Boolean get() = flags and MAGICAL != 0

    /**
     * How many uses are left in a wand, which shares the word its other marks
     * are written in. Meaningless on anything that is not one.
     *
     * Two wands off the same shelf are not equally full: what each carries is
     * written on the item rather than on its kind.
     */
    val chargesLeft: Int get() = flags and CHARGES

    /** The same wand a use worse off. */
    fun oneChargeSpent() = copy(flags = flags - 1)

    /**
     * The same thing with its curse lifted: free to leave its slot, and known
     * for what it is. Only the sticking goes — whatever was wrong with it
     * besides is still wrong with it.
     */
    fun uncursed() = copy(flags = (flags and STUCK.inv()) or IDENTIFIED)

    /** The same thing, known for what it is. A curse on it stays on it. */
    fun named() = copy(flags = flags or IDENTIFIED)

    companion object {
        /**
         * The square an item that is on none lies on: the packed word 0xFFFF,
         * which is what -1 comes to when read as a position.
         */
        val NOWHERE = Location(31, 2047)

        /** The value a ration carries once it has spoiled. */
        const val ROTTEN = -1

        /**
         * Where a thing on a stack lies: not on the map and not in a slot of
         * its own, but strung onto the one thing the slot names.
         */
        val ON_A_STACK = Location(30, 2047)

        /** A stacked thing is on no level either, which is written this way. */
        const val NO_LEVEL = 255

        /**
         * Where a thing being carried lies. It is square zero of level zero,
         * which is a real square that nothing is ever drawn on — the levels
         * are numbered from one.
         */
        val CARRIED = Location(0, 0)
        const val CARRIED_LEVEL = 0

        private const val STUCK = 0x20
        private const val IDENTIFIED = 0x40
        private const val MAGICAL = 0x80

        /** The low six bits, which a wand keeps its remaining uses in. */
        private const val CHARGES = 0x3F

        fun read(reader: ByteReader) = Item(
            nameUnidentified = ItemNameId(reader.readU8()),
            nameIdentified = ItemNameId(reader.readU8()),
            flags = reader.readU8(),
            icon = ItemIconId(reader.readI8()),
            type = ItemTypeId(reader.readI8()),
            place = SquarePlace.of(reader.readI8()),
            location = Location.read(reader),
            next = reader.readI16LE(),
            prev = reader.readI16LE(),
            level = reader.readU8(),
            value = reader.readI8(),
        )
    }
}

/**
 * The places a thing can be put. Every kind of item names the ones it fits,
 * in these bits, and every slot on a champion's page takes one of them.
 *
 * What each one is was read off the items that fit it: [QUIVER] takes arrows
 * and nothing else, [ARMOUR] takes leather and plate and robes and cloaks,
 * [BRACERS] takes bracers, [POUCH] takes the small carryable things — a
 * dagger, a scroll, a potion, a key.
 */
enum class ItemFits(val bit: Int) {
    QUIVER(0x0001),
    ARMOUR(0x0002),
    BRACERS(0x0004),
    HAND(0x0008),
    BOOTS(0x0010),
    HELMET(0x0020),
    NECKLACE(0x0040),
    POUCH(0x0080),
    RING(0x0100),
}

/** What one slot will take: one kind of place, or anything at all. */
sealed interface SlotTakes {
    /** A pocket of the pack, which is what a pack is for. */
    data object Anything : SlotTakes

    data class Only(val fits: ItemFits) : SlotTakes

    /** @param kinds the places an item's own kind says it fits. */
    fun accepts(kinds: Int): Boolean = when (this) {
        Anything -> kinds != NOWHERE_AT_ALL
        is Only -> kinds and fits.bit != 0
    }

    private companion object {
        /** A kind that fits nowhere fits nowhere, a pocket included. */
        const val NOWHERE_AT_ALL = 0
    }
}

/**
 * What each kind of item is, from ITEMTYPE.DAT, which is what says who may
 * hold one and whether it takes both hands.
 */
data class ItemTypes(
    private val types: List<ItemType>,
    private val classes: ItemClasses = ItemClasses.EOB2,
) {
    operator fun get(id: ItemTypeId): ItemType? = types.getOrNull(id.value)

    /**
     * What is on [item] — a letter, a note, the orders somebody was carrying,
     * one of the three maps. This is the one kind of thing whose value says
     * what is on it rather than what it does, which is why the same parchment
     * serves for every note in the game.
     *
     * A value from zero up is a page, counting from zero where the texts are
     * numbered from one. Below zero it is a map instead.
     */
    fun whatIsOn(item: Item): OnAParchment? {
        if (kindOf(item) != ItemKind.SOMETHING_TO_READ) return null

        return if (item.value >= 0) {
            OnAParchment.Writing(DialogueTextId(item.value + 1))
        } else {
            OnAParchment.Map.forValue(item.value)
        }
    }

    /**
     * Whether this is swung rather than thrown or fired. A thrown or fired one
     * leaves the hand and is a piece of its own; nothing launches anything yet.
     */
    fun isSwungByHand(item: Item): Boolean = kindOf(item) == ItemKind.SWUNG_BY_HAND

    /** What [launcher] shoots, or null for a thing that shoots nothing. */
    fun ammunitionFor(launcher: Item): ItemTypeId? = AMMUNITION[launcher.type]

    /** Arrows are the one ammunition kept in a quiver rather than anywhere. */
    fun isKeptInAQuiver(ammunition: ItemTypeId): Boolean = ammunition == ARROWS

    /** A bow twangs; anything else shot is heard as a thing thrown. */
    fun heardShooting(launcher: Item): TrackIndex =
        if (launcher.type == A_BOW) BOWSTRING else LOOSED

    /** Whether this is something a champion eats — rations, however fresh. */
    fun isEaten(item: Item): Boolean = item.type == RATIONS

    /**
     * Whether this is a mage's scroll proper, the one type a mage can copy
     * into a book. Magic dust and a fire sphere are read like one, and their
     * value names a spell too, but they are not scrolls.
     */
    fun isAMageScroll(item: Item): Boolean = item.type == MAGE_SCROLL

    /** Which horn this is, if it is one: a horn is blown rather than swung. */
    fun hornBlown(item: Item): Horn? =
        if (kindOf(item) != ItemKind.A_HORN) null else Horn.of(item.value)

    /** Which ring this is, if it is one. */
    fun ring(item: Item): Ring? =
        if (kindOf(item) != ItemKind.RING) null else Ring.of(item.value)

    /**
     * Whether a monster that ruins what it hits can ruin this one.
     *
     * A bit of its own rather than anything read off what the thing is: the
     * table marks each kind perishable or not, and that mark is asked about
     * nowhere else in the game.
     */
    fun perishes(item: Item): Boolean = this[item.type]?.extraProperties?.perishes == true

    fun kindOf(item: Item): ItemKind? = this[item.type]?.extraProperties?.kind

    private val scrolls = setOf(ItemKind.MAGE_SCROLL, ItemKind.CLERIC_SCROLL)

    /**
     * What a hand does with [held], which is one thing — see [HandUse].
     *
     * An empty hand swings, which is a fist. Rations are asked for by type
     * rather than by kind, which is how they were asked for before this and
     * is left alone here.
     */
    fun whatAHandDoesWith(held: Item?, list: SpellList = SpellList.EOB2): HandUse {
        if (held == null) return HandUse.Swing
        if (isEaten(held)) return HandUse.Eat

        whatIsOn(held)?.let { return HandUse.Read(it) }
        hornBlown(held)?.let { return HandUse.Blow(it) }

        // A scroll's worth is the spell written on it rather than any money it
        // would fetch.
        val kind = kindOf(held)
        if (kind != null && kind in scrolls) {
            return list.scrollCasts(held, kind)?.let { HandUse.Cast(it) } ?: HandUse.NotUsedThisWay
        }

        // A wand says which of its kind it is rather than which spell it
        // casts, so what it does is looked up rather than read off it.
        if (kind == ItemKind.WAND) {
            return when (val casts = list.wands[held.value]) {
                is WandCasts.ASpell -> HandUse.Cast(casts.spell)
                WandCasts.PushesBack -> HandUse.PushBack
                WandCasts.Nothing, null -> HandUse.NothingLeftInIt
            }
        }

        return when (kindOf(held)) {
            ItemKind.SWUNG_BY_HAND -> HandUse.Swing
            ItemKind.THROWN -> HandUse.Throw
            ItemKind.A_LAUNCHER -> HandUse.Shoot

            ItemKind.POTION -> HandUse.Drink
            ItemKind.FOOD -> HandUse.Eat

            ItemKind.ARMOUR, ItemKind.RING -> HandUse.WorksByBeingWorn

            ItemKind.AN_ODDMENT,
            ItemKind.BONES,
            ItemKind.A_STONE_SHAPE,
            ItemKind.KEY,
            ItemKind.GEM -> HandUse.NotUsedThisWay

            ItemKind.SPELLBOOK -> HandUse.OpenTheBook(Discipline.MAGE)
            ItemKind.HOLY_SYMBOL -> HandUse.OpenTheBook(Discipline.CLERIC)

            ItemKind.WAND,
            ItemKind.AMULET,
            ItemKind.SOMETHING_TO_READ,
            ItemKind.A_HORN,
            null -> HandUse.NotWrittenYet

            // Answered above, where the spell written on it is read off.
            ItemKind.MAGE_SCROLL, ItemKind.CLERIC_SCROLL -> HandUse.NotWrittenYet
        }
    }

    /**
     * What comes of offering [held] to [champion] on the plate.
     *
     * Three things are refused and each says why, asked in this order: whether
     * this champion can be fed at all, whether the thing is food, and whether
     * the food is still good. The order is what decides which line a stone
     * champion offered a potion is given.
     */
    fun offeredOnAPlate(champion: Champion, held: Item?): OnAPlate = when {
        !champion.canEat -> OnAPlate.Refused(ItemMessages.cannotEat(champion.name))
        held == null -> OnAPlate.NothingOffered
        !isEaten(held) -> OnAPlate.Refused(ItemMessages.ONLY_FOOD)
        held.isRotten -> OnAPlate.Refused(ItemMessages.ROTTEN)
        else -> OnAPlate.Eaten(held)
    }

    /**
     * Whether a champion may strike with what is in [hand], the other hand
     * being part of the answer.
     *
     * Three things stop them, and the same grid is drawn over the slot for
     * all three. The item may be for a class they are not — a
     * spellbook in a fighter's hand, thieves' tools in anyone else's. The
     * other hand may be holding something that wants both. And a weapon that
     * wants both hands cannot be wielded from the shield hand at all.
     *
     * @param held what a slot of the world's item table holds
     */
    fun canStrikeWith(champion: Champion, hand: Int, held: (ItemIndex) -> Item?): Boolean {
        val first = champion.carrying.getOrNull(0)?.let(held)

        if (hand == FIRST_HAND) return allows(champion, first)

        // whatever the second hand holds, a two-handed weapon in the first
        // leaves nothing for it to be held with
        if (first != null && this[first.type]?.requiredHands == BOTH_HANDS) return false

        val second = champion.carrying.getOrNull(1)?.let(held) ?: return true

        val kind = kindOf(second)
        val hands = this[second.type]?.requiredHands ?: 0

        // a weapon in the shield hand must be one that asks for no hand in
        // particular; anything that is not a weapon is only a question of class
        if (kind in ItemKind.WIELDED && hands != 0) return false

        return allows(champion, second)
    }

    /**
     * Whether [slot] of [champion] will take what is being held and give up
     * [inSlot], which is what one click on it does.
     *
     * A stack is not a swap, so the quiver refuses until the chain of arrows
     * in it is modelled. What a curse has stuck to a hand stays there — only
     * the hands hold a thing that way. And armour is the one slot that asks
     * whether the champion is of a class that may wear what is offered.
     */
    fun willSwap(
        champion: Champion,
        slot: InventorySlot,
        held: Item?,
        inSlot: Item?,
    ): Boolean = when {
        slot.isQuiver -> false
        slot.slot.isAHand && inSlot?.stuckToItsSlot == true -> false
        slot.slot == CarrySlot.WORN_ARMOUR && !usableBy(champion, held) -> false
        else -> mayGoIn(slot.takes, held)
    }

    /**
     * Whether what is being held may go into a slot that [takes] these kinds
     * of thing.
     *
     * An empty hand fits everywhere: putting nothing anywhere is taking, not
     * putting, and there is nothing to refuse.
     */
    fun mayGoIn(takes: SlotTakes, held: Item?): Boolean {
        if (held == null) return true
        return takes.accepts(this[held.type]?.invFlags ?: return false)
    }

    /** Whether an item is for a champion of this class at all. */
    fun usableBy(champion: Champion, item: Item?) = allows(champion, item)

    /** Nothing in a hand is something anyone may do.
     * Whether [champion] is of a class that may use [item] at all.
     *
     * The game says so and then lets them try anyway: the line about it is a
     * warning, not a refusal, and what the thing was being taken to still
     * happens.
     */
    fun isUsableBy(champion: Champion, item: Item?): Boolean = allows(champion, item)

    /**
     * Whether [held] has an edge, which decides nothing but the word said when
     * a web is cut with it. A bare hand has none.
     *
     * What answers is who may swing it: a cleric is the one class kept off
     * edged weapons, so a weapon a cleric may hold is a blunt one.
     */
    fun isEdged(held: Item?): Boolean {
        val allowed = held?.let { this[it.type]?.allowedClasses } ?: return false
        return CharacterClass.CLERIC !in CharacterClass.setOf(allowed)
    }

    /**
     * What casting out of [item] costs it.
     *
     * The types are named by number because the game names them by number:
     * nothing about a wand's entry says it is a wand, and which of them are
     * spent by being read from is written only in the game's table — see
     * [SpellList.wandsThatSpend]. Three kinds of scroll go up with the words.
     */
    fun whatCastingCosts(item: Item, list: SpellList = SpellList.EOB2): WhatCastingCosts = when (item.type) {
        in list.wandsThatSpend ->
            if ((list.wands[item.value] as? WandCasts.ASpell)?.spendsACharge == false) WhatCastingCosts.Nothing
            else WhatCastingCosts.OneCharge

        in SCROLLS_READ_ONCE -> WhatCastingCosts.AllOfIt

        else -> WhatCastingCosts.Nothing
    }

    private fun allows(champion: Champion, item: Item?): Boolean {
        if (item == null) return true
        val allowed = this[item.type]?.allowedClasses ?: return false
        val cls = champion.characterClass ?: return false
        return classes.mayUse(cls, allowed)
    }

    private companion object {
        const val FIRST_HAND = 0
        const val BOTH_HANDS = 2

        /** The one type a champion eats. Its value is the food it restores. */
        val RATIONS = ItemTypeId(31)

        val MAGE_SCROLL = ItemTypeId(34)

        val ARROWS = ItemTypeId(16)
        val A_BOW = ItemTypeId(7)

        /**
         * Which launcher shoots what. Data, not a rule: nothing in an item's
         * entry says what it fires, and a pair changed here has nothing to
         * catch it but a bow that will not shoot.
         */
        val AMMUNITION = mapOf(A_BOW to ARROWS, ItemTypeId(14) to ItemTypeId(18))

        val BOWSTRING = TrackIndex(26)
        val LOOSED = TrackIndex(11)

        /** The three kinds of scroll that go up with the words. */
        val SCROLLS_READ_ONCE = setOf(ItemTypeId(26), ItemTypeId(34), ItemTypeId(35))
    }
}

/**
 * What kind of thing an item is, and whether a monster's blow can ruin one.
 * Both are written into the one word ITEMTYPE.DAT ends each record with.
 */
@JvmInline
value class ItemProperties(private val written: Int) {

    /** Null for a number the game's own table never uses. */
    val kind: ItemKind? get() = ItemKind.of(written and KIND)

    val perishes: Boolean get() = written and PERISHES != 0

    private companion object {
        const val KIND = 0x7F
        const val PERISHES = 0x80
    }
}

/**
 * What kind of thing an item is, which settles a good deal about it: whether
 * it can be wielded, whether it is read or eaten or blown, and what its value
 * counts. The numbers are the game's own, and 17 is one it does not use.
 */
enum class ItemKind(val value: Int) {
    /** Worn for protection: armour, a cloak, a helmet, bracers, a shield. */
    ARMOUR(0),

    /** A weapon that stays in the hand, as against a thrown or fired one. */
    SWUNG_BY_HAND(1),

    /** Thrown or shot: a dagger, a dart, a spear, an arrow. */
    THROWN(2),

    /** What one of those is shot from: a bow, a sling. */
    A_LAUNCHER(3),

    /** Carried for its own sake — a coin, an amulet, the lock picks. */
    AN_ODDMENT(4),

    SPELLBOOK(5),
    HOLY_SYMBOL(6),

    /** Rations, however fresh. */
    FOOD(7),

    /** A set of bones, which is a dead champion waiting to be raised. */
    BONES(8),

    MAGE_SCROLL(9),
    CLERIC_SCROLL(10),

    /** Letters, notes and maps. */
    SOMETHING_TO_READ(11),

    /** The stone shapes a puzzle is made of. */
    A_STONE_SHAPE(12),

    KEY(13),
    POTION(14),
    GEM(15),
    RING(16),
    WAND(18),

    /** Blown rather than swung, and its value says which of the four it is. */
    A_HORN(19),

    AMULET(20);

    companion object {
        fun of(value: Int): ItemKind? = entries.firstOrNull { it.value == value }

        /** The kinds that count as being wielded rather than merely carried. */
        val WIELDED = setOf(SWUNG_BY_HAND, THROWN, A_LAUNCHER)
    }
}

/**
 * Defines properties for an item type/category.
 *
 * @property invFlags Inventory slot flags (where item can be placed)
 * @property handFlags Hand/equipment flags
 * @property armorClass Armor class modifier
 * @property allowedClasses Bitmask of character classes that can use this item
 * @property requiredHands Number of hands required (1 or 2)
 * @property dmgNumDiceS Number of damage dice vs small creatures
 * @property dmgNumPipsS Damage die size vs small creatures (e.g., 6 for d6)
 * @property dmgIncS Damage bonus vs small creatures
 * @property dmgNumDiceL Number of damage dice vs large creatures
 * @property dmgNumPipsL Damage die size vs large creatures
 * @property dmgIncL Damage bonus vs large creatures
 * @property unk1 Unknown field
 */
data class ItemType(
    val invFlags: Int,
    val handFlags: Int,
    val armorClass: Int,
    val allowedClasses: Int,
    val requiredHands: Int,
    val dmgNumDiceS: Int,
    val dmgNumPipsS: Int,
    val dmgIncS: Int,
    val dmgNumDiceL: Int,
    val dmgNumPipsL: Int,
    val dmgIncL: Int,
    val unk1: Int,
    val extraProperties: ItemProperties,
)
