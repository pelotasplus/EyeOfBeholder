package pl.pelotasplus.eyeofbeholder.data.model

/**
 * One game's spells as that game numbers, ranks and names them.
 *
 * Every spell sits in one run of numbers: the mage's list from one, then the
 * cleric's from [clericsStart] + 1, then the few only monsters cast. A
 * scroll, a book page and a menu line all name a spell by its place here, and
 * the two games put the same spell in different places — the first game's
 * Shield is its sixth, the second's its fifth.
 *
 * The tables are data, read off each game rather than worked out. Reasoning
 * about them will not check them, and a number nudged by eye has nothing to
 * catch it but the tests that name rows.
 *
 * @property mageLevels the level of each mage spell, by its number on the
 *   mage's list less one; nought for one that is never chosen
 * @property mageMenuNames what the book and the camp's menus call each mage
 *   spell, by its number on the list, with an empty first line
 * @property wands what a wand does, by its value
 * @property wandsThatSpend the item types a casting takes a charge off; the
 *   types are named by number because nothing else about a wand's entry says
 *   which of them run down
 * @property clericScrollsCountFromTheList whether a cleric scroll's value is
 *   its place on the cleric's list rather than in the whole run
 * @property potionsCountFrom the value the first potion is written as
 * @property flights what each numbered flight is, for a spell and a trap alike
 * @property heardInstead the spells this game hears differently from what
 *   [Spell.heardAs] says; a null entry is a silent one
 */
class SpellList(
    val clericsStart: Int,
    private val numbered: Map<Int, Spell>,
    val mageLevels: List<Int>,
    val clericLevels: List<Int>,
    private val mageMenuNames: List<String>,
    private val clericMenuNames: List<String>,
    val slots: SlotTables,
    val wands: Map<Int, WandCasts>,
    val wandsThatSpend: Set<ItemTypeId>,
    private val clericScrollsCountFromTheList: Boolean,
    private val potionsCountFrom: Int,
    val flights: Map<Int, Flies>,
    private val heardInstead: Map<Spell, TrackIndex?> = emptyMap(),
) {
    /** What is heard when [spell] is cast in this game, or nothing for a silent one. */
    fun heardAs(spell: Spell): TrackIndex? =
        if (spell in heardInstead) heardInstead[spell] else spell.heardAs

    /** The levels of spell a book and a camp menu have a tab for. */
    val pagesShown: Int get() = slots.pages

    /** Where in the run of spells a scroll of [kind] worth [value] points, or null for a blank one. */
    fun scrollIndex(kind: ItemKind, value: Int): Int? = when {
        value <= 0 -> null
        kind == ItemKind.CLERIC_SCROLL && clericScrollsCountFromTheList -> clericsStart + value
        else -> value
    }

    /** What a scroll of [kind] carrying [spell] is worth; the inverse of [scrollIndex]. */
    fun scrollValueOf(spell: Spell, kind: ItemKind): Int? {
        val index = indexOf(spell) ?: return null
        return if (kind == ItemKind.CLERIC_SCROLL && clericScrollsCountFromTheList) index - clericsStart else index
    }

    /** The spell read off [item], a scroll of [kind], or null for one with nothing on it. */
    fun scrollCasts(item: Item, kind: ItemKind): Spell? = scrollIndex(kind, item.value)?.let(::of)

    fun potionOf(value: Int): Potion? = Potion.of(value - potionsCountFrom)

    /**
     * How many places each level of a class gives, a row a level and a column
     * a page, [columns] to the row.
     *
     * @property pages how many of the columns a book and a menu show
     * @property clericMayPrayFor one bit a cleric spell, the list's first the lowest
     * @property wisdomBonus rows for wisdom twelve and below, then one a point up
     */
    class SlotTables(
        val pages: Int,
        val columns: Int,
        val mage: List<Int>,
        val cleric: List<Int>,
        val paladin: List<Int>,
        val wisdomBonus: List<Int>,
        val clericMayPrayFor: Long,
        val paladinMayPrayFor: Long,
    )

    private val numbers: Map<Spell, Int> = numbered.entries.associate { (number, spell) -> spell to number }

    fun of(index: Int): Spell? = numbered[index]

    fun indexOf(spell: Spell): Int? = numbers[spell]

    fun spellNumbered(discipline: Discipline, onTheList: Int): Spell? = when (discipline) {
        Discipline.MAGE -> of(onTheList)
        Discipline.CLERIC -> of(clericsStart + onTheList)
    }

    fun numberOf(spell: Spell, discipline: Discipline): Int? {
        val index = indexOf(spell) ?: return null
        return when (discipline) {
            Discipline.MAGE -> index
            Discipline.CLERIC -> index - clericsStart
        }
    }

    fun disciplineOf(spell: Spell): Discipline? {
        val index = indexOf(spell) ?: return null
        return if (index > clericsStart) Discipline.CLERIC else Discipline.MAGE
    }

    /** Its level, or none for a spell that is never chosen. */
    fun levelOf(spell: Spell): Int? {
        val discipline = disciplineOf(spell) ?: return null
        val levels = if (discipline == Discipline.MAGE) mageLevels else clericLevels
        val number = numberOf(spell, discipline) ?: return null
        return levels.getOrNull(number - 1)?.takeIf { it > 0 }
    }

    /**
     * What a spell is called on the menus, which is not what it is called when
     * cast: shorter, and capitalised. The game's own words, its misspellings
     * among them.
     */
    fun menuNameOf(spell: Spell): String {
        val discipline = disciplineOf(spell) ?: return spell.calledIt
        val names = if (discipline == Discipline.MAGE) mageMenuNames else clericMenuNames
        val number = numberOf(spell, discipline) ?: return spell.calledIt
        return names.getOrNull(number)?.takeIf { it.isNotEmpty() } ?: spell.calledIt
    }

    /** A discipline's spells in the order its list has them. */
    fun of(discipline: Discipline): List<Spell> {
        val names = if (discipline == Discipline.MAGE) mageMenuNames else clericMenuNames
        return (1 until names.size).mapNotNull { spellNumbered(discipline, it) }
    }

    companion object {
        val EOB1 = SpellList(
            clericsStart = 25,
            numbered = mapOf(
                1 to Spell.ARMOUR, 2 to Spell.BURNING_HANDS, 3 to Spell.DETECT_MAGIC, 4 to Spell.MAGIC_MISSILE,
                5 to Spell.READ_MAGIC, 6 to Spell.SHIELD, 7 to Spell.SHOCKING_GRASP, 8 to Spell.INVISIBILITY,
                9 to Spell.KNOCK, 10 to Spell.MELFS_ACID_ARROW, 11 to Spell.STINKING_CLOUD, 12 to Spell.DISPEL_MAGIC,
                13 to Spell.FIREBALL, 14 to Spell.FLAME_ARROW, 15 to Spell.HASTE, 16 to Spell.HOLD_PERSON,
                17 to Spell.INVISIBILITY_TEN_FEET, 18 to Spell.LIGHTNING_BOLT, 19 to Spell.VAMPIRIC_TOUCH,
                20 to Spell.FEAR, 21 to Spell.ICE_STORM, 22 to Spell.STONESKIN, 23 to Spell.CLOUDKILL,
                24 to Spell.CONE_OF_COLD, 25 to Spell.HOLD_MONSTER,
                26 to Spell.BLESS, 27 to Spell.CURE_LIGHT_WOUNDS, 28 to Spell.CAUSE_LIGHT_WOUNDS,
                29 to Spell.A_CLERICS_DETECT_MAGIC, 30 to Spell.PROTECTION_FROM_EVIL, 31 to Spell.AID,
                32 to Spell.FLAME_BLADE, 33 to Spell.A_CLERICS_HOLD_PERSON, 34 to Spell.SLOW_POISON,
                35 to Spell.CREATE_FOOD, 36 to Spell.A_CLERICS_DISPEL_MAGIC, 37 to Spell.MAGICAL_VESTMENT,
                38 to Spell.PRAYER, 39 to Spell.REMOVE_PARALYSIS, 40 to Spell.CURE_SERIOUS_WOUNDS,
                41 to Spell.CAUSE_SERIOUS_WOUNDS, 42 to Spell.NEUTRALIZE_POISON,
                43 to Spell.PROTECTION_FROM_EVIL_TEN_FEET, 44 to Spell.PROTECTION_FROM_LIGHTNING,
                45 to Spell.CURE_CRITICAL_WOUNDS, 46 to Spell.CAUSE_CRITICAL_WOUNDS, 47 to Spell.FLAME_STRIKE,
                48 to Spell.RAISE_DEAD, 49 to Spell.LAY_ON_HANDS,
                50 to Spell.A_FLAT_LIGHTNING, 51 to Spell.A_DEATH_SPELL, 52 to Spell.A_DISINTEGRATION,
            ),
            mageLevels = listOf(
                1, 1, 1, 1, 1, 1, 1, 2,
                2, 2, 2, 3, 3, 3, 3, 3,
                3, 3, 3, 4, 4, 4, 5, 5,
                5, 0,
            ),
            clericLevels = listOf(
                1, 1, 1, 1, 1, 2, 2, 2,
                2, 3, 3, 3, 3, 3, 4, 4,
                4, 4, 4, 5, 5, 5, 5, 1,
                0,
            ),
            mageMenuNames = listOf(
                "", "Armor", "Burning Hands", "Detect Magic", "Magic Missile", "Read Magic", "Shield",
                "Shocking Grasp", "Invisibility", "Knock", "M's Acid Arrow", "Stinking Cloud", "Dispel Magic",
                "Fireball", "Flame Arrow", "Haste", "Hold Person", "Invisibility 10'", "Lightning Bolt",
                "Vampiric Touch", "Fear", "Ice Storm", "Stoneskin", "Cloudkill", "Cone of Cold", "Hold Monster",
            ),
            clericMenuNames = listOf(
                "", "Bless", "Cure Light Wnds", "Cause Light Wnds", "Detect Magic", "Protect-Evil", "Aid",
                "Flame Blade", "Hold Person", "Slow Poison", "Create Food", "Dispel Magic", "Magical Vestment",
                "Prayer", "Remove Paralysis", "Cure Serious", "Cause Serious", "Neutral-Poison", "Protect-Evil 10'",
                "Protect-Lightning", "Cure Critical", "Cause Critical", "Flame Strike", "Raise Dead", "Lay on Hands",
            ),
            slots = SlotTables(
                pages = 5,
                columns = 5,
                mage = listOf(
                    1, 0, 0, 0, 0,
                    2, 0, 0, 0, 0,
                    2, 1, 0, 0, 0,
                    3, 2, 0, 0, 0,
                    4, 2, 1, 0, 0,
                    4, 2, 2, 0, 0,
                    4, 3, 2, 1, 0,
                    4, 3, 3, 2, 0,
                    4, 3, 3, 2, 1,
                    4, 4, 3, 2, 2,
                    4, 4, 4, 3, 3,
                ),
                cleric = listOf(
                    1, 0, 0, 0, 0,
                    2, 0, 0, 0, 0,
                    2, 1, 0, 0, 0,
                    3, 2, 0, 0, 0,
                    3, 3, 1, 0, 0,
                    3, 3, 2, 0, 0,
                    3, 3, 2, 1, 0,
                    3, 3, 3, 2, 0,
                    4, 4, 3, 2, 1,
                    4, 4, 3, 3, 2,
                ),
                paladin = listOf(
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    2, 0, 0, 0, 0,
                    2, 1, 0, 0, 0,
                    2, 2, 0, 0, 0,
                ),
                wisdomBonus = listOf(
                    0, 0, 0, 0, 0,
                    1, 0, 0, 0, 0,
                    2, 0, 0, 0, 0,
                    2, 1, 0, 0, 0,
                    2, 2, 0, 0, 0,
                    2, 2, 1, 0, 0,
                    2, 2, 1, 1, 0,
                    3, 2, 1, 2, 0,
                ),
                clericMayPrayFor = 0x7BFFFFL,
                paladinMayPrayFor = 0x800FF2L,
            ),
            wands = mapOf(
                0 to WandCasts.Nothing,
                1 to WandCasts.ASpell(Spell.LIGHTNING_BOLT),
                2 to WandCasts.ASpell(Spell.CONE_OF_COLD),
                3 to WandCasts.ASpell(Spell.CURE_SERIOUS_WOUNDS),
                4 to WandCasts.ASpell(Spell.FIREBALL),
                5 to WandCasts.PushesBack,
                6 to WandCasts.ASpell(Spell.MAGIC_MISSILE),
            ),
            wandsThatSpend = setOf(ItemTypeId(48)),
            clericScrollsCountFromTheList = true,
            potionsCountFrom = 1,
            flights = Flies.EOB1,
            heardInstead = mapOf(
                Spell.FIREBALL to TrackIndex(98),
                Spell.FLAME_ARROW to TrackIndex(99),
                Spell.LIGHTNING_BOLT to TrackIndex(31),
                Spell.STONESKIN to TrackIndex(93),
                Spell.PROTECTION_FROM_LIGHTNING to TrackIndex(116),
                Spell.CAUSE_CRITICAL_WOUNDS to TrackIndex(108),
                Spell.LAY_ON_HANDS to TrackIndex(104),
                Spell.A_FLAT_LIGHTNING to TrackIndex(117),
                Spell.A_DEATH_SPELL to TrackIndex(117),
                Spell.A_DISINTEGRATION to TrackIndex(117),
            ),
        )

        val EOB2 = SpellList(
            clericsStart = 33,
            numbered = Spell.entries.filter { it.asWritten != Spell.NOT_IN_THE_SECOND_GAME }.associateBy { it.asWritten },
            // The mage's table runs a few entries past its own spells.
            mageLevels = listOf(
                1, 1, 1, 1, 1, 1, 2, 2,
                2, 2, 2, 3, 3, 3, 3, 3,
                3, 3, 4, 4, 4, 4, 5, 5,
                5, 6, 6, 6, 6, 7, 7, 8,
                0, 1, 1,
            ),
            // Turn undead, last, has none: it is never chosen.
            clericLevels = listOf(
                1, 1, 1, 1, 1, 2, 2, 2,
                2, 3, 3, 3, 3, 3, 4, 4,
                4, 4, 5, 5, 5, 5, 5, 5,
                6, 6, 8, 8, 0,
            ),
            mageMenuNames = listOf(
                "", "Armor", "Burning Hands", "Detect Magic", "Magic Missile", "Shield",
                "Shocking Grasp", "Blur", "Detect Invisible", "Imp Identify", "Invisibility",
                "M's Acid Arrow", "Dispel Magic", "Fireball", "Haste", "Hold Person",
                "Invisibility 10'", "Lightning Bolt", "Vampiric Touch", "Fear", "Ice Storm",
                "Imp Invisibility", "Remove Curse", "Cone of Cold", "Hold Monster", "Wall of Force",
                "Disintegrate", "Flesh to Stone", "Stone to Flesh", "True Seeing", "Finger of Death",
                "Power Word Stun", "Bigby's Fist",
            ),
            clericMenuNames = listOf(
                "", "Bless", "Cause Light Wnds", "Cure Light Wnds", "Detect Magic", "Protect-Evil",
                "Aid", "Flame Blade", "Hold Person", "Slow Poison", "Create Food", "Dispel Magic",
                "Magical Vestment", "Prayer", "Remove Paralysis", "Cause Serious", "Cure Serious",
                "Neutral-Poison", "Protect-Evil 10'", "Cause Critical", "Cure Critical", "Flame Strike",
                "Raise Dead", "Slay Living", "True Seeing", "Harm", "Heal", "Ressurection",
                "Lay on Hands", "Turn undead",
            ),
            // Eight pages are kept and six are ever shown.
            slots = SlotTables(
                pages = 6,
                columns = 8,
                mage = listOf(
                    1, 0, 0, 0, 0, 0, 0, 0,
                    2, 0, 0, 0, 0, 0, 0, 0,
                    2, 1, 0, 0, 0, 0, 0, 0,
                    3, 2, 0, 0, 0, 0, 0, 0,
                    4, 2, 1, 0, 0, 0, 0, 0,
                    4, 2, 2, 0, 0, 0, 0, 0,
                    4, 3, 2, 1, 0, 0, 0, 0,
                    4, 3, 3, 2, 0, 0, 0, 0,
                    4, 3, 3, 2, 1, 0, 0, 0,
                    4, 4, 3, 2, 2, 0, 0, 0,
                    4, 4, 4, 3, 3, 0, 0, 0,
                    4, 4, 4, 4, 4, 1, 0, 0,
                    5, 5, 5, 4, 4, 2, 0, 0,
                    5, 5, 5, 4, 4, 2, 1, 0,
                    5, 5, 5, 5, 5, 2, 1, 0,
                    5, 5, 5, 5, 5, 3, 2, 1,
                    5, 5, 5, 5, 5, 3, 3, 2,
                ),
                cleric = listOf(
                    1, 0, 0, 0, 0, 0, 0, 0,
                    2, 0, 0, 0, 0, 0, 0, 0,
                    2, 1, 0, 0, 0, 0, 0, 0,
                    3, 2, 0, 0, 0, 0, 0, 0,
                    3, 3, 1, 0, 0, 0, 0, 0,
                    3, 3, 2, 0, 0, 0, 0, 0,
                    3, 3, 2, 1, 0, 0, 0, 0,
                    3, 3, 3, 2, 0, 0, 0, 0,
                    4, 4, 3, 2, 1, 0, 0, 0,
                    4, 4, 3, 2, 2, 0, 0, 0,
                    5, 4, 4, 3, 2, 1, 0, 0,
                    6, 5, 5, 3, 2, 2, 0, 0,
                    6, 6, 6, 4, 2, 2, 0, 0,
                    6, 6, 6, 5, 3, 2, 1, 0,
                    6, 6, 6, 6, 4, 2, 1, 0,
                    7, 7, 7, 6, 4, 3, 1, 0,
                    7, 7, 7, 7, 5, 3, 2, 0,
                ),
                paladin = listOf(
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0,
                    1, 0, 0, 0, 0, 0, 0, 0,
                    2, 0, 0, 0, 0, 0, 0, 0,
                    2, 1, 0, 0, 0, 0, 0, 0,
                    2, 2, 0, 0, 0, 0, 0, 0,
                    2, 2, 1, 0, 0, 0, 0, 0,
                    3, 2, 1, 0, 0, 0, 0, 0,
                    3, 2, 1, 1, 0, 0, 0, 0,
                    3, 3, 2, 1, 0, 0, 0, 0,
                    3, 3, 3, 1, 0, 0, 0, 0,
                ),
                wisdomBonus = listOf(
                    0, 0, 0, 0, 0, 0, 0, 0,
                    1, 0, 0, 0, 0, 0, 0, 0,
                    2, 0, 0, 0, 0, 0, 0, 0,
                    2, 1, 0, 0, 0, 0, 0, 0,
                    2, 2, 0, 0, 0, 0, 0, 0,
                    2, 2, 1, 0, 0, 0, 0, 0,
                    2, 2, 1, 1, 0, 0, 0, 0,
                    3, 2, 1, 2, 0, 0, 0, 0,
                ),
                // every cleric spell but lay on hands
                clericMayPrayFor = 0xF7FFFFFFL,
                paladinMayPrayFor = 0xA9BBD1DL,
            ),
            // The wand that defends is let off a charge by its value rather than its type.
            wands = Wand.entries.associate { wand ->
                wand.asWritten to (
                    wand.casts?.let { WandCasts.ASpell(it, spendsACharge = wand != Wand.OF_DEFENCE) }
                        ?: WandCasts.Nothing
                    )
            },
            wandsThatSpend = setOf(ItemTypeId(48), ItemTypeId(62)),
            clericScrollsCountFromTheList = false,
            potionsCountFrom = 0,
            flights = Flies.EOB2,
        )
    }
}
